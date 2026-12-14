package com.beam.bingle.feature.play.presentation

/** One-time events for the screen. */
sealed interface PlayEffect {
    /**
     * The Game is finished (spec 004 AC-4): by this screen's confirm, or elsewhere. The app shows
     * History, with Home under it. Sent once.
     */
    data object Finished : PlayEffect
}
