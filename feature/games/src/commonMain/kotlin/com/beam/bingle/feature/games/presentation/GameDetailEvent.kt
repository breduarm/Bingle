package com.beam.bingle.feature.games.presentation

/** Spec 009: "Delete game" from Game detail. */
sealed interface GameDetailEvent {
    /** "Delete game" in the menu: asks first, or deletes an empty Game at once (AC-5, AC-5a). */
    data object DeleteTapped : GameDetailEvent

    /** "Delete" in the prompt (AC-7). */
    data object DeleteConfirmed : GameDetailEvent

    /** Cancel, back, or a tap outside the prompt (AC-6). */
    data object DeleteDismissed : GameDetailEvent

    /** The delete error has been shown (AC-17). */
    data object DeleteErrorShown : GameDetailEvent
}
