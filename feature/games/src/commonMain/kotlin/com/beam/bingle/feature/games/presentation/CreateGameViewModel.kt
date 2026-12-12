package com.beam.bingle.feature.games.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.feature.games.domain.CreateGameResult
import com.beam.bingle.feature.games.domain.CreateGameUseCase
import com.beam.bingle.feature.games.domain.Nickname
import com.beam.bingle.feature.games.domain.NicknameError
import com.beam.bingle.feature.games.domain.TodayProvider
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CreateGameViewModel internal constructor(
    private val createGame: CreateGameUseCase,
    todayProvider: TodayProvider,
) : ViewModel() {
    private val state = MutableStateFlow(CreateGameUiState(date = todayProvider.today()))
    val uiState: StateFlow<CreateGameUiState> = state.asStateFlow()

    private val effectChannel = Channel<CreateGameEffect>(Channel.BUFFERED)
    val effects: Flow<CreateGameEffect> = effectChannel.receiveAsFlow()

    fun onEvent(event: CreateGameEvent) {
        when (event) {
            is CreateGameEvent.NicknameChanged -> state.update {
                it.copy(nickname = event.nickname, nicknameLength = Nickname.length(event.nickname), error = null)
            }
            is CreateGameEvent.DateChanged -> state.update { it.copy(date = event.date) }
            CreateGameEvent.Confirm -> confirm()
            // Ignored while saving: the save can't be taken back, and it ends in navigation (AC-14).
            CreateGameEvent.Cancel -> if (!state.value.isSaving) effectChannel.trySend(CreateGameEffect.Close)
        }
    }

    private fun confirm() {
        // Atomically claim the save before the coroutine starts, so a second tap is ignored (AC-15).
        val current = state.getAndUpdate { if (it.isSaving) it else it.copy(isSaving = true, error = null) }
        if (current.isSaving) return
        viewModelScope.launch {
            when (val result = createGame(current.nickname, current.date)) {
                // Stay in "saving" so nothing more can be created before navigation happens.
                is CreateGameResult.Created -> effectChannel.send(CreateGameEffect.NavigateToDetail(result.id.value))
                is CreateGameResult.InvalidNickname -> state.update {
                    it.copy(isSaving = false, error = result.error.toUiError())
                }
                is CreateGameResult.Failed -> state.update {
                    it.copy(isSaving = false, error = CreateGameError.SaveFailed)
                }
            }
        }
    }

    private fun NicknameError.toUiError(): CreateGameError = when (this) {
        NicknameError.Blank -> CreateGameError.NicknameRequired
        NicknameError.TooLong -> CreateGameError.NicknameTooLong
    }
}
