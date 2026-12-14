package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternRules
import com.beam.bingle.core.model.WinPattern

/** What keeps a Pattern from being saved (AC-11 to AC-14). */
internal data class PatternCheck(val nameProblem: PatternNameProblem?, val needsCell: Boolean) {
    val isValid: Boolean get() = nameProblem == null && !needsCell

    companion object {
        /**
         * Judges a name and shape, pure (AC-11 to AC-14).
         *
         * @param existing the Pattern being edited, whose own name is not taken; null for a new one.
         * @param builtInNames the built-ins' names as the app shows them, in its language.
         * @param custom the live custom Patterns.
         */
        fun of(existing: PatternId?, rawName: String, shape: Set<Int>, builtInNames: List<String>, custom: List<WinPattern>) = PatternCheck(
            nameProblem = PatternNameRules.problem(rawName, builtInNames + custom.filter { it.id != existing }.map { it.customName }),
            needsCell = !PatternRules.hasCellBesidesCenter(shape),
        )
    }
}
