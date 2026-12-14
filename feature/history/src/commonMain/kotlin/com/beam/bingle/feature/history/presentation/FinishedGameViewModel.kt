package com.beam.bingle.feature.history.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.history.domain.ObserveFinishedGameUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone

/**
 * The read-only Finished game view (spec 004 AC-14 to AC-19). Its play never changes, so it is read once; the
 * nickname and date follow an edit (spec 008 AC-2, AC-3).
 */
class FinishedGameViewModel internal constructor(
    gameId: GameId,
    observeFinishedGame: ObserveFinishedGameUseCase,
    timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : ViewModel() {
    val uiState: StateFlow<FinishedGameUiState> = observeFinishedGame(gameId).map { result ->
        when (result) {
            is AppResult.Failure -> FinishedGameUiState.Error
            is AppResult.Success -> result.value?.let { FinishedGameMapper.toContent(it, timeZone()) } ?: FinishedGameUiState.NotFound
        }
    }.catch { emit(FinishedGameUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FinishedGameUiState.Loading)
}
