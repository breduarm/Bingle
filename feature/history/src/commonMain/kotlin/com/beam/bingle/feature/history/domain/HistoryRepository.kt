package com.beam.bingle.feature.history.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.flow.Flow

/** Finished Games. The flow fails on a storage error; collectors must `.catch` it. */
internal interface HistoryRepository {
    /** Most recently finished first (spec 004 AC-11). */
    fun observeFinishedGames(): Flow<List<FinishedGameSummary>>

    /** The finished Game with [id], or null when there is none or it is still active. */
    suspend fun loadFinishedGame(id: GameId): AppResult<FinishedGame?>

    /** The Game row alone, kept current: a finished Game's nickname and date can be edited (spec 008). Fails like the flows above. */
    fun observeGame(id: GameId): Flow<Game?>

    /** Deletes a Game with everything it kept, atomically (spec 009 AC-8, AC-17). Success(false) when there is no such Game. */
    suspend fun delete(id: GameId): AppResult<Boolean>
}
