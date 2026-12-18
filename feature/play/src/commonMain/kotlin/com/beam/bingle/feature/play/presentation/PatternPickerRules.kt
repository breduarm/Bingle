package com.beam.bingle.feature.play.presentation

import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern

/**
 * The Pattern picker's selection rules (spec 003 AC-5 to AC-9, spec 005 AC-27, AC-28), shared by Play's picker and
 * spec 012's step 3 and Game detail picker. Pure: each screen keeps its own selection state around it.
 *
 * [known] is what the Game can use (`PlayData.patterns`): the regular built-ins and custom Patterns, then the Game's lucky
 * Patterns. An id it lacks (e.g. a deleted custom Pattern) is never selectable.
 */
internal object PatternPickerRules {
    /**
     * The selection a picker opens with: the active Patterns the catalog knows. With [firstTime] (setup's Patterns step,
     * before any selection is saved), the Game's lucky Patterns (spec 014 AC-16); otherwise none is preselected when none
     * is active (spec 003 Q2).
     */
    fun open(active: Set<PatternId>, known: List<WinPattern>, firstTime: Boolean = false): Set<PatternId> =
        if (firstTime && active.isEmpty()) known.filter { it.kind == PatternKind.LUCKY }.ids() else active intersect known.ids()

    /** What a tap on a Pattern does to the selection. */
    sealed interface Toggle {
        data class Changed(val selection: Set<PatternId>) : Toggle

        /** [id] is not in the catalog. */
        data object Unchanged : Toggle

        /** Spec 013 AC-3: unticking the only selected Pattern of a picker that saves on each tap. */
        data object NeedsOne : Toggle
    }

    /**
     * [selection] with [id] flipped. With [keepOne] (the picker from Play and Game detail, spec 013 AC-3), the only
     * selected Pattern can't be unticked; setup step 3 may go empty, as "Done" is then disabled (spec 012 AC-11).
     */
    fun toggle(selection: Set<PatternId>, id: PatternId, known: List<WinPattern>, keepOne: Boolean = false): Toggle = when {
        id !in known.ids() -> Toggle.Unchanged
        id in selection && keepOne && selection.size == 1 -> Toggle.NeedsOne
        id in selection -> Toggle.Changed(selection - id)
        else -> Toggle.Changed(selection + id)
    }

    /** [selection] plus a Pattern just made with "New pattern"; null until the catalog has it (spec 005 AC-28). */
    fun withCreated(selection: Set<PatternId>, id: PatternId, known: List<WinPattern>): Set<PatternId>? =
        if (id in known.ids()) selection + id else null

    /**
     * A Pattern is "Won" once any Card has won it (spec 003 AC-6, AC-24). Regular Patterns are [PatternPickerUi.options];
     * the Game's lucky Patterns are [PatternPickerUi.luckyOptions] (spec 014 AC-15).
     */
    fun toUi(
        selection: Set<PatternId>,
        known: List<WinPattern>,
        wins: List<Win>,
        isSaving: Boolean,
        savesOnTap: Boolean = false,
        needsOneHint: Boolean = false,
    ): PatternPickerUi {
        val won = wins.map { it.patternId }.toSet()
        val (lucky, regular) = known
            .map { PatternOptionUi(it.id.value, it.name, it.preview.sorted(), it.id in selection, it.id in won, it.kind == PatternKind.LUCKY) }
            .partition { it.isLucky }
        return PatternPickerUi(
            options = regular,
            luckyOptions = lucky,
            canConfirm = selection.isNotEmpty() && !isSaving,
            canCreate = !isSaving,
            savesOnTap = savesOnTap,
            needsOneHint = needsOneHint,
        )
    }

    private fun List<WinPattern>.ids(): Set<PatternId> = mapTo(mutableSetOf()) { it.id }
}
