package com.beam.bingle.feature.cards.presentation

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.LuckyPatterns

/**
 * One item in the card list. [id] is a plain String so Swift can read it.
 *
 * @property label the Card's label, or null: then the item shows "Card [number]" (AC-5).
 * @property number the item's position, from 1. It follows the list, so it can change after a delete.
 * @property isDraft show the "Incomplete" badge (AC-6).
 * @property isLuckyNumbers a lucky Card or Draft: show the "Lucky numbers" tag, and "Lucky card [number]" when unlabelled
 *   (spec 014 AC-9).
 * @property shape for a lucky Card or Draft, its numbered Cells, for the 5×5 preview (spec 014 AC-3); empty otherwise.
 */
data class CardRow(
    val id: String,
    val label: String?,
    val number: Int,
    val isDraft: Boolean,
    val isLuckyNumbers: Boolean,
    val shape: Set<Int> = emptySet(),
)

internal fun BingoCard.toRow(number: Int): CardRow = CardRow(
    id = id.value,
    label = label,
    number = number,
    isDraft = isDraft,
    isLuckyNumbers = kind == CardKind.LUCKY_NUMBERS,
    shape = if (kind == CardKind.LUCKY_NUMBERS) LuckyPatterns.shapeOf(this) else emptySet(),
)
