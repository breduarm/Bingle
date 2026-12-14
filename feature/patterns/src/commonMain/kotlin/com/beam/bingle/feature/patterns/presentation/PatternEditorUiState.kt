package com.beam.bingle.feature.patterns.presentation

import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.PatternRules
import com.beam.bingle.feature.patterns.domain.PatternNameProblem

/**
 * The Pattern editor (spec 005 AC-8 to AC-24).
 *
 * @property isNew title "New pattern"; Delete is hidden (AC-24).
 * @property cells the 25 Cells, row-major; empty while loading or when the Pattern can't be opened.
 * @property nameProblem shown after a save attempt, until the name changes (AC-12 to AC-14).
 * @property needsCell shown after a save attempt with no Cell besides the center, until a Cell changes (AC-11).
 * @property isSaving a save or delete is running, or has succeeded and the editor is closing: input is ignored (AC-17).
 */
data class PatternEditorUiState(
    val isNew: Boolean,
    val isLoading: Boolean = false,
    val cells: List<PatternCellUi> = emptyList(),
    val cellCount: Int = 0,
    val name: String = "",
    val nameLength: Int = 0,
    val maxNameLength: Int = PatternRules.NAME_MAX_LENGTH,
    val nameProblem: PatternNameProblem? = null,
    val needsCell: Boolean = false,
    val dialog: PatternEditorDialog? = null,
    val error: PatternEditorError? = null,
    val isSaving: Boolean = false,
) {
    val canEdit: Boolean get() = cells.isNotEmpty() && !isSaving
    val canDelete: Boolean get() = !isNew && cells.isNotEmpty() && !isSaving
}

/**
 * One editor Cell (AC-9). [column] and [row] (1–5) are for accessibility: "B, row 1, in pattern".
 *
 * @property isCenter drawn as FREE; it can be in the shape too (AC-9, Q3).
 */
data class PatternCellUi(val index: Int, val column: Column, val row: Int, val isCenter: Boolean, val isSelected: Boolean)

sealed interface PatternEditorDialog {
    /** Another Pattern has exactly this shape (AC-15): "Save anyway" or "Keep editing". */
    data class SameShape(val name: PatternName) : PatternEditorDialog

    /** Unsaved changes that can be saved: "Save", "Discard" or "Keep editing" (AC-18). */
    data object LeaveSavable : PatternEditorDialog

    /** Unsaved changes that can't be saved: "Discard" or "Keep editing" (AC-19). */
    data object LeaveUnsavable : PatternEditorDialog

    /** @property activeGameCount unfinished Games where it is active, or null until read, or when that read failed (AC-24). */
    data class ConfirmDelete(val activeGameCount: Int?) : PatternEditorDialog
}

enum class PatternEditorError {
    LOAD_FAILED,

    /** The Pattern to open doesn't exist (deleted, or a built-in): nothing to edit. */
    NOT_FOUND,

    /** Nothing was saved: storage failed, or the Pattern was deleted meanwhile. The input is kept. */
    SAVE_FAILED,
    DELETE_FAILED,
}
