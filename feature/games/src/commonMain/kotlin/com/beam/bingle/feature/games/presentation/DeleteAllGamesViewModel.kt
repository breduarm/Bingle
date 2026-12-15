package com.beam.bingle.feature.games.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.feature.games.domain.DeleteAllGamesUseCase
import com.beam.bingle.feature.games.domain.DeleteRules
import com.beam.bingle.feature.games.domain.GameCounts
import com.beam.bingle.feature.games.domain.ObserveGameCountsUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** "Delete all games" in Settings (spec 009 AC-11 to AC-17): who sees it, the warning, and the delete. */
class DeleteAllGamesViewModel internal constructor(
    observeCounts: ObserveGameCountsUseCase,
    private val deleteAllGames: DeleteAllGamesUseCase,
) : ViewModel() {
    private data class DeleteState(
        val isWarningShown: Boolean = false,
        val isDeleting: Boolean = false,
        val failed: Boolean = false,
    )

    private val deleteState = MutableStateFlow(DeleteState())

    private val effectChannel = Channel<DeleteAllGamesEffect>(Channel.BUFFERED)
    val effects: Flow<DeleteAllGamesEffect> = effectChannel.receiveAsFlow()

    // A read error hides the section: Settings still works without it. Once hidden, an open warning is closed for
    // good, so it can't confirm or come back when the count rises again (AC-11).
    private val counts = observeCounts()
        .catch { emit(GameCounts(active = 0, finished = 0)) }
        .onEach { if (!DeleteRules.showsDeleteAll(it)) deleteState.update { state -> state.copy(isWarningShown = false) } }

    val uiState: StateFlow<DeleteAllGamesUiState> = combine(counts, deleteState) { counts, delete ->
        val visible = DeleteRules.showsDeleteAll(counts)
        DeleteAllGamesUiState(
            isVisible = visible,
            activeCount = counts.active,
            finishedCount = counts.finished,
            isWarningShown = delete.isWarningShown && visible, // the same pass as the count, before onEach's reset lands
            isDeleting = delete.isDeleting,
            deleteFailed = delete.failed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DeleteAllGamesUiState())

    fun onEvent(event: DeleteAllGamesEvent) {
        when (event) {
            DeleteAllGamesEvent.DeleteAllTapped -> {
                if (!uiState.value.isVisible) return // not offered (AC-11)
                deleteState.update { if (it.isDeleting) it else it.copy(isWarningShown = true) }
            }
            DeleteAllGamesEvent.DeleteAllConfirmed -> deleteAll()
            DeleteAllGamesEvent.DeleteAllDismissed -> deleteState.update { it.copy(isWarningShown = false) }
            DeleteAllGamesEvent.DeleteErrorShown -> deleteState.update { it.copy(failed = false) }
        }
    }

    private fun deleteAll() {
        // Only from the open warning, while still offered, and once: claimed before the coroutine starts (AC-13, AC-16).
        if (!uiState.value.isVisible) return
        fun DeleteState.canStart() = isWarningShown && !isDeleting
        val before = deleteState.getAndUpdate {
            if (it.canStart()) it.copy(isWarningShown = false, isDeleting = true, failed = false) else it
        }
        if (!before.canStart()) return
        viewModelScope.launch {
            when (deleteAllGames()) {
                is AppResult.Success -> {
                    deleteState.update { it.copy(isDeleting = false) }
                    effectChannel.send(DeleteAllGamesEffect.AllDeleted)
                }
                is AppResult.Failure -> deleteState.update { it.copy(isDeleting = false, failed = true) }
            }
        }
    }
}
