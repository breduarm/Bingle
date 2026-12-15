package com.beam.bingle.feature.games.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.games.domain.DeleteGameUseCase
import com.beam.bingle.feature.games.domain.DeleteRules
import com.beam.bingle.feature.games.domain.GameContents
import com.beam.bingle.feature.games.domain.ObserveGameContentsUseCase
import com.beam.bingle.feature.games.domain.ObserveGameUseCase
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

/** Game detail's header (spec 001) and "Delete game" (spec 009 AC-1, AC-5 to AC-7, AC-16, AC-17). */
class GameDetailViewModel internal constructor(
    private val gameId: GameId,
    observeGame: ObserveGameUseCase,
    observeContents: ObserveGameContentsUseCase,
    private val deleteGame: DeleteGameUseCase,
) : ViewModel() {
    private data class DeleteState(
        val isPromptShown: Boolean = false,
        val isDeleting: Boolean = false,
        val failed: Boolean = false,
        val deleted: Boolean = false,
    )

    private val deleteState = MutableStateFlow(DeleteState())

    private val effectChannel = Channel<GameDetailEffect>(Channel.BUFFERED)
    val effects: Flow<GameDetailEffect> = effectChannel.receiveAsFlow()

    val uiState: StateFlow<GameDetailUiState> = combine(observeGame(gameId), observeContents(gameId), deleteState) { game, contents, delete ->
        Triple(game, contents, delete)
    }.transform { (game, contents, delete) ->
        when {
            // Our own delete removed it (the row can vanish before the delete call returns): keep the last
            // screen while leaving, rather than flash "not found". A failed delete never removes the row.
            game == null && (delete.isDeleting || delete.deleted) -> Unit
            game == null -> emit(GameDetailUiState.NotFound)
            game.finishedAt != null -> emit(GameDetailUiState.Finished)
            else -> emit(
                GameDetailUiState.Content(
                    nickname = game.nickname,
                    date = game.date,
                    cardCount = contents.cardCount,
                    callCount = contents.callCount,
                    isDeletePromptShown = delete.isPromptShown,
                    isDeleting = delete.isDeleting || delete.deleted,
                    deleteFailed = delete.failed,
                ),
            )
        }
    }
        .catch { emit(GameDetailUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GameDetailUiState.Loading)

    fun onEvent(event: GameDetailEvent) {
        when (event) {
            GameDetailEvent.DeleteTapped -> {
                val shown = uiState.value as? GameDetailUiState.Content ?: return // not loaded yet
                if (DeleteRules.needsConfirm(isFinished = false, GameContents(shown.cardCount, shown.callCount))) {
                    deleteState.update { if (it.isDeleting || it.deleted) it else it.copy(isPromptShown = true) }
                } else {
                    delete(fromPrompt = false) // nothing to lose: no prompt (AC-5a)
                }
            }
            // Only from the open prompt (AC-5).
            GameDetailEvent.DeleteConfirmed -> delete(fromPrompt = true)
            GameDetailEvent.DeleteDismissed -> deleteState.update { it.copy(isPromptShown = false) }
            GameDetailEvent.DeleteErrorShown -> deleteState.update { it.copy(failed = false) }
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
            when (deleteGame(gameId)) {
                // Gone either way: deleted now, or already by someone else.
                is AppResult.Success -> {
                    deleteState.update { it.copy(isDeleting = false, deleted = true) }
                    effectChannel.send(GameDetailEffect.Deleted)
                }
                is AppResult.Failure -> deleteState.update { it.copy(isDeleting = false, failed = true) }
            }
        }
    }
}
