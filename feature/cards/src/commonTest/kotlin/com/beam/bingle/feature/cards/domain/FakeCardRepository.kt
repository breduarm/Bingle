package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Keeps cards in memory, ordered like the real DAO (createdAt, then id). */
internal class FakeCardRepository(vararg initial: BingoCard) : CardRepository {
    val cards = MutableStateFlow(initial.toList())
    var failWrites = false
    var failReads = false
    var saveCount = 0
    var deleteCount = 0

    /** When set, observing fails with this exception, like a broken database read. */
    var observeFailure: Exception? = null

    /** When set, [save] and [delete] suspend until the test completes it, so a write can be "in progress". */
    var writeGate: CompletableDeferred<Unit>? = null

    private fun ordered(gameId: GameId) =
        cards.value.filter { it.gameId == gameId }.sortedWith(compareBy({ it.createdAt }, { it.id.value }))

    override fun observeCards(gameId: GameId): Flow<List<BingoCard>> = cards.map {
        observeFailure?.let { throw it }
        ordered(gameId)
    }

    override suspend fun getCards(gameId: GameId): AppResult<List<BingoCard>> =
        if (failReads) AppResult.Failure(AppError.Storage) else AppResult.Success(ordered(gameId))

    override suspend fun getCard(id: CardId): AppResult<BingoCard?> =
        if (failReads) AppResult.Failure(AppError.Storage) else AppResult.Success(cards.value.firstOrNull { it.id == id })

    override suspend fun save(card: BingoCard): AppResult<Unit> {
        writeGate?.await()
        if (failWrites) return AppResult.Failure(AppError.Storage)
        saveCount++
        cards.value = cards.value.filterNot { it.id == card.id } + card
        return AppResult.Success(Unit)
    }

    override suspend fun delete(id: CardId): AppResult<Unit> {
        writeGate?.await()
        if (failWrites) return AppResult.Failure(AppError.Storage)
        deleteCount++
        cards.value = cards.value.filterNot { it.id == id }
        return AppResult.Success(Unit)
    }
}
