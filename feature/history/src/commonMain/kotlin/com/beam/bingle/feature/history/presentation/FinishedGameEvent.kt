package com.beam.bingle.feature.history.presentation

/** Spec 009: "Delete game" from the Finished game view. A finished Game always asks first (AC-5). */
sealed interface FinishedGameEvent {
    data object DeleteTapped : FinishedGameEvent
    data object DeleteConfirmed : FinishedGameEvent
    data object DeleteDismissed : FinishedGameEvent
    data object DeleteErrorShown : FinishedGameEvent
}
