package com.beam.bingle.feature.history.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.history.domain.LoadFinishedGameUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone

/** The read-only Finished game view (spec 004 AC-14 to AC-19). A finished Game never changes, so it is read once. */
class FinishedGameViewModel internal constructor(
    gameId: GameId,
    loadFinishedGame: LoadFinishedGameUseCase,
    timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {
    val uiState: StateFlow<FinishedGameUiState> = flow {
        emit(
            when (val result = loadFinishedGame(gameId)) {
                is AppResult.Failure -> FinishedGameUiState.Error
                is AppResult.Success -> result.value?.let { FinishedGameMapper.toContent(it, timeZone()) } ?: FinishedGameUiState.NotFound
            },
        )
    }.catch { emit(FinishedGameUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FinishedGameUiState.Loading)
}
