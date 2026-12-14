package com.beam.bingle.feature.play.presentation

/** The Play entry point in Game detail (spec 003 AC-1 to AC-3). The app layer shows it under the Game header. */
sealed interface PlayEntryUiState {
    data object Loading : PlayEntryUiState

    /** No complete Card yet (no Cards, or only Drafts): shown disabled with a reason (AC-2). */
    data object Disabled : PlayEntryUiState

    /** "Play" when [callCount] is 0; otherwise "Resume" with the number of Calls (AC-3). */
    data class Enabled(val callCount: Int) : PlayEntryUiState

    /** The play state could not be read: the entry point is hidden. */
    data object Error : PlayEntryUiState
}
