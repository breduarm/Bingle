package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import kotlinx.datetime.LocalDate

/**
 * Edits a Game's nickname and date, active or finished (spec 008 AC-3). The nickname rules are spec 001's
 * (AC-11 to AC-13, AC-19); any date can be chosen (AC-9). Cards, Calls and wins are untouched.
 */
internal class UpdateGameUseCase(private val repository: GameRepository) {
    suspend operator fun invoke(id: GameId, rawNickname: String, date: LocalDate): UpdateGameResult =
        when (val validation = Nickname.validate(rawNickname)) {
            is NicknameValidation.Invalid -> UpdateGameResult.InvalidNickname(validation.error)
            is NicknameValidation.Valid -> when (val saved = repository.update(id, validation.nickname, date)) {
                is AppResult.Success -> if (saved.value) UpdateGameResult.Updated else UpdateGameResult.NotFound
                is AppResult.Failure -> UpdateGameResult.Failed(saved.error)
            }
        }
}
