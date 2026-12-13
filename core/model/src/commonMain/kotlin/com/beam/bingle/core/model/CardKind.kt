package com.beam.bingle.core.model

/** Derived from a valid layout, never chosen ([bingo rules: card kinds]). */
public enum class CardKind {
    /** 24 numbers with the center FREE, or all 25 Cells numbered. The FREE center counts as marked. */
    STANDARD,

    /** Any other valid layout. FREE Cells never count as marked. */
    LUCKY_NUMBERS,
}
