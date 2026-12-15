package com.beam.bingle.feature.play.presentation

/** Leaving Play needs no event: nothing is ever unsaved (spec 003 AC-33). */
sealed interface PlayEvent {
    /** A keypad digit, 0–9. */
    data class Digit(val value: Int) : PlayEvent

    data object Backspace : PlayEvent

    /** Records the number typed (AC-12). */
    data object ConfirmCall : PlayEvent

    data object Undo : PlayEvent

    /** A board number (spec 010): calls it, or removes its Call if it is called. No confirmation. */
    data class TapNumber(val number: Int) : PlayEvent

    data object OpenPicker : PlayEvent

    data class TogglePattern(val patternId: String) : PlayEvent

    data object ConfirmPicker : PlayEvent

    data object DismissPicker : PlayEvent

    /**
     * A Pattern was just made from the picker's "New pattern" (spec 005 AC-28): it is selected in the picker, with
     * the other selections kept, as soon as the catalog has it. Nothing is saved until the picker is confirmed.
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

    /** Clears [PlayUiState.message] and [PlayUiState.saveFailed]. */
    data object DismissMessage : PlayEvent
}
