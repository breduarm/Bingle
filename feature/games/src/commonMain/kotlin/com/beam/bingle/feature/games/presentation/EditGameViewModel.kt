package com.beam.bingle.feature.games.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.games.domain.Nickname
import com.beam.bingle.feature.games.domain.ObserveGameUseCase
import com.beam.bingle.feature.games.domain.TodayProvider
import com.beam.bingle.feature.games.domain.UpdateGameResult
import com.beam.bingle.feature.games.domain.UpdateGameUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * "Edit game" (spec 008 AC-1 to AC-6): Create game's form and events, filled in with an active or finished Game's
 * nickname and date, saving over that Game. A confirm ends in [CreateGameEffect.Confirmed] (spec 012 AC-9); a cancel,
 * or a Game that can't be opened, in [CreateGameEffect.Close]. An error keeps the form open.
 */
class EditGameViewModel internal constructor(
    private val gameId: GameId,
    observeGame: ObserveGameUseCase,
    private val updateGame: UpdateGameUseCase,
    todayProvider: TodayProvider,
) : ViewModel() {
    // The date is a placeholder until the Game is read; nothing is editable while loading.
    private val state = MutableStateFlow(CreateGameUiState(date = todayProvider.today(), isLoading = true))
    val uiState: StateFlow<CreateGameUiState> = state.asStateFlow()

    private val effectChannel = Channel<CreateGameEffect>(Channel.BUFFERED)
    val effects: Flow<CreateGameEffect> = effectChannel.receiveAsFlow()

    /** The stored Game, to tell an unchanged confirm (AC-4). Null until loaded. */
    private var original: Game? = null

    init {
        viewModelScope.launch {
            val game = try {
                observeGame(gameId).first()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null // a read failure: there is nothing to edit
            }
            if (game == null) {
                // Deleted meanwhile, or unreadable: leave, as the screen behind already shows the truth.
                effectChannel.send(CreateGameEffect.Close)
                return@launch
            }
            original = game
            state.update {
                it.copy(
                    nickname = game.nickname,
                    nicknameLength = Nickname.length(game.nickname),
                    date = game.date,
                    isLoading = false,
                )
            }
        }
    }

    fun onEvent(event: CreateGameEvent) {
        when (event) {
            is CreateGameEvent.NicknameChanged -> state.update {
                it.copy(nickname = event.nickname, nicknameLength = Nickname.length(event.nickname), error = null)
            }
            is CreateGameEvent.DateChanged -> state.update { it.copy(date = event.date, error = null) }
            CreateGameEvent.Confirm -> confirm()
            // Ignored while saving: the save ends the form anyway (AC-5).
            CreateGameEvent.Cancel -> if (!state.value.isSaving) effectChannel.trySend(CreateGameEffect.Close)
        }
    }

    private fun confirm() {
        val game = original ?: return // still loading, or nothing to edit
        // Atomically claim the save before the coroutine starts, so a second tap is ignored (AC-5).
        val current = state.getAndUpdate { if (it.isSaving) it else it.copy(isSaving = true, error = null) }
        if (current.isSaving) return
        if (current.nickname.trim() == game.nickname && current.date == game.date) {
            effectChannel.trySend(CreateGameEffect.Confirmed) // nothing changed: nothing to save (AC-4)
            return
        }
        viewModelScope.launch {
            when (val result = updateGame(gameId, current.nickname, current.date)) {
                // Stay in "saving" so nothing more is sent before the screen closes.
                UpdateGameResult.Updated -> effectChannel.send(CreateGameEffect.Confirmed)
                is UpdateGameResult.InvalidNickname -> state.update { it.copy(isSaving = false, error = result.error.toUiError()) }
                // The Game vanished meanwhile: nothing was saved, as with a storage failure (AC-6).
                UpdateGameResult.NotFound, is UpdateGameResult.Failed -> state.update {
                    it.copy(isSaving = false, error = CreateGameError.SaveFailed)
                }
            }
        }
    }
}
