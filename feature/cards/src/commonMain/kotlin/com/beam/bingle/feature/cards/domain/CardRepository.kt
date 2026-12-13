package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.flow.Flow

internal interface CardRepository {
    /**
     * A Game's Cards and Drafts, in the order they were first saved (spec 002 AC-4).
     * The flow fails on a storage error or an unreadable row; collectors must `.catch` it and show an
     * error state, as the games ViewModels do. The suspend functions return `AppError.Storage` instead.
     */
    fun observeCards(gameId: GameId): Flow<List<BingoCard>>

    suspend fun getCards(gameId: GameId): AppResult<List<BingoCard>>

    suspend fun getCard(id: CardId): AppResult<BingoCard?>

    /** Adds the Card, or replaces the one with the same id. */
    suspend fun save(card: BingoCard): AppResult<Unit>

    suspend fun delete(id: CardId): AppResult<Unit>
}
