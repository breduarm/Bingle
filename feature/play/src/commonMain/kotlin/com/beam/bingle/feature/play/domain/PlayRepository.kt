package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/**
 * A Game's play state. The flows fail on a storage error or an unreadable row; collectors must `.catch`
 * them. The suspend functions return `AppError.Storage` instead, and a failed write stores nothing.
 */
internal interface PlayRepository {
    /** Each snapshot is read in one transaction, so a Call is never seen without its wins. */
    fun observeSnapshot(gameId: GameId): Flow<PlaySnapshot>

    fun observeEntry(gameId: GameId): Flow<PlayEntry>

    /** Records [number] as the next Call, with the [wins] it produced. */
    suspend fun recordCall(gameId: GameId, number: Int, wins: List<Win>): AppResult<Unit>

    /**
     * Removes the Call [number] wherever it is in the order, and stores [changes] with it, in one transaction
     * (spec 010 AC-5 to AC-7). Success(false) when [number] is not a Call of the Game.
     */
    suspend fun removeCall(gameId: GameId, number: Int, changes: WinChanges): AppResult<Boolean>

    /** Replaces the active Patterns and stores the wins activating them produced. */
    suspend fun setActivePatterns(gameId: GameId, ids: Set<PatternId>, newWins: List<Win>): AppResult<Unit>

    suspend fun applyWinChanges(gameId: GameId, changes: WinChanges): AppResult<Unit>

    /** Removes the Card [cardId] of [gameId]; its wins go with it (spec 013 AC-14). Success(false) when the Game has no such Card. */
    suspend fun deleteCard(gameId: GameId, cardId: CardId): AppResult<Boolean>

    /**
     * Finishes the Game at [at] (spec 004). Success(false) when there was nothing to finish: the Game is
     * already finished or has no Calls, so a second confirm changes nothing (AC-5).
     */
    suspend fun finishGame(gameId: GameId, at: Instant): AppResult<Boolean>
}
