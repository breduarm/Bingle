package com.beam.bingle.feature.play.domain

/** The number being typed on the call keypad: digits only, at most two (spec 003 AC-11). Pure. */
internal data class CallEntry(val digits: String) {
    /** Ignores anything that isn't a single digit, and any digit after the second. */
    fun typeDigit(digit: Int): CallEntry =
        if (digit !in 0..9 || digits.length >= MAX_DIGITS) this else CallEntry(digits + digit)

    fun backspace(): CallEntry = CallEntry(digits.dropLast(1))

    /** The number typed, with a leading zero dropped ("07" is 7, AC-12), or null when nothing is typed. */
    fun parse(): Int? = digits.toIntOrNull()

    companion object {
        const val MAX_DIGITS: Int = 2
        val EMPTY: CallEntry = CallEntry("")
    }
}
