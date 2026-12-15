package com.beam.bingle.feature.play.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Calls
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinRules
import com.beam.bingle.feature.play.domain.CallEntry
import com.beam.bingle.feature.play.domain.CallOutcome
import com.beam.bingle.feature.play.domain.EnterCallResult
import com.beam.bingle.feature.play.domain.EnterCallUseCase
import com.beam.bingle.feature.play.domain.FinishGameUseCase
import com.beam.bingle.feature.play.domain.ObservePlayUseCase
import com.beam.bingle.feature.play.domain.PlayData
import com.beam.bingle.feature.play.domain.PlayRules
import com.beam.bingle.feature.play.domain.ReconcileWinsUseCase
import com.beam.bingle.feature.play.domain.SetActivePatternsUseCase
import com.beam.bingle.feature.play.domain.TapNumberResult
import com.beam.bingle.feature.play.domain.TapNumberUseCase
import com.beam.bingle.feature.play.domain.UndoCallUseCase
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
 * Play for one Game (spec 003). Marks and wins come from the shared rules; this adds the keypad, the
 * Pattern picker, undo, the Bingo! dialog and finishing the Game (spec 004), and the board (spec 010): a tap
 * calls a number, or removes it if it is called.
 *
 * Every write, and every reconcile, runs behind one [Mutex] on a snapshot read fresh inside it, so a
 * double tap or a reconcile queued behind a Call never acts on state from before that Call.
 */
