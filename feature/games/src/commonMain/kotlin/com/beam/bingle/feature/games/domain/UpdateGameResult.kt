package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppError

internal sealed interface UpdateGameResult {
    data object Updated : UpdateGameResult

    data class InvalidNickname(val error: NicknameError) : UpdateGameResult

    /** The Game was deleted meanwhile: nothing was saved. */
    data object NotFound : UpdateGameResult

    data class Failed(val error: AppError) : UpdateGameResult
}
