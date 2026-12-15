package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId

/**
 * Deletes a Game with everything in it: its Cards and Drafts, Calls, active Patterns and wins (spec 009 AC-7). All
 * of it goes, or nothing does (AC-17). Patterns are not part of a Game and stay (AC-10). Success(false) when there is
 * no such Game.
 */
internal class DeleteGameUseCase(private val repository: GameRepository) {
    suspend operator fun invoke(id: GameId): AppResult<Boolean> = repository.delete(id)
}
