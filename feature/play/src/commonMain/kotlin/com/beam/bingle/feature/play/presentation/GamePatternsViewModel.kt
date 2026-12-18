package com.beam.bingle.feature.play.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.Win
import com.beam.bingle.feature.play.domain.ObservePlayUseCase
import com.beam.bingle.feature.play.domain.PlayData
import com.beam.bingle.feature.play.domain.PlayRules
import com.beam.bingle.feature.play.domain.SetActivePatternsUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * A Game's active Patterns outside Play (spec 012): setup step 3 when [openPickerAtStart] (AC-10 to AC-12), and Game
 * detail's Patterns section and "Change" picker otherwise (AC-18, AC-20). Selection rules are Play's
 * ([PatternPickerRules]); a change that completes a Pattern stores the win and announces it here, once (plan R1).
 *
 * Game detail's sheet saves each tap at once, in the order made, and keeps one Pattern selected (spec 013 AC-1 to
 * AC-7). Step 3 keeps its "Done", which saves the whole selection (spec 012 AC-11, spec 013 AC-8).
 *
 * Unlike Play, it does not reconcile wins on every snapshot: "Won" marks show the stored wins, and a win a Card edit
 * makes is announced when Play next opens (spec 003 AC-31).
 */
class GamePatternsViewModel internal constructor(
    private val gameId: GameId,
    private val openPickerAtStart: Boolean,
    private val observePlay: ObservePlayUseCase,
    private val setActivePatterns: SetActivePatternsUseCase,
) : ViewModel() {
    private data class Local(
        val loadFailed: Boolean = false,
        val selection: Set<PatternId>? = null,
        /** A Pattern made with "New pattern" that the catalog hasn't got yet (spec 005 AC-28). */
        val pendingCreated: PatternId? = null,
        val pickerOpenedAtStart: Boolean = false,
        /** Step 3's "Done" is saving. */
        val isSaving: Boolean = false,
        /**
         * Game detail's tap saves waiting for or holding the write lock (spec 013 AC-7). "Start playing" needs no wait:
         * Play reads the Game again and reconciles its wins when it opens.
         */
        val tapWritesInFlight: Int = 0,
        /** The last selection queued to save: a sheet reopened before it lands opens with it (spec 013 AC-7). */
        val queuedSelection: Set<PatternId>? = null,
        /** The user tried to untick the only selected Pattern (spec 013 AC-3). */
        val needsOneHint: Boolean = false,
        val saveFailed: Boolean = false,
        val bingo: List<Win> = emptyList(),
    )

    /** Game detail's "Change" sheet: no confirm, each tap is saved (spec 013 AC-1). */
    private val savesOnTap = !openPickerAtStart

    private val data = MutableStateFlow<PlayData?>(null)
    private val local = MutableStateFlow(Local())
    private val writes = Mutex()
    private val effectChannel = Channel<GamePatternsEffect>(Channel.BUFFERED)

    val effects: Flow<GamePatternsEffect> = effectChannel.receiveAsFlow()

    // Eagerly: `init` collects the snapshot anyway, and step 3 must show its picker at once.
    val uiState: StateFlow<GamePatternsUiState> = combine(data, local, ::toUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, GamePatternsUiState())

    init {
        viewModelScope.launch {
            observePlay(gameId)
                .catch { local.update { it.copy(loadFailed = true) } }
                .collect { fresh ->
                    data.value = fresh
                    local.update { l ->
                        if (openPickerAtStart && !l.pickerOpenedAtStart) {
                            l.copy(pickerOpenedAtStart = true, selection = PatternPickerRules.open(fresh.snapshot.activePatterns, fresh.patterns, firstTime = true))
                        } else {
                            l
                        }
                    }
                    resolvePendingCreated(fresh)
                }
        }
    }

    fun onEvent(event: GamePatternsEvent) {
        when (event) {
            GamePatternsEvent.OpenPicker -> local.update { l ->
                val d = data.value
                if (d == null || d.snapshot.isFinished || l.bingo.isNotEmpty() || l.selection != null) l
                else l.copy(selection = l.selectionToOpen(d), needsOneHint = false)
            }
            is GamePatternsEvent.TogglePattern -> toggle(PatternId(event.patternId))
            is GamePatternsEvent.PatternCreated -> {
                local.update { l -> if (l.selection == null || l.isSaving) l else l.copy(pendingCreated = PatternId(event.patternId)) }
                data.value?.let(::resolvePendingCreated)
            }
            GamePatternsEvent.ConfirmPicker -> if (!savesOnTap) confirm()
            GamePatternsEvent.DismissPicker -> local.update {
                if (it.isSaving) it else it.copy(selection = null, pendingCreated = null, needsOneHint = false)
            }
            GamePatternsEvent.DismissBingo -> local.update { it.copy(bingo = emptyList()) }
            GamePatternsEvent.SaveErrorShown -> local.update { it.copy(saveFailed = false) }
        }
    }

    /** Step 3 only changes the selection; Game detail's sheet also saves it (spec 013 AC-6). */
    private fun resolvePendingCreated(d: PlayData) {
        var toSave: Set<PatternId>? = null
        local.update { l ->
            toSave = null
            val id = l.pendingCreated ?: return@update l
            val selection = l.selection ?: return@update l.copy(pendingCreated = null)
            val withCreated = PatternPickerRules.withCreated(selection, id, d.patterns) ?: return@update l
            val changed = l.copy(selection = withCreated, pendingCreated = null, needsOneHint = false)
            if (savesOnTap) {
                toSave = withCreated
                changed.withTapQueued(withCreated)
            } else {
                changed
            }
        }
        toSave?.let(::saveTap)
    }

    private fun toggle(id: PatternId) {
        var toSave: Set<PatternId>? = null
        local.update { l ->
            toSave = null
            val selection = l.selection ?: return@update l
            val known = data.value?.patterns ?: return@update l
            if (l.isSaving) return@update l
            when (val toggle = PatternPickerRules.toggle(selection, id, known, keepOne = savesOnTap)) {
                PatternPickerRules.Toggle.Unchanged -> l
                PatternPickerRules.Toggle.NeedsOne -> l.copy(needsOneHint = true)
                is PatternPickerRules.Toggle.Changed -> {
                    val changed = l.copy(selection = toggle.selection, needsOneHint = false)
                    if (savesOnTap) {
                        toSave = toggle.selection
                        changed.withTapQueued(toggle.selection)
                    } else {
                        changed
                    }
                }
            }
        }
        toSave?.let(::saveTap)
    }

    private fun Local.withTapQueued(selection: Set<PatternId>) =
        copy(tapWritesInFlight = tapWritesInFlight + 1, queuedSelection = selection)

    /** What the sheet opens with: a tap still saving, or else the stored active Patterns (spec 013 AC-7). */
    private fun Local.selectionToOpen(d: PlayData): Set<PatternId> =
        queuedSelection?.takeIf { tapWritesInFlight > 0 } ?: PatternPickerRules.open(d.snapshot.activePatterns, d.patterns)

    /**
     * Saves a tap of Game detail's sheet after every earlier one (spec 013 AC-7). A win it makes is announced at once,
     * with the sheet still open (AC-4). If the last queued save fails, the sheet shows what is stored again.
     */
    private fun saveTap(selection: Set<PatternId>) {
        viewModelScope.launch {
            val (result, fresh) = writes.withLock {
                val fresh = freshData() ?: return@withLock null to null
                // A finished Game is kept exactly as it was (spec 004 AC-6).
                if (fresh.snapshot.isFinished) return@withLock null to fresh
                setActivePatterns(gameId, fresh, selection) to fresh
            }
            local.update { l ->
                val done = l.copy(tapWritesInFlight = l.tapWritesInFlight - 1)
                when (result) {
                    is AppResult.Success -> done.copy(bingo = done.bingo + result.value)
                    is AppResult.Failure, null -> {
                        // The read inside the lock is the truth; if it failed too, the last snapshot seen.
                        val stored = fresh ?: data.value
                        val reverted = if (done.tapWritesInFlight == 0 && done.selection != null && stored != null) {
                            PatternPickerRules.open(stored.snapshot.activePatterns, stored.patterns)
                        } else {
                            done.selection
                        }
                        done.copy(saveFailed = true, selection = reverted)
                    }
                }
            }
        }
    }

    private fun confirm() {
        // Claim the save before the coroutine starts, so a second tap is ignored.
        fun Local.canStart() = !isSaving && !selection.isNullOrEmpty()
        val before = local.getAndUpdate { if (it.canStart()) it.copy(isSaving = true, saveFailed = false) else it }
        if (!before.canStart()) return
        val chosen = before.selection ?: return
        viewModelScope.launch {
            val result = writes.withLock {
                // A finished Game is kept exactly as it was (spec 004 AC-6): the change fails, nothing is written.
                freshData()?.takeUnless { it.snapshot.isFinished }?.let { setActivePatterns(gameId, it, chosen) }
            }
            when (result) {
                is AppResult.Success -> {
                    local.update { it.copy(isSaving = false, selection = null, pendingCreated = null, bingo = it.bingo + result.value) }
                    effectChannel.send(GamePatternsEffect.Confirmed)
                }
                is AppResult.Failure, null -> local.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    /** One read taken inside [writes]; null when it fails, so the caller shows an error. */
    private suspend fun freshData(): PlayData? =
        try {
            observePlay(gameId).first()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Not logged: there is no logger yet (tech-debt #7).
            null
        }

    private fun toUiState(d: PlayData?, l: Local): GamePatternsUiState {
        if (l.loadFailed) return GamePatternsUiState(isLoading = false, loadFailed = true)
        if (d == null) return GamePatternsUiState(isLoading = true)
        val s = d.snapshot
        return GamePatternsUiState(
            isLoading = false,
            active = d.patterns.filter { it.id in s.activePatterns }
                .map { ActivePatternUi(it.id.value, it.name, it.preview.sorted(), PlayRules.isWon(s, it.id), it.kind == PatternKind.LUCKY) },
            picker = l.selection?.let {
                PatternPickerRules.toUi(it, d.patterns, s.wins, l.isSaving, savesOnTap = savesOnTap, needsOneHint = l.needsOneHint)
            },
            saveFailed = l.saveFailed,
            bingo = PlayCardMapper(s, d.patterns).bingoUi(l.bingo),
        )
    }
}
