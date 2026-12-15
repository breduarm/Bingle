package com.beam.bingle.feature.play.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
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
        val isSaving: Boolean = false,
        val saveFailed: Boolean = false,
        val bingo: List<Win> = emptyList(),
    )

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
                        val opened = if (openPickerAtStart && !l.pickerOpenedAtStart) {
                            l.copy(pickerOpenedAtStart = true, selection = PatternPickerRules.open(fresh.snapshot.activePatterns, fresh.patterns))
                        } else {
                            l
                        }
                        opened.resolvePendingCreated(fresh)
                    }
                }
        }
    }

    fun onEvent(event: GamePatternsEvent) {
        when (event) {
            GamePatternsEvent.OpenPicker -> local.update { l ->
                val d = data.value
                if (d == null || d.snapshot.isFinished || l.bingo.isNotEmpty() || l.selection != null) l
                else l.copy(selection = PatternPickerRules.open(d.snapshot.activePatterns, d.patterns))
            }
            is GamePatternsEvent.TogglePattern -> local.update { l ->
                val selection = l.selection ?: return@update l
                val known = data.value?.patterns ?: return@update l
                if (l.isSaving) l else PatternPickerRules.toggle(selection, PatternId(event.patternId), known)?.let { l.copy(selection = it) } ?: l
            }
            is GamePatternsEvent.PatternCreated -> local.update { l ->
                if (l.selection == null || l.isSaving) return@update l
                val pending = l.copy(pendingCreated = PatternId(event.patternId))
                data.value?.let { pending.resolvePendingCreated(it) } ?: pending
            }
            GamePatternsEvent.ConfirmPicker -> confirm()
            GamePatternsEvent.DismissPicker -> local.update { if (it.isSaving) it else it.copy(selection = null, pendingCreated = null) }
            GamePatternsEvent.DismissBingo -> local.update { it.copy(bingo = emptyList()) }
            GamePatternsEvent.SaveErrorShown -> local.update { it.copy(saveFailed = false) }
        }
    }

    private fun Local.resolvePendingCreated(d: PlayData): Local {
        val id = pendingCreated ?: return this
        val selection = selection ?: return copy(pendingCreated = null)
        return PatternPickerRules.withCreated(selection, id, d.patterns)?.let { copy(selection = it, pendingCreated = null) } ?: this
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
                .map { ActivePatternUi(it.id.value, it.name, it.preview.sorted(), PlayRules.isWon(s, it.id)) },
            picker = l.selection?.let { PatternPickerRules.toUi(it, d.patterns, s.wins, l.isSaving) },
            saveFailed = l.saveFailed,
            bingo = PlayCardMapper(s).bingoUi(l.bingo, d.patterns),
        )
    }
}
