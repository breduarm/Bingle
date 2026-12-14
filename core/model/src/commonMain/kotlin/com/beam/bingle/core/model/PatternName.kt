package com.beam.bingle.core.model

/** A built-in Pattern is named by the UI in the user's language; a custom one (spec 005) by its text. */
public sealed interface PatternName {
    public data class BuiltIn(val pattern: BuiltInPattern) : PatternName

    public data class Custom(val text: String) : PatternName
}
