package com.beam.bingle.feature.cards.importing.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.common.PatternNameRules
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.CardRules
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.feature.cards.domain.CardRepository
import com.beam.bingle.feature.cards.domain.LuckyPatternNaming
import com.beam.bingle.feature.cards.importing.domain.Duplicate
import com.beam.bingle.feature.cards.importing.domain.DuplicatePolicy
import com.beam.bingle.feature.cards.importing.domain.ImportKind
import com.beam.bingle.feature.cards.importing.domain.ImportReview
import com.beam.bingle.feature.cards.importing.domain.ImportReview.stored
import com.beam.bingle.feature.cards.importing.domain.ImportedCard
import com.beam.bingle.feature.cards.importing.domain.LuckyMove
import com.beam.bingle.feature.cards.importing.domain.ReadFlag
import com.beam.bingle.feature.cards.importing.domain.ReadSourceUseCase
import com.beam.bingle.feature.cards.importing.domain.SaveImportResult
import com.beam.bingle.feature.cards.importing.domain.SaveImportUseCase
import com.beam.bingle.feature.cards.importing.platform.ImportSource
import com.beam.bingle.feature.cards.presentation.RegularPatternNames
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * One import (spec 006 AC-8 to AC-41): reads [pages] at once, then the review screen and "Save all". The Cards stay in
 * [session], which the Card editor opened from the review shares (AC-28); nothing is stored before "Save all" (AC-35).
 *
 * @param regularNames the regular built-ins' names as the app shows them, so a new lucky Pattern of their shape takes
 *   one (spec 014 AC-12).
 */
