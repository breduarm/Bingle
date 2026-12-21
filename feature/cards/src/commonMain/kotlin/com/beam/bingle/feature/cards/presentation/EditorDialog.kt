package com.beam.bingle.feature.cards.presentation

import com.beam.bingle.core.common.PatternNameProblem

sealed interface EditorDialog {
    /** Unsaved changes to a Card that is not valid: "Save as draft", "Discard", "Keep editing" (AC-32). */
    data object LeaveInvalid : EditorDialog

    /** Unsaved changes to a valid Card: "Save", "Discard", "Keep editing" (AC-34). */
    data object LeaveValid : EditorDialog

    /** Unsaved changes to a Card of an import (spec 006 AC-28): "Keep changes" (Save) or "Discard changes". */
    data object LeaveImport : EditorDialog

    /** The Game already has this Card: "Save anyway", "Keep editing" (AC-29). */
    data object DuplicateCard : EditorDialog

    /** "Delete" or "Cancel"; there is no undo (AC-42). */
    data object ConfirmDelete : EditorDialog

    /**
     * Name the new lucky Pattern this Card makes (spec 014 AC-12): "Save" or "Keep editing". Nothing is saved until it
     * is named.
     *
     * @property problem why the last name given can't be used, or null.
     */
    data class NameLuckyPattern(val name: String, val problem: PatternNameProblem?) : EditorDialog
}
