package com.beam.bingle.feature.games.presentation

import com.beam.bingle.feature.games.domain.NicknameError

sealed interface CreateGameError {
    data object NicknameRequired : CreateGameError
    data object NicknameTooLong : CreateGameError
    data object SaveFailed : CreateGameError
}

internal fun NicknameError.toUiError(): CreateGameError = when (this) {
    NicknameError.Blank -> CreateGameError.NicknameRequired
    NicknameError.TooLong -> CreateGameError.NicknameTooLong
}
