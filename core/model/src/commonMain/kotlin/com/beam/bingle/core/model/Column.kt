package com.beam.bingle.core.model

/** The five card columns and the numbers each allows (US 75-ball). */
public enum class Column(public val range: IntRange) {
    B(1..15),
    I(16..30),
    N(31..45),
    G(46..60),
    O(61..75),
    ;

    public companion object {
        /** The column of a cell index in a row-major [CardLayout]. */
        public fun of(index: Int): Column = entries[index % CardLayout.SIZE_PER_SIDE]
    }
}
