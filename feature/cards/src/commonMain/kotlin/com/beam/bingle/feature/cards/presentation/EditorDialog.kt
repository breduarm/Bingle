package com.beam.bingle.feature.cards.presentation

sealed interface EditorDialog {
    /** Unsaved changes to a Card that is not valid: "Save as draft", "Discard", "Keep editing" (AC-32). */
    data object LeaveInvalid : EditorDialog

    /** Unsaved changes to a valid Card: "Save", "Discard", "Keep editing" (AC-34). */
    data object LeaveValid : EditorDialog

    /** The Game already has this Card: "Save anyway", "Keep editing" (AC-29). */
    data object DuplicateCard : EditorDialog

    /** "Delete" or "Cancel"; there is no undo (AC-42). */
    data object ConfirmDelete : EditorDialog
}
