package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.CardId

/** No undo (spec 002 AC-42). */
internal class DeleteCardUseCase(private val repository: CardRepository) {
    suspend operator fun invoke(id: CardId): AppResult<Unit> = repository.delete(id)
}
