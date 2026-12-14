package com.beam.bingle.core.model

/**
 * Pure rules for custom Patterns (spec 005; bingo rules: custom patterns). The name's length is checked
 * where user-visible characters can be counted (`feature/patterns`), since this module depends on nothing.
 */
public object PatternRules {
    /** A custom Pattern's name, at most this many user-visible characters after trimming (AC-13). */
    public const val NAME_MAX_LENGTH: Int = 30

    /** Identity of a name for uniqueness (AC-14): trimmed, case ignored. */
    public fun nameKey(name: String): String = name.trim().lowercase()

    /** A shape needs a Cell besides the center, which is FREE on a standard Card (AC-11). */
    public fun hasCellBesidesCenter(shape: Set<Int>): Boolean = shape.any { it != CardLayout.CENTER }

    /** The first of [patterns], other than [except], with a shape of exactly these Cells (AC-15). */
    public fun sameShapeAs(shape: Set<Int>, patterns: List<WinPattern>, except: PatternId? = null): WinPattern? =
        patterns.firstOrNull { pattern -> pattern.id != except && pattern.shapes.any { it == shape } }
}
