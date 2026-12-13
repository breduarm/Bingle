package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId

internal class LoadCardUseCase(private val repository: CardRepository) {
    suspend operator fun invoke(id: CardId): AppResult<BingoCard?> = repository.getCard(id)
}
