package com.beam.bingle.core.common

import com.beam.bingle.core.model.PatternRules

/** Why a Pattern's name can't be saved (spec 005 AC-12 to AC-14; spec 014 AC-12, AC-30a). */
public enum class PatternNameProblem { EMPTY, TOO_LONG, TAKEN }

/**
 * A custom Pattern's name: trimmed, 1 to 30 user-visible characters, unique ignoring case (spec 005 AC-12 to AC-14).
 * In `core` because both the Pattern editor and the lucky Card editor (spec 014 AC-12) name Patterns.
 */
public object PatternNameRules {
    /** User-visible characters after trimming, counted the same way on both platforms. */
    public fun length(raw: String): Int = raw.trim().graphemeLength()

    /** @param takenNames every other Pattern's name that this one may not match. */
    public fun problem(raw: String, takenNames: Collection<String>): PatternNameProblem? {
        val trimmed = raw.trim()
        val key = PatternRules.nameKey(trimmed)
        return when {
            trimmed.isEmpty() -> PatternNameProblem.EMPTY
            trimmed.graphemeLength() > PatternRules.NAME_MAX_LENGTH -> PatternNameProblem.TOO_LONG
            takenNames.any { PatternRules.nameKey(it) == key } -> PatternNameProblem.TAKEN
            else -> null
        }
    }
}
