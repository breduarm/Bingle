package com.beam.bingle.core.model

/**
 * Stored on each Card, and chosen by where it was added, never by its layout (spec 014 AC-8). Each kind plays only the
 * Patterns of its own kind ([PatternKind], [WinRules]).
 */
public enum class CardKind {
    /** Added in the Cards step or section. Plays regular Patterns; only its FREE center counts as marked. */
    REGULAR,

    /** Added in the Lucky numbers step or section. Plays only the lucky Pattern of its shape; FREE never counts. */
    LUCKY_NUMBERS,
}
