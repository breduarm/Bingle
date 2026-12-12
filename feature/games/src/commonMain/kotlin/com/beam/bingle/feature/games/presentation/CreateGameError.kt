package com.beam.bingle.feature.games.presentation

sealed interface CreateGameError {
    data object NicknameRequired : CreateGameError
    data object NicknameTooLong : CreateGameError
    data object SaveFailed : CreateGameError
}
