package com.beam.bingle.feature.play.presentation

/** Leaving Play needs no event: nothing is ever unsaved (spec 003 AC-33). */
sealed interface PlayEvent {
    /** A keypad digit, 0–9. */
    data class Digit(val value: Int) : PlayEvent

    data object Backspace : PlayEvent

    /** Records the number typed (AC-12). */
    data object ConfirmCall : PlayEvent

    data object Undo : PlayEvent

    data object OpenPicker : PlayEvent

    data class TogglePattern(val patternId: String) : PlayEvent

    data object ConfirmPicker : PlayEvent

    data object DismissPicker : PlayEvent

    data object ShowAllCalls : PlayEvent

    data object HideAllCalls : PlayEvent

    /** "Keep playing" in the Bingo! dialog (AC-27). */
    data object DismissBingo : PlayEvent

    /** "Finish game" (spec 004 AC-1): asks to confirm, with the counts (AC-3). */
    data object OpenFinish : PlayEvent

    data object ConfirmFinish : PlayEvent

    data object CancelFinish : PlayEvent

    /** Clears [PlayUiState.message] and [PlayUiState.saveFailed]. */
    data object DismissMessage : PlayEvent
}
