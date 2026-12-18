package com.beam.bingle.feature.play.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.Calls
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.play.domain.CallOutcome
import com.beam.bingle.feature.play.domain.DeleteCardUseCase
import com.beam.bingle.feature.play.domain.FinishGameUseCase
import com.beam.bingle.feature.play.domain.ObservePlayUseCase
import com.beam.bingle.feature.play.domain.PlayData
import com.beam.bingle.feature.play.domain.PlayRules
import com.beam.bingle.feature.play.domain.ReconcileWinsUseCase
import com.beam.bingle.feature.play.domain.SetActivePatternsUseCase
import com.beam.bingle.feature.play.domain.TapNumberResult
import com.beam.bingle.feature.play.domain.TapNumberUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Play for one Game (spec 003). Marks and wins come from the shared rules; this adds the board (spec 010: a tap
 * calls a number, or removes it if it is called), the Pattern picker, which saves each tap (spec 013), Card detail
 * with its delete (spec 013), the Bingo! dialog and finishing the Game (spec 004).
 *
 * Card detail lives here, not in a ViewModel of its own, so Play stays the one place that reconciles wins and shows
 * the Bingo! dialog, over Card detail too (spec 013 plan).
 *
 * Every write, and every reconcile, runs behind one [Mutex] on a snapshot read fresh inside it, so a
 * double tap or a reconcile queued behind a Call never acts on state from before that Call.
 */
