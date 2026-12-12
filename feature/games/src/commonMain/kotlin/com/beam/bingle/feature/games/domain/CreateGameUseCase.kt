package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import kotlinx.datetime.LocalDate
import kotlin.time.Clock

/** Validates the nickname and saves a new active Game (spec 001 AC-9 to AC-13, AC-19). */
internal class CreateGameUseCase(
    private val repository: GameRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
) {
    suspend operator fun invoke(rawNickname: String, date: LocalDate): CreateGameResult =
        when (val validation = Nickname.validate(rawNickname)) {
            is NicknameValidation.Invalid -> CreateGameResult.InvalidNickname(validation.error)
            is NicknameValidation.Valid -> {
                val game = Game(
                    id = GameId(idGenerator.newId()),
                    nickname = validation.nickname,
                    date = date,
                    createdAt = clock.now(),
                )
                when (val saved = repository.create(game)) {
                    is AppResult.Success -> CreateGameResult.Created(game.id)
                    is AppResult.Failure -> CreateGameResult.Failed(saved.error)
                }
            }
        }
}
