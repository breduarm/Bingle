package com.beam.bingle.feature.play.presentation

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.core.model.WinRules
import com.beam.bingle.feature.play.domain.PlaySnapshot

/**
 * Cards and the Bingo! dialog as UI, for one [snapshot] and the Pattern catalog [patterns]. Shared by Play and Game
 * detail's Pattern change (spec 012 plan R1), so both show a win the same way.
 */
internal class PlayCardMapper(private val snapshot: PlaySnapshot, private val patterns: List<WinPattern>) {
    val called: Set<Int> = snapshot.calls.toSet()

    /** "Card N" is the position among the Game's Cards of the same kind, Drafts included, as in Game detail (spec 014 AC-9). */
    private val numbers = snapshot.cards.groupBy { it.kind }.values
        .flatMap { cards -> cards.withIndex().map { (i, card) -> card.id to i + 1 } }
        .toMap()

    fun cardUi(card: BingoCard): PlayCardUi {
        val won = wonCells(card)
        return PlayCardUi(
            card.id.value, card.label, numbers.getValue(card.id), cellsUi(card, won), won.sorted(),
            isLuckyNumbers = card.kind == CardKind.LUCKY_NUMBERS,
        )
    }

    /**
     * Spec 013 AC-17 to AC-19: the Cells of every stored win of [card], each with the shape it won with (the Calls up to
     * its winning Call), so a line completed later does not glow. A win kept after a Card edit may hold only with later
     * Calls (spec 003 AC-32 keeps it then): it glows with the shape it completes now. A win of a Pattern no longer in the
     * catalog is skipped.
     */
    private fun wonCells(card: BingoCard): Set<Int> = snapshot.wins.filter { it.cardId == card.id }.flatMapTo(mutableSetOf()) { win ->
        val pattern = patterns.firstOrNull { it.id == win.patternId } ?: return@flatMapTo emptySet()
        (WinRules.completedShape(card, pattern, callsUpTo(win.callNumber)) ?: WinRules.completedShape(card, pattern, called)).orEmpty()
    }

    /** Counts the win's own Call even if the snapshot doesn't show it yet, right after it was recorded. */
    private fun callsUpTo(call: Int): Set<Int> {
        val at = snapshot.calls.indexOf(call)
        return if (at < 0) called + call else snapshot.calls.take(at + 1).toSet()
    }

    /** Every win that still has its Card and Pattern, in one dialog (spec 003 AC-26); null when there is none. */
    fun bingoUi(wins: List<Win>): BingoUi? = wins.takeIf { it.isNotEmpty() }?.let {
        BingoUi(
            wins.mapNotNull { win ->
                val card = snapshot.cards.firstOrNull { it.id == win.cardId } ?: return@mapNotNull null
                val pattern = patterns.firstOrNull { it.id == win.patternId } ?: return@mapNotNull null
                // Count the win's own Call: the snapshot may not show it yet right after it was recorded.
                val shape = WinRules.completedShape(card, pattern, called + win.callNumber) ?: return@mapNotNull null
                WinUi(cardUi(card), pattern.name, shape.sorted(), isLuckyPattern = pattern.kind == PatternKind.LUCKY)
            },
        )
    }

    private fun cellsUi(card: BingoCard, won: Set<Int>): List<PlayCellUi> = card.layout.cells.mapIndexed { i, cell ->
        PlayCellUi(
            number = (cell as? Cell.Number)?.value,
            isFree = cell == Cell.Free,
            isMarked = WinRules.isMarked(card, i, called),
            column = Column.of(i).name,
            row = i / CardLayout.SIZE_PER_SIDE + 1,
            isWon = i in won,
        )
    }
}
