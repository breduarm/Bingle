package com.beam.bingle.feature.games.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.feature.games.domain.ObserveActiveGamesUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Home has no events of its own: "Create game" and row taps are navigation, wired by the app layer. */
class HomeViewModel internal constructor(observeActiveGames: ObserveActiveGamesUseCase) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = observeActiveGames()
        .map<_, HomeUiState> { games ->
            if (games.isEmpty()) HomeUiState.Empty else HomeUiState.Content(games.map { it.toRow() })
        }
        .catch { emit(HomeUiState.Error) } // a read failure must not crash the app; cancellation is not caught here
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)
}
