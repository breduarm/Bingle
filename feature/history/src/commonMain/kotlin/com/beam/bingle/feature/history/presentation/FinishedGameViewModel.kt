package com.beam.bingle.feature.history.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.history.domain.DeleteFinishedGameUseCase
import com.beam.bingle.feature.history.domain.ObserveFinishedGameUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone

/**
 * The read-only Finished game view (spec 004 AC-14 to AC-19). Its play never changes, so it is read once; the
 * nickname and date follow an edit (spec 008 AC-2, AC-3). "Delete game" always asks first (spec 009 AC-5, AC-8).
 */
class FinishedGameViewModel internal constructor(
    private val gameId: GameId,
    observeFinishedGame: ObserveFinishedGameUseCase,
    private val deleteFinishedGame: DeleteFinishedGameUseCase,
    timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {
    private data class DeleteState(
        val isPromptShown: Boolean = false,
        val isDeleting: Boolean = false,
        val failed: Boolean = false,
        val deleted: Boolean = false,
    )

    private val deleteState = MutableStateFlow(DeleteState())

    private val effectChannel = Channel<FinishedGameEffect>(Channel.BUFFERED)
    val effects: Flow<FinishedGameEffect> = effectChannel.receiveAsFlow()

    val uiState: StateFlow<FinishedGameUiState> = combine(observeFinishedGame(gameId), deleteState) { result, delete ->
        result to delete
    }.transform { (result, delete) ->
        when (result) {
            is AppResult.Failure -> emit(FinishedGameUiState.Error)
            is AppResult.Success -> {
                val game = result.value
                when {
                    // Our own delete removed it (the row can vanish before the delete call returns): keep the last
                    // screen while leaving, rather than flash "not found". A failed delete never removes the row.
                    game == null && (delete.isDeleting || delete.deleted) -> Unit
                    game == null -> emit(FinishedGameUiState.NotFound)
                    else -> emit(
                        FinishedGameMapper.toContent(game, timeZone()).copy(
                            isDeletePromptShown = delete.isPromptShown,
                            isDeleting = delete.isDeleting || delete.deleted,
                            deleteFailed = delete.failed,
                        ),
                    )
                }
            }
        }
    }.catch { emit(FinishedGameUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FinishedGameUiState.Loading)

    fun onEvent(event: FinishedGameEvent) {
        when (event) {
            FinishedGameEvent.DeleteTapped -> {
                if (uiState.value !is FinishedGameUiState.Content) return // not loaded yet
                deleteState.update { if (it.isDeleting || it.deleted) it else it.copy(isPromptShown = true) }
            }
            // Only from the open prompt: a finished Game is never deleted without asking (AC-5).
            FinishedGameEvent.DeleteConfirmed -> delete(fromPrompt = true)
            FinishedGameEvent.DeleteDismissed -> deleteState.update { it.copy(isPromptShown = false) }
            FinishedGameEvent.DeleteErrorShown -> deleteState.update { it.copy(failed = false) }
        }
    }

    private fun delete(fromPrompt: Boolean) {
        // Claim the delete before the coroutine starts, so a second tap is ignored (AC-16).
        fun DeleteState.canStart() = !isDeleting && !deleted && (!fromPrompt || isPromptShown)
        val before = deleteState.getAndUpdate {
            if (it.canStart()) it.copy(isPromptShown = false, isDeleting = true, failed = false) else it
        }
        if (!before.canStart()) return
        viewModelScope.launch {
            when (deleteFinishedGame(gameId)) {
                is AppResult.Success -> {
                    deleteState.update { it.copy(isDeleting = false, deleted = true) }
                    effectChannel.send(FinishedGameEffect.Deleted)
                }
                is AppResult.Failure -> deleteState.update { it.copy(isDeleting = false, failed = true) }
            }
        }
    }
}
