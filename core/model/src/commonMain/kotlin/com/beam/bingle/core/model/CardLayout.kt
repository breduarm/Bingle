package com.beam.bingle.core.model

/**
 * The 25 Cells of a Card, row-major: index = row * 5 + column. Cells are kept exactly as typed and
 * never sorted (bingo rules, rule 4).
 */
public data class CardLayout(val cells: List<Cell>) {
    init {
        require(cells.size == CELL_COUNT) { "a card has $CELL_COUNT cells" }
    }

    public companion object {
        public const val SIZE_PER_SIDE: Int = 5
        public const val CELL_COUNT: Int = SIZE_PER_SIDE * SIZE_PER_SIDE

        /** N column, row 3. */
        public const val CENTER: Int = 12

        /** A new Card: the center FREE and every other Cell empty (spec 002 AC-9). */
        public fun blank(): CardLayout = CardLayout(List(CELL_COUNT) { if (it == CENTER) Cell.Free else Cell.Empty })
    }
}
