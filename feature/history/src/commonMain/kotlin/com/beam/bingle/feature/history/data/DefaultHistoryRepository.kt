package com.beam.bingle.feature.history.data

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.FinishedGamePatternEntity
import com.beam.bingle.core.database.GameDao
import com.beam.bingle.core.database.PlayDao
import com.beam.bingle.core.database.toCard
import com.beam.bingle.core.database.toGame
import com.beam.bingle.core.database.toWinPattern
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.history.domain.FinishedGame
import com.beam.bingle.feature.history.domain.FinishedGameSummary
import com.beam.bingle.feature.history.domain.HistoryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class DefaultHistoryRepository(private val gameDao: GameDao, private val playDao: PlayDao) : HistoryRepository {
    override fun observeFinishedGames(): Flow<List<FinishedGameSummary>> =
        gameDao.observeFinished().map { rows -> rows.map { FinishedGameSummary(it.game.toGame(), it.winCount) } }

    override fun observeGame(id: GameId): Flow<Game?> = gameDao.observeById(id.value).map { it?.toGame() }

    override suspend fun delete(id: GameId): AppResult<Boolean> =
        try {
            AppResult.Success(gameDao.delete(id.value) > 0)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Not logged: there is no logger yet (tech-debt #7).
            AppResult.Failure(AppError.Storage)
        }

    override suspend fun loadFinishedGame(id: GameId): AppResult<FinishedGame?> =
        try {
            val game = gameDao.getById(id.value)?.toGame()?.takeIf { it.finishedAt != null }
            // A finished Game never changes, so the Game row and its play rows can be read apart.
            AppResult.Success(
                game?.let {
                    val rows = playDao.loadPlay(id.value)
                    FinishedGame(
                        game = it,
                        cards = rows.cards.map { card -> card.toCard() },
                        calls = rows.calls.map { call -> call.number },
                        activePatterns = rows.activePatternIds.map(::PatternId).toSet(),
                        wins = rows.wins.map { w -> Win(CardId(w.cardId), PatternId(w.patternId), w.callNumber) },
                        customPatterns = playDao.loadFinishedPatterns(id.value).mapNotNull { it.readable() },
                    )
                },
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Not logged: there is no logger yet, and the message may contain user data (tech-debt #7).
            AppResult.Failure(AppError.Storage)
        }
}

// A copy the app didn't write can't be drawn; the view leaves its wins out rather than failing (as in spec 004).
// Not logged: there is no logger yet (tech debt #7).
private fun FinishedGamePatternEntity.readable(): WinPattern? = try {
    toWinPattern()
} catch (e: IllegalArgumentException) {
    null
}
