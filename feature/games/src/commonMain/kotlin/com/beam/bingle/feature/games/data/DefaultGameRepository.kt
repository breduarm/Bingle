package com.beam.bingle.feature.games.data

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.GameDao
import com.beam.bingle.core.database.toEntity
import com.beam.bingle.core.database.toGame
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.games.domain.GameRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class DefaultGameRepository(private val dao: GameDao) : GameRepository {
    override fun observeActiveGames(): Flow<List<Game>> = dao.observeActive().map { rows -> rows.map { it.toGame() } }

    override fun observeGame(id: GameId): Flow<Game?> = dao.observeById(id.value).map { it?.toGame() }

    override suspend fun create(game: Game): AppResult<Unit> =
        try {
            dao.insert(game.toEntity())
            AppResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Not logged: there is no logger yet, and the message may contain the nickname (tech-debt tracker).
            AppResult.Failure(AppError.Storage)
        }
}
