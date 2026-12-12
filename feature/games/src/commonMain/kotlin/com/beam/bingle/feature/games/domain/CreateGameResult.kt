package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.model.GameId

internal sealed interface CreateGameResult {
    data class Created(val id: GameId) : CreateGameResult

    data class InvalidNickname(val error: NicknameError) : CreateGameResult

    data class Failed(val error: AppError) : CreateGameResult
}
