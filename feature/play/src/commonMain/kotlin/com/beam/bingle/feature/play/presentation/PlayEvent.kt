package com.beam.bingle.feature.play.presentation

/** Leaving Play needs no event: nothing is ever unsaved (spec 003 AC-33). */
sealed interface PlayEvent {
    /** A board number (spec 010): calls it, or removes its Call if it is called. No confirmation. */
    data class TapNumber(val number: Int) : PlayEvent

    data object OpenPicker : PlayEvent

    /** Ticks or unticks a Pattern and saves it at once (spec 013 AC-2); the only selected one stays (AC-3). */
    data class TogglePattern(val patternId: String) : PlayEvent

    /** Closes the picker. Every tap is already saved, so nothing is lost (spec 013 AC-2). */
    data object DismissPicker : PlayEvent

    /**
     * A Pattern was just made from the picker's "New pattern" (spec 005 AC-28): it is selected in the picker, with
     * the other selections kept, and saved, as soon as the catalog has it (spec 013 AC-6).
     * The screen must not send [DismissPicker] while the Pattern editor is shown over the picker, or the
     * selection is lost. If the picker is closed anyway (e.g. Play was recreated), it opens with the active Patterns.
     */
    data class PatternCreated(val patternId: String) : PlayEvent

    data object ShowAllCalls : PlayEvent

    data object HideAllCalls : PlayEvent

    /** "Keep playing" in the Bingo! dialog (AC-27). */
    data object DismissBingo : PlayEvent

    /** "Finish game" (spec 004 AC-1): asks to confirm, with the counts (AC-3). */
    data object OpenFinish : PlayEvent

    data object ConfirmFinish : PlayEvent

    data object CancelFinish : PlayEvent

    /** A Card of the Cards row was tapped: opens Card detail (spec 013 AC-9). Ignored for a Draft or under a dialog. */
    data class OpenCard(val cardId: String) : PlayEvent

    /** Back from Card detail (spec 013 AC-11). */
    data object CloseCard : PlayEvent

    /** "Delete" in Card detail: asks to confirm (spec 013 AC-14). */
    data object OpenDeleteCard : PlayEvent

    data object CancelDeleteCard : PlayEvent

    /** Deletes the Card, with no undo, and closes Card detail (spec 013 AC-14). Ignored while it deletes. */
    data object ConfirmDeleteCard : PlayEvent

    /** Clears [PlayUiState.message] and [PlayUiState.saveFailed]. */
    data object DismissMessage : PlayEvent
}
