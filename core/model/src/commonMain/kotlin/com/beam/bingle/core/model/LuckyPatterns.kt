package com.beam.bingle.core.model

/** How lucky Cards and lucky Patterns go together (spec 014 AC-11, AC-13, AC-14). Pure. */
public object LuckyPatterns {
    /** The numbered Cells of a Card: on a lucky Card, the shape of its lucky Pattern (AC-11). */
    public fun shapeOf(card: BingoCard): Set<Int> = shapeOf(card.layout)

    public fun shapeOf(layout: CardLayout): Set<Int> = layout.cells.indices.filter { layout.cells[it] is Cell.Number }.toSet()

    /** The lucky Pattern of [library] with exactly [shape], or null. No two lucky Patterns share a shape (AC-11). */
    public fun findByShape(shape: Set<Int>, library: List<WinPattern>): WinPattern? =
        library.firstOrNull { it.kind == PatternKind.LUCKY && shape in it.shapes }

    /**
     * A Game's lucky Patterns, in [library] order: the Pattern of each valid lucky Card's shape (a Draft brings none, AC-14),
     * plus any lucky Pattern already won, which stays with its wins (AC-13). A shape the library lacks brings nothing.
     */
    public fun forGame(cards: List<BingoCard>, wins: List<Win>, library: List<WinPattern>): List<WinPattern> {
        val shapes = cards.filter { it.kind == CardKind.LUCKY_NUMBERS && !it.isDraft }.map { shapeOf(it) }.toSet()
        val won = wins.map { it.patternId }.toSet()
        return library.filter { pattern ->
            pattern.kind == PatternKind.LUCKY && (pattern.id in won || pattern.shapes.any { it in shapes })
        }
    }
}
