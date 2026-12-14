package com.beam.bingle.core.model

/** The MVP patterns (bingo rules: win patterns). They can't be edited or deleted. */
public enum class BuiltInPattern(public val id: PatternId) {
    /** Any full row, column, or one of the two diagonals: 12 shapes. */
    SINGLE_LINE(PatternId("single_line")),

    FOUR_CORNERS(PatternId("four_corners")),

    /** Both diagonals together, in one shape of 9 cells. */
    X(PatternId("x")),

    /** All 25 cells. Also called Coverall. */
    BLACKOUT(PatternId("blackout")),
    ;

    public val pattern: WinPattern by lazy { WinPattern(id, PatternName.BuiltIn(this), shapesOf(this)) }

    public companion object {
        public fun of(id: PatternId): BuiltInPattern? = entries.firstOrNull { it.id == id }
    }
}

private const val SIDE = CardLayout.SIZE_PER_SIDE

private fun cell(row: Int, column: Int): Int = row * SIDE + column

private val diagonal: Set<Int> = (0 until SIDE).map { cell(it, it) }.toSet()
private val antiDiagonal: Set<Int> = (0 until SIDE).map { cell(it, SIDE - 1 - it) }.toSet()

private fun shapesOf(pattern: BuiltInPattern): List<Set<Int>> = when (pattern) {
    BuiltInPattern.SINGLE_LINE ->
        (0 until SIDE).map { row -> (0 until SIDE).map { cell(row, it) }.toSet() } +
            (0 until SIDE).map { column -> (0 until SIDE).map { cell(it, column) }.toSet() } +
            listOf(diagonal, antiDiagonal)
    BuiltInPattern.FOUR_CORNERS -> listOf(setOf(cell(0, 0), cell(0, SIDE - 1), cell(SIDE - 1, 0), cell(SIDE - 1, SIDE - 1)))
    BuiltInPattern.X -> listOf(diagonal + antiDiagonal)
    BuiltInPattern.BLACKOUT -> listOf((0 until CardLayout.CELL_COUNT).toSet())
}
