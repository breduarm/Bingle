package com.beam.bingle.feature.history.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.feature.history.domain.ObserveFinishedGamesUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** History (spec 004 AC-11 to AC-13). No events: a row tap and back are navigation, wired by the app layer. */
class HistoryViewModel internal constructor(observeFinishedGames: ObserveFinishedGamesUseCase) : ViewModel() {
    val uiState: StateFlow<HistoryUiState> = observeFinishedGames()
        .map<_, HistoryUiState> { games ->
            if (games.isEmpty()) {
                HistoryUiState.Empty
            } else {
                HistoryUiState.Content(games.map { HistoryRowUi(it.game.id.value, it.game.nickname, it.game.date, it.winCount) })
            }
        }
        .catch { emit(HistoryUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState.Loading)
}
