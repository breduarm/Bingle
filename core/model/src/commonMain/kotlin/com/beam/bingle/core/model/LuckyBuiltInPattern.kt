package com.beam.bingle.core.model

/**
 * The built-in lucky Patterns (spec 014 AC-29a), the only ones. Named by a symbol, the same in every language, and never
 * edited or deleted. The center is FREE on their cards, so it is in none of their shapes.
 */
public enum class LuckyBuiltInPattern(public val id: PatternId, public val symbol: String) {
    ONE(PatternId("lucky_1"), "1"),
    FOUR(PatternId("lucky_4"), "4"),
    SEVEN(PatternId("lucky_7"), "7"),
    EQUALS(PatternId("lucky_equals"), "="),
    PLUS(PatternId("lucky_plus"), "+"),
    ;

    public val pattern: WinPattern by lazy { WinPattern(id, PatternName.Custom(symbol), listOf(shapeOf(this)), PatternKind.LUCKY) }

    public companion object {
        public fun of(id: PatternId): LuckyBuiltInPattern? = entries.firstOrNull { it.id == id }
    }
}

private const val SIDE = CardLayout.SIZE_PER_SIDE

/** [row] and [column] count from 1, as the spec names Cells ("B3" is column 1, row 3). */
private fun cell(column: Int, row: Int): Int = (row - 1) * SIDE + (column - 1)
private fun row(n: Int): Set<Int> = (1..SIDE).map { cell(it, n) }.toSet()
private fun column(n: Int): Set<Int> = (1..SIDE).map { cell(n, it) }.toSet()

private const val B = 1
private const val I = 2
private const val N = 3
private const val G = 4
private const val O = 5

private fun shapeOf(pattern: LuckyBuiltInPattern): Set<Int> = when (pattern) {
    LuckyBuiltInPattern.ONE -> setOf(cell(B, 3), cell(I, 2), cell(N, 1), cell(N, 2), cell(N, 4)) + row(5)
    LuckyBuiltInPattern.FOUR -> setOf(cell(B, 1), cell(B, 2)) + row(3) + column(O)
    LuckyBuiltInPattern.SEVEN -> setOf(cell(B, 1), cell(I, 1), cell(B, 3), cell(I, 3), cell(G, 3), cell(O, 3)) + column(N)
    LuckyBuiltInPattern.EQUALS -> row(2) + row(4)
    LuckyBuiltInPattern.PLUS -> column(N) + row(3)
} - CardLayout.CENTER
