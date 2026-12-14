package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.common.graphemeLength
import com.beam.bingle.core.model.PatternRules

/** Why a custom Pattern's name can't be saved (spec 005 AC-12 to AC-14). */
enum class PatternNameProblem { EMPTY, TOO_LONG, TAKEN }

/** A custom Pattern's name: trimmed, 1 to 30 user-visible characters, unique ignoring case (AC-12 to AC-14). */
internal object PatternNameRules {
    /** User-visible characters after trimming, counted the same way on both platforms. */
    fun length(raw: String): Int = raw.trim().graphemeLength()

    /** @param takenNames every other Pattern's name: the built-ins as shown, and the other live custom ones. */
    fun problem(raw: String, takenNames: Collection<String>): PatternNameProblem? {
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
