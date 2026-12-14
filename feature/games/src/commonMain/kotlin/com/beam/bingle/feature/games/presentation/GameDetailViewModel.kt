package com.beam.bingle.feature.games.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.games.domain.ObserveGameUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class GameDetailViewModel internal constructor(gameId: GameId, observeGame: ObserveGameUseCase) : ViewModel() {
    val uiState: StateFlow<GameDetailUiState> = observeGame(gameId)
        .map<_, GameDetailUiState> { game ->
            when {
                game == null -> GameDetailUiState.NotFound
                game.finishedAt != null -> GameDetailUiState.Finished
                else -> GameDetailUiState.Content(game.nickname, game.date)
            }
        }
        .catch { emit(GameDetailUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GameDetailUiState.Loading)
}
