package com.beam.bingle.feature.history.presentation

sealed interface HistoryEffect {
    /** A swipe delete failed and nothing was deleted (spec 009 AC-17): say so; the row stays. */
    data object DeleteFailed : HistoryEffect
}
