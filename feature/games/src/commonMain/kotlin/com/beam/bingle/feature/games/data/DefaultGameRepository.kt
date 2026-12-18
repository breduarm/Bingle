package com.beam.bingle.feature.games.data

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.GameDao
import com.beam.bingle.core.database.toEntity
import com.beam.bingle.core.database.toGame
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.games.domain.GameContents
import com.beam.bingle.feature.games.domain.GameCounts
import com.beam.bingle.feature.games.domain.GameRepository
import com.beam.bingle.feature.games.domain.GameWithSetup
import com.beam.bingle.feature.games.domain.SetupRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

internal class DefaultGameRepository(private val dao: GameDao) : GameRepository {
    override fun observeActiveGames(): Flow<List<GameWithSetup>> = dao.observeActiveWithSetup().map { rows ->
        rows.map { GameWithSetup(it.game.toGame(), SetupRules.resumeStep(it.cardCount, it.luckyCardCount, it.activePatternCount)) }
    }

    override fun observeGame(id: GameId): Flow<Game?> = dao.observeById(id.value).map { it?.toGame() }

    override suspend fun create(game: Game): AppResult<Unit> = storing {
        dao.insert(game.toEntity())
    }

    override suspend fun update(id: GameId, nickname: String, date: LocalDate): AppResult<Boolean> = storing {
        dao.update(id.value, nickname, date.toString()) > 0
    }

    override fun observeContents(id: GameId): Flow<GameContents> =
        dao.observeContents(id.value).map { GameContents(cardCount = it.cardCount, callCount = it.callCount) }

    override suspend fun delete(id: GameId): AppResult<Boolean> = storing {
        dao.delete(id.value) > 0
    }

    override fun observeCounts(): Flow<GameCounts> =
        dao.observeCounts().map { GameCounts(active = it.active, finished = it.finished) }

    override suspend fun deleteAll(): AppResult<Int> = storing { dao.deleteAll() }

    private inline fun <T> storing(write: () -> T): AppResult<T> =
        try {
            AppResult.Success(write())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Not logged: there is no logger yet, and the message may contain the nickname (tech-debt tracker).
            AppResult.Failure(AppError.Storage)
        }
}
