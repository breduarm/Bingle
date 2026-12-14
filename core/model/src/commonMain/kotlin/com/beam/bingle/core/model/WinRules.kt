package com.beam.bingle.core.model

/**
 * Marks and pattern completion per card kind (bingo rules: win patterns). Pure. Marks are derived from
 * the Calls and never stored, so a Card always agrees with its current Cells.
 *
 * A Cell counts when it holds a called number, or when it is FREE on a standard Card (only the center
 * can be). FREE on a lucky-numbers Card never counts. A Draft is never played, so nothing on it counts.
 */
public object WinRules {
    public fun isMarked(card: BingoCard, index: Int, called: Set<Int>): Boolean {
        val kind = card.validation.kind ?: return false
        return when (val cell = card.layout.cells[index]) {
            is Cell.Number -> cell.value in called
            Cell.Free -> kind == CardKind.STANDARD
            Cell.Empty -> false
        }
    }

    /** The first shape of [pattern] whose every Cell counts as marked, or null (spec 003 AC-25). */
    public fun completedShape(card: BingoCard, pattern: WinPattern, called: Set<Int>): Set<Int>? {
        if (card.isDraft) return null
        return pattern.shapes.firstOrNull { shape -> shape.all { isMarked(card, it, called) } }
    }
}