class ImportViewModel internal constructor(
    private val gameId: GameId,
    pages: ImportPages,
    private val regularNames: RegularPatternNames,
    /** The import's Cards, for the Card editor in import mode. */
    val session: ImportSession,
    private val readSource: ReadSourceUseCase,
    private val saveImport: SaveImportUseCase,
    private val repository: CardRepository,
    private val ids: IdGenerator,
    private val dispatchers: DispatcherProvider,
) : ViewModel() {
    private sealed interface Phase {
        data class Processing(val page: Int, val pageCount: Int, val cardsFound: Int) : Phase
        data object CantRead : Phase
        data object NoCards : Phase
        data object Review : Phase
    }

    /** Whose name the name prompt asks for: a Card moving to lucky, or a new Pattern whose name was taken on save. */
    private sealed interface Naming {
        data class ForCard(val key: Int) : Naming
        data class ForPattern(val id: PatternId) : Naming
    }

    private data class Screen(
        val phase: Phase = Phase.Processing(page = 0, pageCount = 0, cardsFound = 0),
        val dialog: ImportDialog? = null,
        val naming: Naming? = null,
        val policy: DuplicatePolicy = DuplicatePolicy.ASK,
        val isSaving: Boolean = false,
        val saveFailed: Boolean = false,
        /** Close or Done was sent: later events are ignored. */
        val isClosing: Boolean = false,
        /** A move to lucky or a rename is looking up the library: the Cards don't change and nothing saves meanwhile. */
        val isWorking: Boolean = false,
        /** The Game's Cards when reading ended: duplicates (AC-26) and names (spec 014 AC-9). */
        val gameCards: List<BingoCard> = emptyList(),
    )

    private val screen = MutableStateFlow(Screen())

    /** Let go once opened: a source holds the picked images at full size (plan R4, AC-41). */
    private var pages: ImportPages? = pages

    val uiState: StateFlow<ImportUiState> = combine(screen, session.contents) { screen, contents -> render(screen, contents) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, render(screen.value, session.contents.value))

    private val effectChannel = Channel<ImportEffect>(Channel.BUFFERED)
    val effects: Flow<ImportEffect> = effectChannel.receiveAsFlow()

    private val reading: Job = viewModelScope.launch { read() }

    fun onEvent(event: ImportEvent) {
        if (screen.value.isClosing) return
        when (event) {
            ImportEvent.Cancel -> if (screen.value.phase is Phase.Processing) close()
            ImportEvent.Leave -> leave()
            ImportEvent.Discard -> if (screen.value.dialog is ImportDialog.ConfirmDiscard) close()
            ImportEvent.KeepReviewing -> screen.update { it.copy(dialog = null, naming = null) }
            is ImportEvent.Remove -> if (canChange()) session.remove(event.key)
            is ImportEvent.MoveToLucky -> if (canChange()) moveToLucky(event.key, name = null)
            is ImportEvent.MoveToRegular -> if (canChange()) session.card(event.key)?.let { session.replace(ImportReview.asRegular(it)) }
            is ImportEvent.PatternNameChanged -> screen.update {
                val dialog = it.dialog
                if (dialog is ImportDialog.NameLuckyPattern) it.copy(dialog = dialog.copy(name = event.name)) else it
            }
            ImportEvent.ConfirmPatternName -> confirmName()
            ImportEvent.SaveAll -> save(DuplicatePolicy.ASK)
            ImportEvent.SaveAnyway -> if (screen.value.dialog is ImportDialog.Duplicates) save(DuplicatePolicy.SAVE_ANYWAY)
            ImportEvent.SkipDuplicates -> if (screen.value.dialog is ImportDialog.Duplicates) save(DuplicatePolicy.SKIP)
            ImportEvent.ErrorShown -> screen.update { it.copy(saveFailed = false) }
        }
    }

    /** The part of its page where Card [key] was found, to show beside it (AC-25a); null when there is none. */
    fun regionImage(key: Int): ImportImage? = session.region(key)?.let { ImportImage(it.width, it.height, it.pixels) }

    private suspend fun read() {
        val open = pages?.open ?: return
        pages = null
        val source: ImportSource = try {
            open(dispatchers)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // UnreadableSourceException, or anything else the platform threw: the user can only go back (AC-9).
            screen.update { it.copy(phase = Phase.CantRead) }
            return
        }
        try {
            val read = readSource(source) { progress ->
                screen.update { it.copy(phase = Phase.Processing(progress.pagesRead, progress.pageCount, progress.cardsFound)) }
            }
            // A read failure leaves both empty: duplicates are checked again on "Save all" (AC-38); names start at 1 and
            // only built-in lucky Patterns are matched, so a lucky Card may come in regular, still movable (AC-31).
            // Not logged: no logger yet (tech debt #7).
            val gameCards = (repository.getCards(gameId) as? AppResult.Success)?.value.orEmpty()
            val library = LuckyPatternNaming.luckyLibrary((repository.customPatterns() as? AppResult.Success)?.value.orEmpty())
            val cards = read.flatMap { it.cards }.mapIndexed { index, parsed -> ImportKind.classify(parsed, key = index + 1, library) }
            session.start(cards, read)
            screen.update { it.copy(phase = if (cards.isEmpty()) Phase.NoCards else Phase.Review, gameCards = gameCards) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A page that can't be read, or the recognizer failing: never a crash, nothing kept (AC-9, AC-41).
            screen.update { it.copy(phase = Phase.CantRead) }
        } finally {
            source.close()
        }
    }

    private fun leave() {
        val current = screen.value
        when {
            current.dialog != null -> screen.update { it.copy(dialog = null, naming = null) }
            current.isSaving -> Unit
            current.phase == Phase.Review && session.contents.value.cards.isNotEmpty() ->
                screen.update { it.copy(dialog = ImportDialog.ConfirmDiscard(session.contents.value.cards.size)) }
            else -> close()
        }
    }

    /** The review's Cards can change: reviewing, no dialog open, nothing saving or looking up. */
    private fun canChange(): Boolean = screen.value.let { it.dialog == null && !it.isBusy() }

    private fun Screen.isBusy(): Boolean = phase != Phase.Review || isSaving || isWorking || isClosing

    /**
     * Runs [block], which looks the library up, as the only change in progress: claimed before it starts, so a second
     * tap or "Save all" is ignored meanwhile (AC-40). What [block] returns runs once the claim is let go.
     */
    private fun work(block: suspend () -> (() -> Unit)?) {
        val before = screen.getAndUpdate { if (it.isBusy()) it else it.copy(isWorking = true) }
        if (before.isBusy()) return
        viewModelScope.launch {
            val next = try {
                block()
            } finally {
                screen.update { it.copy(isWorking = false) }
            }
            next?.invoke()
        }
    }

    /** Closes the name prompt, and only it: another dialog may have opened meanwhile. */
    private fun Screen.withoutNamePrompt(): Screen =
        if (dialog is ImportDialog.NameLuckyPattern) copy(dialog = null, naming = null) else this

    private fun moveToLucky(key: Int, name: String?) = work {
        val card = session.card(key) ?: return@work null
        // A failed read offers only the built-in lucky Patterns; not logged: no logger yet (tech debt #7).
        val custom = (repository.customPatterns() as? AppResult.Success)?.value.orEmpty()
        if (screen.value.isClosing) return@work null
        val pending = session.contents.value.pending
        when (val move = ImportReview.asLucky(card, custom, pending, regularNames.builtIns, name, ids)) {
            is LuckyMove.Moved -> {
                session.replace(move.card, move.newPattern)
                screen.update { it.withoutNamePrompt() }
            }
            is LuckyMove.NeedsName -> screen.update {
                it.copy(dialog = ImportDialog.NameLuckyPattern(name = "", problem = null), naming = Naming.ForCard(key))
            }
            is LuckyMove.InvalidName -> screen.update {
                it.copy(dialog = ImportDialog.NameLuckyPattern(name.orEmpty(), move.problem), naming = Naming.ForCard(key))
            }
            is LuckyMove.Unreadable -> screen.update { it.copy(dialog = ImportDialog.FixUnreadable(move.cells.size)) }
        }
        null
    }

    private fun confirmName() {
        val current = screen.value
        val dialog = current.dialog as? ImportDialog.NameLuckyPattern ?: return
        when (val naming = current.naming) {
            is Naming.ForCard -> moveToLucky(naming.key, dialog.name)
            is Naming.ForPattern -> rename(naming.id, dialog.name)
            null -> Unit
        }
    }

    /** A new Pattern's name was taken meanwhile (spec 014 AC-12): rename it, then "Save all" again as before. */
    private fun rename(id: PatternId, name: String) = work {
        // A failed read checks the name against the built-ins only; "Save all" checks it again in storage.
        val custom = (repository.customPatterns() as? AppResult.Success)?.value.orEmpty()
        if (screen.value.isClosing) return@work null
        val others = LuckyPatternNaming.luckyLibrary(custom) + session.contents.value.pending.filter { it.id != id }
        val problem = PatternNameRules.problem(name, others.map { LuckyPatternNaming.textOf(it) })
        if (problem != null) {
            screen.update { if (it.dialog is ImportDialog.NameLuckyPattern) it.copy(dialog = ImportDialog.NameLuckyPattern(name, problem)) else it }
            null
        } else {
            session.renamePending(id, name)
            screen.update { it.withoutNamePrompt() }
            val resave: () -> Unit = { save(screen.value.policy) }
            resave
        }
    }

    private fun save(policy: DuplicatePolicy) {
        // Claimed before the coroutine starts, so a second tap is ignored (AC-40).
        val before = screen.getAndUpdate {
            if (it.isBusy()) it else it.copy(isSaving = true, dialog = null, saveFailed = false, policy = policy)
        }
        if (before.isBusy()) return
        val contents = session.contents.value
        if (contents.cards.isEmpty()) {
            screen.update { it.copy(isSaving = false) }
            return
        }
        viewModelScope.launch {
            when (val result = saveImport(gameId, contents.cards, contents.pending, policy)) {
                is SaveImportResult.Saved -> {
                    screen.update { it.copy(isClosing = true) }
                    session.release()
                    effectChannel.send(ImportEffect.Done(result.regular, result.lucky, result.incomplete))
                }
                is SaveImportResult.Duplicates -> screen.update { it.copy(isSaving = false, dialog = ImportDialog.Duplicates(result.count)) }
                is SaveImportResult.PatternNameTaken -> screen.update {
                    it.copy(
                        isSaving = false,
                        dialog = ImportDialog.NameLuckyPattern(LuckyPatternNaming.textOf(result.pattern), PatternNameProblem.TAKEN),
                        naming = Naming.ForPattern(result.pattern.id),
                    )
                }
                is SaveImportResult.Failed -> screen.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    /** Stops reading and lets go of everything (AC-11, AC-33, AC-41). */
    private fun close() {
        screen.update { it.copy(isClosing = true, dialog = null) }
        reading.cancel()
        session.release()
        effectChannel.trySend(ImportEffect.Close)
    }

    override fun onCleared() {
        reading.cancel()
        session.release()
    }

    private fun render(screen: Screen, contents: ImportSession.Contents): ImportUiState = when (val phase = screen.phase) {
        is Phase.Processing -> ImportUiState.Processing(phase.page, phase.pageCount, phase.cardsFound)
        Phase.CantRead -> ImportUiState.CantRead
        Phase.NoCards -> ImportUiState.NoCards
        Phase.Review -> review(screen, contents.cards)
    }

    private fun review(screen: Screen, cards: List<ImportedCard>): ImportUiState.Review {
        val duplicates = ImportReview.duplicates(cards, screen.gameCards)
        val summary = ImportReview.summary(cards, duplicates)
        fun section(kind: CardKind): List<ImportCardUi> {
            val before = screen.gameCards.count { it.kind == kind }
            return cards.filter { it.kind == kind }.mapIndexed { index, card ->
                ImportCardUi(
                    key = card.key,
                    label = card.label,
                    number = before + index + 1,
                    page = card.page,
                    positionOnPage = cards.filter { it.page == card.page }.indexOfFirst { it.key == card.key } + 1,
                    cells = cellsOf(card),
                    luckyPatternName = card.luckyPattern?.let { LuckyPatternNaming.textOf(it) },
                    isInGame = Duplicate.IN_GAME in duplicates[card.key].orEmpty(),
                    isFoundTwice = Duplicate.IN_IMPORT in duplicates[card.key].orEmpty(),
                    isIncomplete = ImportReview.isIncomplete(card),
                )
            }
        }
        return ImportUiState.Review(
            summary = ImportSummaryUi(summary.regular, summary.lucky, summary.toCheck, summary.incomplete),
            regular = section(CardKind.REGULAR),
            lucky = section(CardKind.LUCKY_NUMBERS),
            dialog = screen.dialog,
            isSaving = screen.isSaving,
            saveFailed = screen.saveFailed,
        )
    }

    internal companion object {
        /** The Cells as the review and the editor show them: FREE on a lucky Card where "Save all" will make it FREE. */
        internal fun cellsOf(card: ImportedCard): List<ImportCellUi> {
            val shown: CardLayout = card.stored()
            val invalid = CardRules.validate(shown).flags
            return shown.cells.mapIndexed { index, cell ->
                ImportCellUi(
                    text = (cell as? Cell.Number)?.value?.toString().orEmpty(),
                    isFree = cell == Cell.Free,
                    readFlag = when (card.flags[index]) {
                        ReadFlag.CHECK -> ImportFlag.CHECK
                        ReadFlag.UNREADABLE -> ImportFlag.UNREADABLE
                        ReadFlag.MISSING -> ImportFlag.MISSING
                        null -> null
                    },
                    invalid = invalid[index].orEmpty(),
                )
            }
        }
    }
}
