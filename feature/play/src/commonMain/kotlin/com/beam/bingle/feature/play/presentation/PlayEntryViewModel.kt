package com.beam.bingle.feature.play.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.play.domain.ObservePlayEntryUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** No events: tapping Play is navigation, wired by the app layer. */
class PlayEntryViewModel internal constructor(gameId: GameId, observeEntry: ObservePlayEntryUseCase) : ViewModel() {
    val uiState: StateFlow<PlayEntryUiState> = observeEntry(gameId)
        .map<_, PlayEntryUiState> { entry ->
            when {
                entry.isFinished -> PlayEntryUiState.Hidden
                entry.completeCards == 0 -> PlayEntryUiState.Disabled
                else -> PlayEntryUiState.Enabled(entry.callCount)
            }
        }
        .catch { emit(PlayEntryUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayEntryUiState.Loading)
}
