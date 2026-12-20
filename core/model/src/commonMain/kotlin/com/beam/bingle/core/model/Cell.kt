package com.beam.bingle.core.model

/** One position on a Card: a number, FREE, empty, or missing (glossary). FREE is always set on purpose. */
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

    /**
     * A Cell an imported Card left blank or unread (spec 006 AC-22, AC-37). Unlike [Empty] it is never made FREE on its
     * own: it stays until the user types a number or makes it FREE, so the Card stays a Draft meanwhile.
     */
    public data object Missing : Cell
}
