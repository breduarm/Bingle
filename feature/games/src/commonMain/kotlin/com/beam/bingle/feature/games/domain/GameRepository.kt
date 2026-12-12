package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.flow.Flow

internal interface GameRepository {
    /** Active Games, ordered by date (newest first), then by creation (most recent first). */
    fun observeActiveGames(): Flow<List<Game>>

    /** The Game with [id], or null if there is none. */
    fun observeGame(id: GameId): Flow<Game?>

    suspend fun create(game: Game): AppResult<Unit>
}
