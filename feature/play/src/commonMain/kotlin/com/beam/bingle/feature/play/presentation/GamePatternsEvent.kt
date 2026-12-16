package com.beam.bingle.feature.play.presentation

/** Spec 012: the Pattern picker outside Play. Ids are [PatternOptionUi.id]s. */
sealed interface GamePatternsEvent {
    /** "Change" on Game detail (AC-20). Ignored while the Bingo! dialog is up, or for a finished Game (spec 004 AC-6). */
    data object OpenPicker : GamePatternsEvent

    /** On Game detail's sheet, saved at once, and the only selected Pattern stays (spec 013 AC-2, AC-3). */
    data class TogglePattern(val patternId: String) : GamePatternsEvent

    /**
     * A Pattern was just made with the picker's "New pattern" (spec 005 AC-28): it is selected, with the other
     * selections kept, as soon as the catalog has it. Ignored when the picker is closed or while saving.
     */
    data class PatternCreated(val patternId: String) : GamePatternsEvent

    /** "Done" on step 3 (AC-11). Needs one Pattern selected. Ignored on Game detail's sheet, which saves each tap (spec 013). */
    data object ConfirmPicker : GamePatternsEvent

    /** Closes the picker. Step 3 saves nothing (AC-12); Game detail's taps are already saved (spec 013 AC-2). Ignored while "Done" saves. */
    data object DismissPicker : GamePatternsEvent

    /** "Keep playing" on the Bingo! dialog. */
    data object DismissBingo : GamePatternsEvent

    data object SaveErrorShown : GamePatternsEvent
}
