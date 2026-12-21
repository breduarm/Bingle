package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.LuckyPatterns
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.cards.domain.CardLabel
import com.beam.bingle.feature.cards.domain.CardLabelValidation

/**
 * An imported Card's kind (spec 006 AC-20 to AC-23), the one exception to "kind comes from where it was added" (spec 014
 * AC-8). Pure.
 *
 * A Card is lucky only when the Cells with a number are exactly the shape of a lucky Pattern in [luckyLibrary] and no Cell
 * was unreadable, so a lucky Card is never inferred from a guess. A full Card is always regular. On a lucky Card every
 * other Cell is FREE; on a regular Card every blank or unreadable Cell is [Cell.Missing], flagged.
 */
internal object ImportKind {
    private const val FULL_CARD_NUMBERS = CardLayout.CELL_COUNT - 1

    fun classify(parsed: ParsedCard, key: Int, luckyLibrary: List<WinPattern>): ImportedCard {
        val numbered = parsed.cells.indices.filter { parsed.cells[it].cell is Cell.Number }.toSet()
        val unreadable = parsed.cells.any { it.flag == ReadFlag.UNREADABLE }
        val lucky = if (unreadable || numbered.size >= FULL_CARD_NUMBERS) null else LuckyPatterns.findByShape(numbered, luckyLibrary)
        val checks = parsed.cells.indices.filter { parsed.cells[it].flag == ReadFlag.CHECK }.associateWith { ReadFlag.CHECK }
        val label = parsed.serial?.let { (CardLabel.validate(it) as? CardLabelValidation.Valid)?.label }
        return if (lucky != null) {
            ImportedCard(
                key = key,
                layout = CardLayout(parsed.cells.map { if (it.cell is Cell.Number) it.cell else Cell.Free }),
                flags = checks,
                kind = CardKind.LUCKY_NUMBERS,
                luckyPattern = lucky,
                label = label,
                page = parsed.page,
                bounds = parsed.bounds,
            )
        } else {
            val missing = parsed.cells.indices.filter { parsed.cells[it].cell == Cell.Empty }
            ImportedCard(
                key = key,
                layout = CardLayout(parsed.cells.map { if (it.cell == Cell.Empty) Cell.Missing else it.cell }),
                flags = checks + missing.associateWith { parsed.cells[it].flag ?: ReadFlag.MISSING },
                kind = CardKind.REGULAR,
                luckyPattern = null,
                label = label,
                page = parsed.page,
                bounds = parsed.bounds,
            )
        }
    }
}
