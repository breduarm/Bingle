package com.beam.bingle.feature.play.presentation

import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern

/**
 * The Pattern picker's selection rules (spec 003 AC-5 to AC-9, spec 005 AC-27, AC-28), shared by Play's picker and
 * spec 012's step 3 and Game detail picker. Pure: each screen keeps its own selection state around it.
 *
 * [known] is the catalog: the built-ins, then the custom Patterns. An id it lacks (e.g. a deleted custom Pattern) is
 * never selectable.
 */
internal object PatternPickerRules {
    /** The selection a picker opens with: the active Patterns the catalog knows; none the first time (spec 003 Q2). */
    fun open(active: Set<PatternId>, known: List<WinPattern>): Set<PatternId> = active intersect known.ids()

    /** [selection] with [id] flipped; null when [id] is not in the catalog, so nothing changes. */
    fun toggle(selection: Set<PatternId>, id: PatternId, known: List<WinPattern>): Set<PatternId>? = when {
        id !in known.ids() -> null
        id in selection -> selection - id
        else -> selection + id
    }

    /** [selection] plus a Pattern just made with "New pattern"; null until the catalog has it (spec 005 AC-28). */
    fun withCreated(selection: Set<PatternId>, id: PatternId, known: List<WinPattern>): Set<PatternId>? =
        if (id in known.ids()) selection + id else null

    /** A Pattern is "Won" once any Card has won it (spec 003 AC-6, AC-24). */
    fun toUi(selection: Set<PatternId>, known: List<WinPattern>, wins: List<Win>, isSaving: Boolean): PatternPickerUi {
        val won = wins.map { it.patternId }.toSet()
        return PatternPickerUi(
            options = known.map { PatternOptionUi(it.id.value, it.name, it.preview.sorted(), it.id in selection, it.id in won) },
            canConfirm = selection.isNotEmpty() && !isSaving,
            canCreate = !isSaving,
        )
    }

    private fun List<WinPattern>.ids(): Set<PatternId> = mapTo(mutableSetOf()) { it.id }
}
