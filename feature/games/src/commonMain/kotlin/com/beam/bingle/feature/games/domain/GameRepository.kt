package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

internal interface GameRepository {
    /** Active Games, ordered by date (newest first), then by creation (most recent first). */
    fun observeActiveGames(): Flow<List<Game>>

    /** The Game with [id], or null if there is none. */
    fun observeGame(id: GameId): Flow<Game?>

    suspend fun create(game: Game): AppResult<Unit>

    /** Sets the nickname and date of any Game, active or finished (spec 008). Success(false) when there is no such Game. */
    suspend fun update(id: GameId, nickname: String, date: LocalDate): AppResult<Boolean>

    /** How many Cards (Drafts included) and Calls the Game has; zeros for no such Game (spec 009 AC-5). Fails like [observeGame]. */
    fun observeContents(id: GameId): Flow<GameContents>

    /** Deletes a Game, active or finished, with everything in it, atomically (spec 009). Success(false) when there is no such Game. */
    suspend fun delete(id: GameId): AppResult<Boolean>
}
