package com.beam.bingle.feature.patterns.presentation

sealed interface PatternEditorEvent {
    /** Toggles a Cell in or out of the shape (AC-9). An index outside the grid is ignored. */
    data class ToggleCell(val index: Int) : PatternEditorEvent

    /** Empties the grid (AC-10). */
    data object Clear : PatternEditorEvent

    data class NameChanged(val name: String) : PatternEditorEvent

    /** Save, or "Save" in the leave prompt (AC-16, AC-18). */
    data object Save : PatternEditorEvent

    /** "Save anyway" after the same-shape notice (AC-15). */
    data object SaveAnyway : PatternEditorEvent

    /** Back button, back gesture, close or Cancel (AC-18 to AC-21). */
    data object Leave : PatternEditorEvent

    /** "Discard" in a leave prompt (AC-20). */
    data object Discard : PatternEditorEvent

    /** "Keep editing", or dismissing any dialog. */
    data object KeepEditing : PatternEditorEvent

    data object Delete : PatternEditorEvent

    data object ConfirmDelete : PatternEditorEvent
}
