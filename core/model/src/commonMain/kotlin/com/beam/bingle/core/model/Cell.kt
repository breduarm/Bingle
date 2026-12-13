package com.beam.bingle.core.model

/** One position on a Card: a number, FREE, or empty (glossary). FREE is always set on purpose. */
public sealed interface Cell {
    /**
     * A typed number. Any value 0–99 can be held, so an out-of-range value can be shown and flagged
     * instead of silently fixed (bingo rules, rule 5).
     */
    public data class Number(val value: Int) : Cell {
        init {
            require(value in 0..99) { "a cell holds at most two digits" }
        }
    }

    public data object Free : Cell

    public data object Empty : Cell
}