class PlayViewModel internal constructor(
    private val gameId: GameId,
    private val observePlay: ObservePlayUseCase,
    private val setActivePatterns: SetActivePatternsUseCase,
    private val reconcileWins: ReconcileWinsUseCase,
    private val finishGame: FinishGameUseCase,
    private val tapNumber: TapNumberUseCase,
    private val deleteCard: DeleteCardUseCase,
) : ViewModel() {
    /** What only this screen knows; the rest comes from storage. */
    private data class Local(
        val loadFailed: Boolean = false,
        /** Board taps waiting for or holding the write lock (spec 010). None is dropped: each runs in turn. */
        val tapsInFlight: Int = 0,
        /** The picker's selection as shown: the latest tap, saved or queued to save (spec 013 AC-2, AC-7). */
        val pickerSelection: Set<PatternId>? = null,
        /** A Pattern made from the picker's "New pattern", not selected yet: Play or the catalog hasn't got it (spec 005 AC-28). */
        val pendingCreated: PatternId? = null,
        /** [pendingCreated] may still open the picker (it was closed, e.g. Play was recreated while the editor was open). */
        val pendingOpensPicker: Boolean = false,
        /** Pattern saves waiting for or holding the write lock (spec 013): each runs in turn, none is dropped. */
        val patternWritesInFlight: Int = 0,
        /** The last selection queued to save: a picker reopened before it lands opens with it (spec 013 AC-7). */
        val queuedSelection: Set<PatternId>? = null,
        /** The user tried to untick the only selected Pattern (spec 013 AC-3). */
        val needsOneHint: Boolean = false,
        /** Card detail's Card while it is open (spec 013 AC-9); cleared when the Card is no longer playable (AC-15). */
        val openCard: CardId? = null,
        val deleteCardPromptOpen: Boolean = false,
        val isDeletingCard: Boolean = false,
        val pickerOpenedOnce: Boolean = false,
        val showAllCalls: Boolean = false,
        val message: PlayMessage? = null,
        val saveFailed: Boolean = false,
        val bingo: List<Win> = emptyList(),
        val finishPromptOpen: Boolean = false,
        val isFinishing: Boolean = false,
        val finishedSent: Boolean = false,
    )

    private val data = MutableStateFlow<PlayData?>(null)
    private val local = MutableStateFlow(Local())
    private val writes = Mutex()
    private val effectChannel = Channel<PlayEffect>(Channel.BUFFERED)

    /** See [PlayEffect]. */
    val effects: Flow<PlayEffect> = effectChannel.receiveAsFlow()

    // Eagerly, not WhileSubscribed: `init` already collects the snapshot to reconcile wins, so the
    // state is kept up to date anyway, and the screen gets it at once.
    val uiState: StateFlow<PlayUiState> = combine(data, local, ::toUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, PlayUiState())

    init {
        viewModelScope.launch {
            observePlay(gameId)
                .catch { local.update { it.copy(loadFailed = true) } }
                .collect { fresh ->
                    data.value = fresh
                    closeCardIfGone(fresh)
                    if (fresh.snapshot.isFinished) {
                        sendFinishedOnce()
                        resolvePendingCreated(fresh)
                    } else {
                        openPickerOnFirstLoad(fresh)
                        resolvePendingCreated(fresh)
                        reconcile()
                    }
                }
        }
    }

    fun onEvent(event: PlayEvent) {
        when (event) {
            is PlayEvent.TapNumber -> tap(event.number)
            PlayEvent.OpenPicker -> openPicker()
            is PlayEvent.TogglePattern -> togglePattern(PatternId(event.patternId))
            // Every tap is saved or queued already, so closing only hides the sheet (spec 013 AC-2).
            PlayEvent.DismissPicker -> local.update {
                it.copy(pickerSelection = null, pendingCreated = null, pendingOpensPicker = false, needsOneHint = false)
            }
            is PlayEvent.OpenCard -> openCard(CardId(event.cardId))
            PlayEvent.CloseCard -> local.update {
                if (it.isDeletingCard) it else it.copy(openCard = null, deleteCardPromptOpen = false)
            }
            PlayEvent.OpenDeleteCard -> local.update {
                if (it.openCard == null || it.isDeletingCard) it else it.copy(deleteCardPromptOpen = true)
            }
            PlayEvent.CancelDeleteCard -> local.update { if (it.isDeletingCard) it else it.copy(deleteCardPromptOpen = false) }
            PlayEvent.ConfirmDeleteCard -> confirmDeleteCard()
            is PlayEvent.PatternCreated -> patternCreated(PatternId(event.patternId))
            PlayEvent.ShowAllCalls -> local.update { it.copy(showAllCalls = true) }
            PlayEvent.HideAllCalls -> local.update { it.copy(showAllCalls = false) }
            PlayEvent.DismissBingo -> local.update { it.copy(bingo = emptyList()) }
            PlayEvent.DismissMessage -> local.update { it.copy(message = null, saveFailed = false) }
            PlayEvent.OpenFinish -> local.update { if (canFinish(data.value, it)) it.copy(finishPromptOpen = true) else it }
            PlayEvent.CancelFinish -> local.update { if (it.isFinishing) it else it.copy(finishPromptOpen = false) }
            PlayEvent.ConfirmFinish -> confirmFinish()
        }
    }

    /** Spec 004 AC-1, AC-2: a Game with Calls, with no board tap, Pattern change, Card detail or Bingo! in progress. */
    private fun canFinish(d: PlayData?, l: Local): Boolean =
        d != null && !d.snapshot.isFinished && d.snapshot.calls.isNotEmpty() && l.bingo.isEmpty() &&
            l.pickerSelection == null && l.tapsInFlight == 0 && l.patternWritesInFlight == 0 && !l.isFinishing &&
            l.openCard == null

    private fun confirmFinish() {
        val l = local.value
        if (!l.finishPromptOpen || l.isFinishing) return
        local.update { it.copy(isFinishing = true) }
        viewModelScope.launch {
            val result = writes.withLock { finishGame(gameId) }
            local.update { it.copy(isFinishing = false, finishPromptOpen = false, saveFailed = result is AppResult.Failure) }
            // Success(false): already finished (e.g. elsewhere); the snapshot sends the effect then.
            if (result is AppResult.Success && result.value) sendFinishedOnce()
        }
    }

    private fun sendFinishedOnce() {
        var send = false
        local.update { if (it.finishedSent) it else it.copy(finishedSent = true).also { send = true } }
        if (send) effectChannel.trySend(PlayEffect.Finished)
    }

    /**
     * Spec 010: the board takes taps while playing, even with every number called (a tap then removes, AC-9). Not without
     * an active Pattern (AC-8), nor under the picker, the Bingo! dialog (AC-10) or the finish prompt. Taps are taken
     * while earlier ones save, so a fast caller never loses one.
     */
    private fun isBoardEnabled(d: PlayData?, l: Local): Boolean =
        d != null && !d.snapshot.isFinished && !l.finishPromptOpen && !l.isFinishing && d.knownActive().isNotEmpty() &&
            l.pickerSelection == null && l.bingo.isEmpty() && l.openCard == null

    /** Active Patterns the catalog knows. An unknown id (e.g. a deleted custom Pattern) is ignored. */
    private fun PlayData.knownActive() = patterns.filter { it.id in snapshot.activePatterns }

    /**
     * Spec 010 AC-4 to AC-7. Each tap waits its turn on [writes] (first in, first out), then decides on the snapshot
     * it reads there: so two taps on two numbers record both in order, and a double tap on one calls then removes it.
     */
    private fun tap(number: Int) {
        if (!isBoardEnabled(data.value, local.value)) return
        local.update { it.copy(tapsInFlight = it.tapsInFlight + 1, message = null) }
        viewModelScope.launch {
            val result = writes.withLock { freshData()?.let { tapNumber(gameId, it, number) } ?: TapNumberResult.Failed }
            local.update { current ->
                val done = current.copy(tapsInFlight = current.tapsInFlight - 1)
                when (result) {
                    TapNumberResult.Failed -> done.copy(saveFailed = true)
                    TapNumberResult.Unchanged -> done
                    is TapNumberResult.Removed -> done.copy(message = PlayMessage.Removed(callUi(result.number)), bingo = done.bingo + result.newWins)
                    is TapNumberResult.Called -> when (val outcome = result.outcome) {
                        is CallOutcome.Recorded -> done.copy(bingo = done.bingo + outcome.newWins)
                        // A board number is always in range and not called when this runs.
                        CallOutcome.OutOfRange, CallOutcome.AllCalled, is CallOutcome.AlreadyCalled -> done
                    }
                }
            }
        }
    }

    private fun openPickerOnFirstLoad(fresh: PlayData) {
        local.update {
            if (it.pickerOpenedOnce) return@update it
            val selection = if (fresh.snapshot.activePatterns.isEmpty()) emptySet<PatternId>() else null
            it.copy(pickerOpenedOnce = true, pickerSelection = selection)
        }
    }

    private fun openPicker() {
        val d = data.value ?: return
        if (local.value.bingo.isNotEmpty() || local.value.finishPromptOpen || local.value.openCard != null || d.snapshot.isFinished) return
        local.update { it.copy(pickerSelection = it.selectionToOpen(d), needsOneHint = false) }
    }

    /**
     * Selects [id] in the picker (spec 005 AC-28), keeping the picker's other selections. If the picker is closed,
     * it opens with the active Patterns, unless the Bingo! dialog or the finish prompt is up. Ignored while the
     * selection is saving. Resolved once Play has loaded and the catalog has the Pattern.
     */
    private fun patternCreated(id: PatternId) {
        local.update { it.copy(pendingCreated = id, pendingOpensPicker = true) }
        data.value?.let(::resolvePendingCreated)
    }

    /** Selects a Pattern made with "New pattern" once the catalog has it, and saves it at once (spec 013 AC-6). */
    private fun resolvePendingCreated(d: PlayData) {
        var toSave: Set<PatternId>? = null
        local.update { l ->
            toSave = null
            val id = l.pendingCreated ?: return@update l
            if (d.snapshot.isFinished) return@update l.copy(pendingCreated = null, pendingOpensPicker = false)
            val selection = l.pickerSelection ?: when {
                // The picker was dismissed meanwhile, or another dialog is up: drop it.
                !l.pendingOpensPicker || l.bingo.isNotEmpty() || l.finishPromptOpen || l.openCard != null ->
                    return@update l.copy(pendingCreated = null, pendingOpensPicker = false)
                else -> l.selectionToOpen(d)
            }
            when (val withCreated = PatternPickerRules.withCreated(selection, id, d.patterns)) {
                null -> l.copy(pickerSelection = selection, pendingOpensPicker = false)
                else -> {
                    toSave = withCreated
                    l.copy(pickerSelection = withCreated, pendingCreated = null, pendingOpensPicker = false, needsOneHint = false)
                        .withPatternWriteQueued(withCreated)
                }
            }
        }
        toSave?.let(::savePatterns)
    }

    /** Spec 013 AC-2, AC-3: a tap is saved at once; the only selected Pattern can't be unticked. */
    private fun togglePattern(id: PatternId) {
        var toSave: Set<PatternId>? = null
        local.update { l ->
            toSave = null
            val selection = l.pickerSelection ?: return@update l
            val known = data.value?.patterns ?: return@update l
            when (val toggle = PatternPickerRules.toggle(selection, id, known, keepOne = true)) {
                PatternPickerRules.Toggle.Unchanged -> l
                PatternPickerRules.Toggle.NeedsOne -> l.copy(needsOneHint = true)
                is PatternPickerRules.Toggle.Changed -> {
                    toSave = toggle.selection
                    l.copy(pickerSelection = toggle.selection, needsOneHint = false).withPatternWriteQueued(toggle.selection)
                }
            }
        }
        toSave?.let(::savePatterns)
    }

    private fun Local.withPatternWriteQueued(selection: Set<PatternId>) =
        copy(patternWritesInFlight = patternWritesInFlight + 1, queuedSelection = selection)

    /** What a picker opens with: a tap still saving, or else the stored active Patterns (spec 013 AC-7). */
    private fun Local.selectionToOpen(d: PlayData): Set<PatternId> =
        queuedSelection?.takeIf { patternWritesInFlight > 0 } ?: PatternPickerRules.open(d.snapshot.activePatterns, d.patterns)

    /**
     * Saves [selection] as the active Patterns, after every earlier write (spec 013 AC-7): taps save in the order made,
     * so the last one saved is the one shown. A win it makes is announced at once, with the picker still open (AC-4).
     * If the last queued save fails, the picker shows what is stored again (edge case). A Game finished meanwhile
     * (spec 004 AC-6) is not an error: nothing is written, and Play leaves on [PlayEffect.Finished].
     */
    private fun savePatterns(selection: Set<PatternId>) {
        viewModelScope.launch {
            var finished = false
            val (result, fresh) = writes.withLock {
                val fresh = freshData() ?: return@withLock null to null
                finished = fresh.snapshot.isFinished
                if (finished) return@withLock null to fresh
                setActivePatterns(gameId, fresh, selection) to fresh
            }
            local.update { l ->
                val done = l.copy(patternWritesInFlight = l.patternWritesInFlight - 1)
                when (result) {
                    is AppResult.Success -> done.copy(bingo = done.bingo + result.value)
                    is AppResult.Failure, null -> {
                        // The read inside the lock is the truth; if it failed too, the last snapshot seen.
                        val stored = fresh ?: data.value
                        val reverted = if (done.patternWritesInFlight == 0 && done.pickerSelection != null && stored != null) {
                            PatternPickerRules.open(stored.snapshot.activePatterns, stored.patterns)
                        } else {
                            done.pickerSelection
                        }
                        done.copy(saveFailed = done.saveFailed || !finished, pickerSelection = reverted)
                    }
                }
            }
        }
    }

    /** Spec 013 AC-9: a playable Card, not under the picker, the Bingo! dialog or the finish prompt. */
    private fun openCard(id: CardId) {
        val d = data.value ?: return
        if (d.snapshot.isFinished || d.snapshot.cards.none { it.id == id && !it.isDraft }) return
        local.update {
            if (it.pickerSelection != null || it.bingo.isNotEmpty() || it.finishPromptOpen || it.isFinishing) it
            else it.copy(openCard = id, deleteCardPromptOpen = false)
        }
    }

    /** Spec 013 AC-15 and edge case: the Card was deleted elsewhere or became a Draft, so Card detail closes. */
    private fun closeCardIfGone(fresh: PlayData) {
        local.update { l ->
            val id = l.openCard ?: return@update l
            val playable = !fresh.snapshot.isFinished && fresh.snapshot.cards.any { it.id == id && !it.isDraft }
            if (playable || l.isDeletingCard) l else l.copy(openCard = null, deleteCardPromptOpen = false)
        }
    }

    /** Spec 013 AC-14: no undo. Wins go with the Card; the next reconcile re-awards a reopened Pattern. */
    private fun confirmDeleteCard() {
        var id: CardId? = null
        local.update { l ->
            id = null
            if (!l.deleteCardPromptOpen || l.isDeletingCard || l.openCard == null) return@update l
            id = l.openCard
            l.copy(isDeletingCard = true)
        }
        val cardId = id ?: return
        viewModelScope.launch {
            val result = writes.withLock { deleteCard(gameId, cardId) }
            local.update {
                val done = it.copy(isDeletingCard = false, deleteCardPromptOpen = false)
                when (result) {
                    // Success(false): already gone, e.g. deleted elsewhere. Either way it left the Game.
                    is AppResult.Success -> done.copy(openCard = null)
                    is AppResult.Failure -> done.copy(saveFailed = true)
                }
            }
        }
    }

    /**
     * Runs on every snapshot. Announces the wins it adds (AC-29, AC-31), and drops from an open Bingo!
     * dialog any win that is no longer stored (e.g. its Card was deleted elsewhere).
     */
    private suspend fun reconcile() {
        val (result, fresh) = writes.withLock {
            val fresh = freshData() ?: return@withLock null to null
            reconcileWins(gameId, fresh) to fresh
        }
        if (result == null || fresh == null) {
            local.update { it.copy(loadFailed = true) }
            return
        }
        local.update {
            when (result) {
                is AppResult.Failure -> it.copy(saveFailed = true)
                is AppResult.Success -> {
                    val stored = fresh.snapshot.wins + result.value
                    it.copy(bingo = it.bingo.filter { win -> win in stored } + result.value)
                }
            }
        }
    }

    /**
     * One consistent read, taken inside [writes], so it includes every earlier write. Null when the read
     * fails: the callers show an error instead of letting it escape `viewModelScope`.
     */
    private suspend fun freshData(): PlayData? =
        try {
            observePlay(gameId).first()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Not logged: there is no logger yet (tech-debt #7).
            null
        }

    private fun toUiState(d: PlayData?, l: Local): PlayUiState {
        if (l.loadFailed) return PlayUiState(isLoading = false, loadFailed = true)
        if (d == null) return PlayUiState(isLoading = true)
        val s = d.snapshot
        val mapper = PlayCardMapper(s, d.patterns)
        val called = mapper.called

        // Regular Cards first, then lucky ones, each in list order (spec 014 AC-27).
        val playable = s.cards.filterNot { it.isDraft }.sortedBy { it.kind }
        val known = d.knownActive()
        val newestFirst = s.calls.asReversed().map(::callUi)
        return PlayUiState(
            isLoading = false,
            activePatterns = known.map { PatternChipUi(it.id.value, it.name, PlayRules.isWon(s, it.id), it.isLucky) },
            picker = l.pickerSelection?.let {
                PatternPickerRules.toUi(it, d.patterns, s.wins, isSaving = false, savesOnTap = true, needsOneHint = l.needsOneHint)
            },
            needsPatterns = known.isEmpty() && l.pickerSelection == null,
            allPatternsWon = known.isNotEmpty() && known.all { PlayRules.isWon(s, it.id) },
            allNumbersCalled = s.calls.size >= Calls.COUNT,
            board = board(called),
            isBoardEnabled = isBoardEnabled(d, l),
            latestCall = s.calls.lastOrNull()?.let { n ->
                LatestCallUi(callUi(n), markedCards = playable.count { card -> card.layout.cells.any { it == Cell.Number(n) } })
            },
            callCount = s.calls.size,
            allCalls = if (l.showAllCalls) newestFirst else null,
            message = l.message,
            saveFailed = l.saveFailed,
            cards = playable.map(mapper::cardUi),
            incompleteCards = s.cards.size - playable.size,
            bingo = mapper.bingoUi(l.bingo),
            canFinish = canFinish(d, l),
            cardDetail = l.openCard?.let { cardDetail(it, playable, mapper, d, l) },
            finishPrompt = if (l.finishPromptOpen) FinishPromptUi(callCount = s.calls.size, winCount = s.wins.size) else null,
            isFinishing = l.isFinishing,
        )
    }

    private fun callUi(number: Int) = CallUi(number, Calls.columnOf(number).name)

    private val WinPattern.isLucky: Boolean get() = kind == PatternKind.LUCKY

    /** Spec 013 AC-10: the Card as stored, with its wins in the order they were won. Null once it is not playable. */
    private fun cardDetail(id: CardId, playable: List<BingoCard>, mapper: PlayCardMapper, d: PlayData, l: Local): CardDetailUi? {
        val card = playable.firstOrNull { it.id == id } ?: return null
        val order = d.snapshot.calls.withIndex().associate { (i, n) -> n to i }
        val wins = d.snapshot.wins.filter { it.cardId == id }
            .sortedBy { order[it.callNumber] ?: Int.MAX_VALUE }
            .mapNotNull { win ->
                d.patterns.firstOrNull { it.id == win.patternId }?.let { CardWinUi(it.name, callUi(win.callNumber), it.isLucky) }
            }
        return CardDetailUi(mapper.cardUi(card), wins, deletePromptOpen = l.deleteCardPromptOpen, isDeleting = l.isDeletingCard)
    }

    /** B 1–15 · I 16–30 · N 31–45 · G 46–60 · O 61–75 (spec 010 AC-1). */
    private fun board(called: Set<Int>): List<BoardGroupUi> = (1..Calls.COUNT)
        .groupBy { Calls.columnOf(it) }
        .map { (column, numbers) -> BoardGroupUi(column.name, numbers.map { BoardNumberUi(it, it in called) }) }

}