class PlayViewModel internal constructor(
    private val gameId: GameId,
    private val observePlay: ObservePlayUseCase,
    private val enterCall: EnterCallUseCase,
    private val undoCall: UndoCallUseCase,
    private val setActivePatterns: SetActivePatternsUseCase,
    private val reconcileWins: ReconcileWinsUseCase,
    private val finishGame: FinishGameUseCase,
    private val tapNumber: TapNumberUseCase,
) : ViewModel() {
    /** What only this screen knows; the rest comes from storage. */
    private data class Local(
        val loadFailed: Boolean = false,
        val entry: CallEntry = CallEntry.EMPTY,
        val isCalling: Boolean = false,
        val isUndoing: Boolean = false,
        /** Board taps waiting for or holding the write lock (spec 010). None is dropped: each runs in turn. */
        val tapsInFlight: Int = 0,
        val pickerSelection: Set<PatternId>? = null,
        /** A Pattern made from the picker's "New pattern", not selected yet: Play or the catalog hasn't got it (spec 005 AC-28). */
        val pendingCreated: PatternId? = null,
        /** [pendingCreated] may still open the picker (it was closed, e.g. Play was recreated while the editor was open). */
        val pendingOpensPicker: Boolean = false,
        val isSavingPatterns: Boolean = false,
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
            is PlayEvent.Digit -> editEntry { it.typeDigit(event.value) }
            PlayEvent.Backspace -> editEntry { it.backspace() }
            PlayEvent.ConfirmCall -> confirmCall()
            PlayEvent.Undo -> undo()
            is PlayEvent.TapNumber -> tap(event.number)
            PlayEvent.OpenPicker -> openPicker()
            is PlayEvent.TogglePattern -> togglePattern(PatternId(event.patternId))
            PlayEvent.ConfirmPicker -> confirmPicker()
            PlayEvent.DismissPicker -> local.update {
                if (it.isSavingPatterns) it else it.copy(pickerSelection = null, pendingCreated = null, pendingOpensPicker = false)
            }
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

    /** Spec 004 AC-1, AC-2: a Game with Calls, with no Call, Undo, Pattern change or Bingo! in progress. */
    private fun canFinish(d: PlayData?, l: Local): Boolean =
        d != null && !d.snapshot.isFinished && d.snapshot.calls.isNotEmpty() && l.bingo.isEmpty() &&
            l.pickerSelection == null && !l.isCalling && !l.isUndoing && l.tapsInFlight == 0 && !l.isSavingPatterns && !l.isFinishing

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

    /** Digits are taken while a Call is saving, so a fast typist never loses the next number (AC-20). */
    private fun isEntryEnabled(d: PlayData?, l: Local): Boolean =
        d != null && !d.snapshot.isFinished && !l.finishPromptOpen && d.knownActive().isNotEmpty() && d.snapshot.calls.size < Calls.COUNT &&
            l.pickerSelection == null && l.bingo.isEmpty()

    /**
     * Spec 010: the board takes taps while playing, even with every number called (a tap then removes, AC-9). Not without
     * an active Pattern (AC-8), nor under the picker, the Bingo! dialog (AC-10) or the finish prompt. Taps are taken
     * while earlier ones save, so a fast caller never loses one.
     */
    private fun isBoardEnabled(d: PlayData?, l: Local): Boolean =
        d != null && !d.snapshot.isFinished && !l.finishPromptOpen && !l.isFinishing && d.knownActive().isNotEmpty() &&
            l.pickerSelection == null && l.bingo.isEmpty()

    /** Undo waits for a Call or an Undo in progress, and is blocked by the Bingo! dialog (AC-27). */
    private fun canUndo(d: PlayData?, l: Local): Boolean =
        d != null && !d.snapshot.isFinished && d.snapshot.calls.isNotEmpty() && l.bingo.isEmpty() &&
            !l.isCalling && !l.isUndoing && l.tapsInFlight == 0 && !l.finishPromptOpen

    /** Active Patterns the catalog knows. An unknown id (e.g. a deleted custom Pattern) is ignored. */
    private fun PlayData.knownActive() = patterns.filter { it.id in snapshot.activePatterns }

    private fun editEntry(change: (CallEntry) -> CallEntry) {
        if (!isEntryEnabled(data.value, local.value)) return
        local.update { it.copy(entry = change(it.entry), message = null) }
    }

    private fun confirmCall() {
        val l = local.value
        if (!isEntryEnabled(data.value, l) || l.isCalling) return
        val number = l.entry.parse() ?: return
        val typed = l.entry
        // Clear at once, so a second tap finds nothing to call (one Call per confirm).
        local.update { it.copy(entry = CallEntry.EMPTY, isCalling = true, message = null) }
        viewModelScope.launch {
            val result = writes.withLock { freshData()?.let { enterCall(gameId, it, number) } ?: EnterCallResult.Failed }
            local.update { current ->
                // Give the digits back only if nothing new was typed meanwhile.
                val restored = current.copy(isCalling = false, entry = if (current.entry.digits.isEmpty()) typed else current.entry)
                when (result) {
                    EnterCallResult.Failed -> restored.copy(saveFailed = true)
                    is EnterCallResult.Done -> when (val outcome = result.outcome) {
                        CallOutcome.OutOfRange -> restored.copy(message = PlayMessage.OutOfRange) // keep the digits (AC-13)
                        CallOutcome.AllCalled -> current.copy(isCalling = false)
                        is CallOutcome.AlreadyCalled -> current.copy(isCalling = false, message = PlayMessage.AlreadyCalled(callUi(outcome.number)))
                        is CallOutcome.Recorded -> current.copy(isCalling = false, bingo = current.bingo + outcome.newWins)
                    }
                }
            }
        }
    }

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

    private fun undo() {
        if (!canUndo(data.value, local.value)) return
        local.update { it.copy(isUndoing = true) }
        viewModelScope.launch {
            val result = writes.withLock { undoCall(gameId) }
            local.update {
                when (result) {
                    is AppResult.Failure -> it.copy(isUndoing = false, saveFailed = true)
                    is AppResult.Success -> it.copy(isUndoing = false, message = result.value?.let { n -> PlayMessage.Undid(callUi(n)) })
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
        if (local.value.bingo.isNotEmpty() || local.value.finishPromptOpen || d.snapshot.isFinished) return
        val known = d.patterns.map { it.id }.toSet()
        local.update { it.copy(pickerSelection = d.snapshot.activePatterns intersect known) }
    }

    /**
     * Selects [id] in the picker (spec 005 AC-28), keeping the picker's other selections. If the picker is closed,
     * it opens with the active Patterns, unless the Bingo! dialog or the finish prompt is up. Ignored while the
     * selection is saving. Resolved once Play has loaded and the catalog has the Pattern.
     */
    private fun patternCreated(id: PatternId) {
        local.update { if (it.isSavingPatterns) it else it.copy(pendingCreated = id, pendingOpensPicker = true) }
        data.value?.let(::resolvePendingCreated)
    }

    private fun resolvePendingCreated(d: PlayData) {
        local.update { l ->
            val id = l.pendingCreated ?: return@update l
            if (d.snapshot.isFinished) return@update l.copy(pendingCreated = null, pendingOpensPicker = false)
            if (l.isSavingPatterns) return@update l
            val known = d.patterns.map { it.id }.toSet()
            val selection = l.pickerSelection ?: when {
                // The picker was dismissed meanwhile, or another dialog is up: drop it.
                !l.pendingOpensPicker || l.bingo.isNotEmpty() || l.finishPromptOpen ->
                    return@update l.copy(pendingCreated = null, pendingOpensPicker = false)
                else -> d.snapshot.activePatterns intersect known
            }
            if (id in known) {
                l.copy(pickerSelection = selection + id, pendingCreated = null, pendingOpensPicker = false)
            } else {
                l.copy(pickerSelection = selection, pendingOpensPicker = false)
            }
        }
    }

    private fun togglePattern(id: PatternId) {
        local.update { l ->
            val selection = l.pickerSelection ?: return@update l
            if (l.isSavingPatterns || data.value?.patterns?.none { it.id == id } != false) return@update l
            l.copy(pickerSelection = if (id in selection) selection - id else selection + id)
        }
    }

    private fun confirmPicker() {
        val l = local.value
        val selection = l.pickerSelection
        if (selection.isNullOrEmpty() || l.isSavingPatterns) return
        local.update { it.copy(isSavingPatterns = true) }
        viewModelScope.launch {
            val result = writes.withLock { freshData()?.let { setActivePatterns(gameId, it, selection) } }
            local.update {
                when (result) {
                    is AppResult.Success -> it.copy(
                        isSavingPatterns = false,
                        pickerSelection = null,
                        pendingCreated = null,
                        pendingOpensPicker = false,
                        bingo = it.bingo + result.value,
                    )
                    is AppResult.Failure, null -> it.copy(isSavingPatterns = false, saveFailed = true)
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
        val called = s.calls.toSet()
        val numbers = s.cards.withIndex().associate { (i, card) -> card.id to i + 1 }
        fun cardUi(card: BingoCard) = PlayCardUi(card.id.value, card.label, numbers.getValue(card.id), cellsUi(card, called))

        val playable = s.cards.filterNot { it.isDraft }
        val known = d.knownActive()
        val newestFirst = s.calls.asReversed().map(::callUi)
        return PlayUiState(
            isLoading = false,
            activePatterns = known.map { PatternChipUi(it.id.value, it.name, PlayRules.isWon(s, it.id)) },
            picker = l.pickerSelection?.let { selection ->
                PatternPickerUi(
                    options = d.patterns.map {
                        PatternOptionUi(it.id.value, it.name, it.preview.sorted(), it.id in selection, PlayRules.isWon(s, it.id))
                    },
                    canConfirm = selection.isNotEmpty() && !l.isSavingPatterns,
                    canCreate = !l.isSavingPatterns,
                )
            },
            needsPatterns = known.isEmpty() && l.pickerSelection == null,
            allPatternsWon = known.isNotEmpty() && known.all { PlayRules.isWon(s, it.id) },
            entry = l.entry.digits,
            isEntryEnabled = isEntryEnabled(d, l),
            allNumbersCalled = s.calls.size >= Calls.COUNT,
            board = board(called),
            isBoardEnabled = isBoardEnabled(d, l),
            canUndo = canUndo(d, l),
            latestCall = s.calls.lastOrNull()?.let { n ->
                LatestCallUi(callUi(n), markedCards = playable.count { card -> card.layout.cells.any { it == Cell.Number(n) } })
            },
            recentCalls = newestFirst.drop(1).take(RECENT_CALLS),
            callCount = s.calls.size,
            allCalls = if (l.showAllCalls) newestFirst else null,
            message = l.message,
            saveFailed = l.saveFailed,
            cards = playable.map(::cardUi),
            incompleteCards = s.cards.size - playable.size,
            bingo = l.bingo.takeIf { it.isNotEmpty() }?.let { wins ->
                BingoUi(
                    wins.mapNotNull { win ->
                        val card = s.cards.firstOrNull { it.id == win.cardId } ?: return@mapNotNull null
                        val pattern = d.patterns.firstOrNull { it.id == win.patternId } ?: return@mapNotNull null
                        // Count the win's own Call: the snapshot may not show it yet right after it was recorded.
                        val shape = WinRules.completedShape(card, pattern, called + win.callNumber) ?: return@mapNotNull null
                        WinUi(cardUi(card), pattern.name, shape.sorted())
                    },
                )
            },
            canFinish = canFinish(d, l),
            finishPrompt = if (l.finishPromptOpen) FinishPromptUi(callCount = s.calls.size, winCount = s.wins.size) else null,
            isFinishing = l.isFinishing,
        )
    }

    private fun cellsUi(card: BingoCard, called: Set<Int>): List<PlayCellUi> = card.layout.cells.mapIndexed { i, cell ->
        PlayCellUi(
            number = (cell as? Cell.Number)?.value,
            isFree = cell == Cell.Free,
            isMarked = WinRules.isMarked(card, i, called),
            column = Column.of(i).name,
            row = i / CardLayout.SIZE_PER_SIDE + 1,
        )
    }

    private fun callUi(number: Int) = CallUi(number, Calls.columnOf(number).name)

    /** B 1–15 · I 16–30 · N 31–45 · G 46–60 · O 61–75 (spec 010 AC-1). */
    private fun board(called: Set<Int>): List<BoardGroupUi> = (1..Calls.COUNT)
        .groupBy { Calls.columnOf(it) }
        .map { (column, numbers) -> BoardGroupUi(column.name, numbers.map { BoardNumberUi(it, it in called) }) }

    private companion object {
        /** Calls shown under the latest one. */
        const val RECENT_CALLS = 4
    }
}
