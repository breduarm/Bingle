package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.common.PatternNameRules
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
        fun of(existing: PatternId?, rawName: String, shape: Set<Int>, builtInNames: List<String>, custom: List<WinPattern>): PatternCheck {
            val others = custom.filter { it.id != existing }.map { it.customName }
            return PatternCheck(
                nameProblem = PatternNameRules.problem(rawName, builtIns(existing, builtInNames, custom) + others),
                needsCell = !PatternRules.hasCellBesidesCenter(shape),
            )
        }

        /**
         * The built-ins' names as shown, plus in every other language the app ships (spec 011 Q8), except a name the
         * edited Pattern already has: a custom Pattern saved before that language existed keeps its name and stays editable.
         */
        private fun builtIns(existing: PatternId?, shown: List<String>, custom: List<WinPattern>): List<String> {
            val ownKey = custom.firstOrNull { it.id == existing }?.let { PatternRules.nameKey(it.customName) }
            return (shown + BuiltInPatternNameCatalog.all).filter { PatternRules.nameKey(it) != ownKey }
        }
    }
}
