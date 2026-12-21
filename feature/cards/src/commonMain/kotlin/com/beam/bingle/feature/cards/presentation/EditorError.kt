package com.beam.bingle.feature.cards.presentation

sealed interface EditorError {
    /** Every Cell is FREE: a Card needs at least one number (AC-27). */
    data object NeedsANumber : EditorError

    /** Save found flagged Cells; their flags point them out. Empty Cells never block Save (spec 008 AC-15). */
    data object FlaggedCells : EditorError

    /** Save found Missing Cells (spec 006 AC-29, AC-37): fill them or make them FREE, or save as a Draft. */
    data object MissingCells : EditorError

    /** The label is over the limit (AC-15). Normally unreachable: longer input is not accepted. */
    data object LabelTooLong : EditorError

    /** The Card or Draft could not be opened: it can't be read, or it no longer exists. Leaving closes at once. */
    data object LoadFailed : EditorError

    /** Nothing was saved, and the input is kept. */
    data object SaveFailed : EditorError

    /** Nothing was deleted. */
    data object DeleteFailed : EditorError
}
