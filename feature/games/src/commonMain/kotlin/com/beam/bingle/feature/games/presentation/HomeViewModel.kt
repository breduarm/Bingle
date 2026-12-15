package com.beam.bingle.feature.games.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
 * Home has no events of its own: "Create game" and row taps are navigation, wired by the app layer. Its one effect
 * opens Create game when the app starts with no active Games (spec 008 AC-7 to AC-10).
 */
class HomeViewModel internal constructor(observeActiveGames: ObserveActiveGamesUseCase) : ViewModel() {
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

    val uiState: StateFlow<HomeUiState> = observeActiveGames()
        .map<_, HomeUiState> { games ->
            if (games.isEmpty()) HomeUiState.Empty else HomeUiState.Content(games.map { it.toRow() })
        }
        .catch { emit(HomeUiState.Error) } // a read failure must not crash the app; cancellation is not caught here
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)
}
