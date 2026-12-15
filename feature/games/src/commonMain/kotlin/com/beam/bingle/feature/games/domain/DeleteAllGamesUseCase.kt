package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppResult

/**
 * Deletes every Game, active and finished, with everything in each (spec 009 AC-15). All go, or none do (AC-17).
 * Built-in and custom Patterns stay. @return Games deleted.
 */
internal class DeleteAllGamesUseCase(private val repository: GameRepository) {
    suspend operator fun invoke(): AppResult<Int> = repository.deleteAll()
}
