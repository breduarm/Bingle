package com.beam.bingle.feature.cards.presentation

/** What the keypad's FREE/Number key does for the focused Cell. */
enum class KeypadMode {
    /** A number Cell has focus: digits are accepted and the key offers "Make FREE" (AC-10). */
    NUMBER,

    /** A FREE Cell has focus: digits are ignored and the key offers "Make number" (AC-11). */
    FREE,
}
