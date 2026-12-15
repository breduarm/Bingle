package com.beam.bingle.feature.games.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.games.domain.DeleteGameUseCase
import com.beam.bingle.feature.games.domain.ObserveActiveGamesUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * "Create game" and row taps are navigation, wired by the app layer. Home's one event is a row's swipe delete
 * (spec 009 AC-5b). Its effects open Create game when the app starts with no active Games (spec 008 AC-7 to AC-10),
 * and report a failed delete.
 */
class HomeViewModel internal constructor(
    observeActiveGames: ObserveActiveGamesUseCase,
    private val deleteGame: DeleteGameUseCase,
) : ViewModel() {
    private val effectChannel = Channel<HomeEffect>(Channel.BUFFERED)
    val effects: Flow<HomeEffect> = effectChannel.receiveAsFlow()

    init {
        // Decided once, by the first look at the Games: later changes (e.g. Cancel on the empty Home) never reopen it.
        viewModelScope.launch {
            val noActiveGames = try {
                observeActiveGames().first().isEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Not logged (tech debt #7): the same failure shows as Home's error state, which Create game would hide.
                false
            }
            if (noActiveGames) effectChannel.send(HomeEffect.OpenCreateGame)
        }
    }

    /** Games being deleted, so a second tap on the same row deletes once (AC-16). Touched only on the main thread. */
    private val deleting = mutableSetOf<String>()

    fun onEvent(event: HomeEvent) {
        when (event) {
            is HomeEvent.DeleteGame -> {
                if (!deleting.add(event.id)) return
                viewModelScope.launch {
                    try {
                        // Success(false): already gone, which is what the user wanted.
                        if (deleteGame(GameId(event.id)) is AppResult.Failure) effectChannel.send(HomeEffect.DeleteFailed)
                    } finally {
                        deleting.remove(event.id)
                    }
                }
            }
        }
    }

    val uiState: StateFlow<HomeUiState> = observeActiveGames()
        .map<_, HomeUiState> { games ->
            if (games.isEmpty()) HomeUiState.Empty else HomeUiState.Content(games.map { it.game.toRow(it.setupStep) })
        }
        .catch { emit(HomeUiState.Error) } // a read failure must not crash the app; cancellation is not caught here
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)
}
