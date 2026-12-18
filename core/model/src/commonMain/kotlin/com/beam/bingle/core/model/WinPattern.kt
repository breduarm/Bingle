package com.beam.bingle.core.model

/**
 * A Pattern is data: a name plus one or more shapes (bingo rules: custom patterns). A Card wins it when
 * every Cell of any one shape counts as marked ([WinRules]).
 *
 * @property shapes each a set of cell indices, row-major as in [CardLayout].
 * @property kind which Cards can win it (spec 014): regular Cards regular Patterns, lucky Cards lucky ones.
 */
public data class WinPattern(
    val id: PatternId,
    val name: PatternName,
    val shapes: List<Set<Int>>,
    val kind: PatternKind = PatternKind.REGULAR,
) {
    init {
        require(shapes.isNotEmpty()) { "a pattern has at least one shape" }
        require(shapes.all { shape -> shape.isNotEmpty() && shape.all { it in 0 until CardLayout.CELL_COUNT } }) {
            "a shape is a non-empty set of cells on a 5×5 card"
        }
    }

    /** What the Pattern picker draws (spec 003 AC-5): the first shape. */
    val preview: Set<Int> get() = shapes.first()

    /** A built-in, regular or lucky (spec 014 AC-29a): it can't be renamed, edited or deleted. */
    val isBuiltIn: Boolean get() = BuiltInPattern.of(id) != null || LuckyBuiltInPattern.of(id) != null
}
