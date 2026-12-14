package com.beam.bingle.core.model

/**
 * A Pattern is data: a name plus one or more shapes (bingo rules: custom patterns). A Card wins it when
 * every Cell of any one shape counts as marked ([WinRules]).
 *
 * @property shapes each a set of cell indices, row-major as in [CardLayout].
 */
public data class WinPattern(val id: PatternId, val name: PatternName, val shapes: List<Set<Int>>) {
    init {
        require(shapes.isNotEmpty()) { "a pattern has at least one shape" }
        require(shapes.all { shape -> shape.isNotEmpty() && shape.all { it in 0 until CardLayout.CELL_COUNT } }) {
            "a shape is a non-empty set of cells on a 5×5 card"
        }
    }

    /** What the Pattern picker draws (spec 003 AC-5): the first shape. */
    val preview: Set<Int> get() = shapes.first()
}
