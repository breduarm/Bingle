package com.beam.bingle.core.model

/**
 * Marks and pattern completion (bingo rules: win patterns; spec 014 AC-20 to AC-23). Pure. Marks are derived from the
 * Calls and never stored, so a Card always agrees with its current Cells.
 *
 * A Cell counts when it holds a called number, or when it is the FREE center of a regular Card. Any other FREE Cell
 * never counts. A Draft is never played, so nothing on it counts.
 */
public object WinRules {
    public fun isMarked(card: BingoCard, index: Int, called: Set<Int>): Boolean {
        if (card.isDraft) return false
        return when (val cell = card.layout.cells[index]) {
            is Cell.Number -> cell.value in called
            Cell.Free -> card.kind == CardKind.REGULAR && index == CardLayout.CENTER
            Cell.Empty, Cell.Missing -> false
        }
    }

    /**
     * The first shape of [pattern] whose every Cell counts as marked, or null (spec 003 AC-25). A Card wins only Patterns
     * of its own kind (spec 014 AC-21, AC-22), and a lucky Card only the shape of exactly its numbered Cells.
     */
    public fun completedShape(card: BingoCard, pattern: WinPattern, called: Set<Int>): Set<Int>? {
        if (card.isDraft || !card.kind.plays(pattern.kind)) return null
        val candidates = when (card.kind) {
            CardKind.REGULAR -> pattern.shapes
            CardKind.LUCKY_NUMBERS -> LuckyPatterns.shapeOf(card).let { own -> pattern.shapes.filter { it == own } }
        }
        return candidates.firstOrNull { shape -> shape.all { isMarked(card, it, called) } }
    }

    private fun CardKind.plays(kind: PatternKind): Boolean = when (this) {
        CardKind.REGULAR -> kind == PatternKind.REGULAR
        CardKind.LUCKY_NUMBERS -> kind == PatternKind.LUCKY
    }
}
