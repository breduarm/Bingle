package com.beam.bingle.feature.cards.data

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.CardDao
import com.beam.bingle.core.database.toCard
import com.beam.bingle.core.database.toEntity
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.cards.domain.CardRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

internal class DefaultCardRepository(private val dao: CardDao) : CardRepository {
    override fun observeCards(gameId: GameId): Flow<List<BingoCard>> =
        dao.observeByGame(gameId.value).map { rows -> rows.map { it.toCard() } }

    override suspend fun getCards(gameId: GameId): AppResult<List<BingoCard>> = storage { observeCards(gameId).first() }

    override suspend fun getCard(id: CardId): AppResult<BingoCard?> = storage { dao.getById(id.value)?.toCard() }

    override suspend fun save(card: BingoCard): AppResult<Unit> = storage { dao.upsert(card.toEntity()) }

    override suspend fun delete(id: CardId): AppResult<Unit> = storage { dao.delete(id.value) }

    private suspend fun <T> storage(block: suspend () -> T): AppResult<T> =
        try {
            AppResult.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Not logged: there is no logger yet, and the message may contain a label (tech-debt #7).
            AppResult.Failure(AppError.Storage)
        }
}
