package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.CardRules
import com.beam.bingle.core.model.GameId
import kotlin.time.Clock

/**
 * Saves a new or existing Card (spec 002 AC-24 to AC-29, AC-33, AC-38, AC-40, AC-41).
 *
 * @param existing the Card being edited, or null for a new one. An edit keeps its id and `createdAt`,
 *   so it keeps its place in the list.
 * @param asDraft save even when the Card breaks a rule. Only a Card that is still invalid skips the duplicate check.
 * @param allowDuplicate the user chose "Save anyway".
 */
internal class SaveCardUseCase(
    private val repository: CardRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        gameId: GameId,
        existing: CardId?,
        layout: CardLayout,
        rawLabel: String,
        asDraft: Boolean,
        allowDuplicate: Boolean,
    ): SaveCardResult {
        val label = when (val validation = CardLabel.validate(rawLabel)) {
            is CardLabelValidation.Valid -> validation.label
            CardLabelValidation.TooLong -> return SaveCardResult.InvalidLabel
        }
        val validation = CardRules.validate(layout)
        if (!asDraft && !validation.isValid) return SaveCardResult.Invalid(validation)

        // Judged by the Cells, not by how the user saved: a valid Card is never a Draft (AC-29).
        if (validation.isValid && !allowDuplicate) {
            val cards = when (val others = repository.getCards(gameId)) {
                is AppResult.Success -> others.value
                is AppResult.Failure -> return SaveCardResult.Failed(others.error)
            }
            if (cards.any { it.id != existing && it.layout == layout }) return SaveCardResult.DuplicateCard
        }

        val previous = existing?.let {
            when (val loaded = repository.getCard(it)) {
                is AppResult.Success -> loaded.value
                is AppResult.Failure -> return SaveCardResult.Failed(loaded.error)
            }
        }
        // The edited Card was deleted meanwhile, or belongs to another Game: never resurrect or move it.
        if (existing != null && previous?.gameId != gameId) return SaveCardResult.CardNotFound
        val card = BingoCard(
            id = existing ?: CardId(idGenerator.newId()),
            gameId = gameId,
            label = label,
            layout = layout,
            createdAt = previous?.createdAt ?: clock.now(),
        )
        return when (val saved = repository.save(card)) {
            is AppResult.Success -> SaveCardResult.Saved(card.id)
            is AppResult.Failure -> SaveCardResult.Failed(saved.error)
        }
    }
}
