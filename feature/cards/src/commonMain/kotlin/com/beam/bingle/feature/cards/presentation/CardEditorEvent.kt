package com.beam.bingle.feature.cards.presentation

sealed interface CardEditorEvent {
    data class CellTapped(val index: Int) : CardEditorEvent

    /** A keypad digit, 0 to 9. */
    data class Digit(val value: Int) : CardEditorEvent
    data object Backspace : CardEditorEvent
    data object Next : CardEditorEvent

    /** From the keypad (the focused Cell) or a Cell's accessibility action (AC-10). */
    data class MakeFree(val index: Int) : CardEditorEvent

    /** From the keypad (the focused Cell) or a Cell's accessibility action (AC-11). */
    data class MakeNumber(val index: Int) : CardEditorEvent
    data class LabelChanged(val label: String) : CardEditorEvent

    /** The Save button, and "Save" in the leave prompt (AC-34). */
    data object Save : CardEditorEvent

    /** Back button, back gesture, close or Cancel (AC-32, AC-34, AC-36). */
    data object Leave : CardEditorEvent
    data object SaveAsDraft : CardEditorEvent
    data object SaveAnyway : CardEditorEvent
    data object Discard : CardEditorEvent

    /** Closes any dialog and changes nothing: "Keep editing", and "Cancel" in the delete confirmation. */
    data object KeepEditing : CardEditorEvent
    data object Delete : CardEditorEvent
    data object ConfirmDelete : CardEditorEvent

    /** A lucky Pattern from the choice, by id, or null for none (spec 014 AC-7a to AC-7c). */
    data class ChoosePattern(val id: String?) : CardEditorEvent

    /** Typing in the name prompt for a new lucky Pattern (spec 014 AC-12). */
    data class PatternNameChanged(val name: String) : CardEditorEvent

    /** "Save" in the name prompt: saves the Card with its new lucky Pattern under that name. */
    data object ConfirmPatternName : CardEditorEvent
}
