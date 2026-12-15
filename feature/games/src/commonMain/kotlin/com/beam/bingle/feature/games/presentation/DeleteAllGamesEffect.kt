package com.beam.bingle.feature.games.presentation

sealed interface DeleteAllGamesEffect {
    /** Every Game is gone: show a short confirmation, and stay in Settings (spec 009 AC-15). */
    data object AllDeleted : DeleteAllGamesEffect
}
