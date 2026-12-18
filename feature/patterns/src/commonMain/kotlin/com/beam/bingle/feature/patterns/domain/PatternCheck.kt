package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.common.PatternNameRules
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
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
         * @param custom the live custom Patterns, both kinds.
         * @param kind a lucky Pattern's name is checked among lucky Patterns only, and its shape needs one Cell, which may
         *   be the center (spec 014 AC-30a).
         */
        fun of(
            existing: PatternId?,
            rawName: String,
            shape: Set<Int>,
            builtInNames: List<String>,
            custom: List<WinPattern>,
            kind: PatternKind = PatternKind.REGULAR,
        ): PatternCheck {
            val others = custom.filter { it.id != existing && it.kind == kind }.map { it.customName }
            return when (kind) {
                PatternKind.REGULAR -> PatternCheck(
                    nameProblem = PatternNameRules.problem(rawName, builtIns(existing, builtInNames, custom) + others),
                    needsCell = !PatternRules.hasCellBesidesCenter(shape),
                )
                PatternKind.LUCKY -> PatternCheck(
                    nameProblem = PatternNameRules.problem(rawName, LuckyBuiltInPattern.entries.map { it.symbol } + others),
                    needsCell = shape.isEmpty(),
                )
            }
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
