package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.flow.Flow

/** See [CardRepository.observeCards]: collectors must catch failures. */
internal class ObserveCardsUseCase(private val repository: CardRepository) {
    operator fun invoke(gameId: GameId): Flow<List<BingoCard>> = repository.observeCards(gameId)
}
