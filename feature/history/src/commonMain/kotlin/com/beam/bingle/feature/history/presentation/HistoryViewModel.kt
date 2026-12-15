package com.beam.bingle.feature.history.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.history.domain.DeleteFinishedGameUseCase
import com.beam.bingle.feature.history.domain.ObserveFinishedGamesUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * History (spec 004 AC-11 to AC-13). A row tap and back are navigation, wired by the app layer. Its one event is a
 * row's swipe delete (spec 009 AC-5b); its one effect reports a failed delete.
 */
class HistoryViewModel internal constructor(
    observeFinishedGames: ObserveFinishedGamesUseCase,
    private val deleteFinishedGame: DeleteFinishedGameUseCase,
) : ViewModel() {
    private val effectChannel = Channel<HistoryEffect>(Channel.BUFFERED)
    val effects: Flow<HistoryEffect> = effectChannel.receiveAsFlow()

    /** Games being deleted, so a second tap on the same row deletes once (AC-16). Touched only on the main thread. */
    private val deleting = mutableSetOf<String>()

    fun onEvent(event: HistoryEvent) {
        when (event) {
            is HistoryEvent.DeleteGame -> {
                if (!deleting.add(event.id)) return
                viewModelScope.launch {
                    try {
                        // Success(false): already gone, which is what the user wanted.
                        if (deleteFinishedGame(GameId(event.id)) is AppResult.Failure) effectChannel.send(HistoryEffect.DeleteFailed)
                    } finally {
                        deleting.remove(event.id)
                    }
                }
            }
        }
    }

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
