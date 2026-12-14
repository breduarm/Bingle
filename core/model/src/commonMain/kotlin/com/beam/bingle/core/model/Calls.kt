package com.beam.bingle.core.model

/** The numbers a caller can announce in US 75-ball bingo (bingo rules: calls). */
public object Calls {
    public val RANGE: IntRange = 1..75
    public val COUNT: Int = RANGE.last - RANGE.first + 1

    public fun isValid(number: Int): Boolean = number in RANGE

    /** The letter is implied by the range: 7 → B, 52 → G (spec 003 AC-17). */
    public fun columnOf(number: Int): Column {
        require(isValid(number)) { "a call is from 1 to 75" }
        return Column.entries.first { number in it.range }
    }
}
