package com.beam.bingle.feature.play.presentation

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.core.model.WinRules
import com.beam.bingle.feature.play.domain.PlaySnapshot

/**
 * Cards and the Bingo! dialog as UI, for one [snapshot]. Shared by Play and Game detail's Pattern change (spec 012
 * plan R1), so both show a win the same way.
 */
internal class PlayCardMapper(private val snapshot: PlaySnapshot) {
    val called: Set<Int> = snapshot.calls.toSet()

    /** "Card N" is the position among all the Game's Cards, Drafts included, as in Game detail. */
    private val numbers = snapshot.cards.withIndex().associate { (i, card) -> card.id to i + 1 }

    fun cardUi(card: BingoCard): PlayCardUi = PlayCardUi(card.id.value, card.label, numbers.getValue(card.id), cellsUi(card))

    /** Every win that still has its Card and Pattern, in one dialog (spec 003 AC-26); null when there is none. */
    fun bingoUi(wins: List<Win>, patterns: List<WinPattern>): BingoUi? = wins.takeIf { it.isNotEmpty() }?.let {
        BingoUi(
            wins.mapNotNull { win ->
                val card = snapshot.cards.firstOrNull { it.id == win.cardId } ?: return@mapNotNull null
                val pattern = patterns.firstOrNull { it.id == win.patternId } ?: return@mapNotNull null
                // Count the win's own Call: the snapshot may not show it yet right after it was recorded.
                val shape = WinRules.completedShape(card, pattern, called + win.callNumber) ?: return@mapNotNull null
                WinUi(cardUi(card), pattern.name, shape.sorted())
            },
        )
    }

    private fun cellsUi(card: BingoCard): List<PlayCellUi> = card.layout.cells.mapIndexed { i, cell ->
        PlayCellUi(
            number = (cell as? Cell.Number)?.value,
            isFree = cell == Cell.Free,
            isMarked = WinRules.isMarked(card, i, called),
            column = Column.of(i).name,
            row = i / CardLayout.SIZE_PER_SIDE + 1,
        )
    }
}
