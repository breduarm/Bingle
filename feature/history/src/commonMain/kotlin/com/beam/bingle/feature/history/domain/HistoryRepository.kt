package com.beam.bingle.feature.history.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.flow.Flow

/** Finished Games. The flow fails on a storage error; collectors must `.catch` it. */
internal interface HistoryRepository {
    /** Most recently finished first (spec 004 AC-11). */
    fun observeFinishedGames(): Flow<List<FinishedGameSummary>>

    /** The finished Game with [id], or null when there is none or it is still active. */
    suspend fun loadFinishedGame(id: GameId): AppResult<FinishedGame?>
}
