package com.beam.bingle.feature.history.presentation

sealed interface FinishedGameEffect {
    /** The Game is deleted: go back to History (spec 009 AC-8). Sent once. */
    data object Deleted : FinishedGameEffect
}
