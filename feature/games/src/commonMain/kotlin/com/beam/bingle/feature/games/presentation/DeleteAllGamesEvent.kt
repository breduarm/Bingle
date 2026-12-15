package com.beam.bingle.feature.games.presentation

/** Spec 009: "Delete all games" in Settings. */
sealed interface DeleteAllGamesEvent {
    /** "Delete all games": opens the warning (AC-13). */
    data object DeleteAllTapped : DeleteAllGamesEvent

    /** "Delete all" in the warning (AC-15). */
    data object DeleteAllConfirmed : DeleteAllGamesEvent

    /** Cancel, back, a tap outside or a swipe down (AC-14). */
    data object DeleteAllDismissed : DeleteAllGamesEvent

    /** The delete error has been shown (AC-17). */
    data object DeleteErrorShown : DeleteAllGamesEvent
}
