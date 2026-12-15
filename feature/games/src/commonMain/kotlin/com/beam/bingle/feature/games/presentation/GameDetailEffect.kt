package com.beam.bingle.feature.games.presentation

sealed interface GameDetailEffect {
    /** The Game is deleted: go back to Home (spec 009 AC-7). Sent once. */
    data object Deleted : GameDetailEffect
}
