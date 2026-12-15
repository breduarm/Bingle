package com.beam.bingle.feature.games.presentation

sealed interface CreateGameEffect {
    /** The Game was saved: replace Create game with its Game detail (AC-10). A plain String so Swift can read it. */
    data class NavigateToDetail(val gameId: String) : CreateGameEffect

    /**
     * Edit game only: the form was confirmed, and the Game now holds its values, saved or unchanged (spec 008 AC-4).
     * Game detail and Finished game close the form; setup step 1 goes on to step 2 (spec 012 AC-9).
     */
    data object Confirmed : CreateGameEffect

    /** Cancelled, or Edit game's Game could not be opened: leave with nothing saved (AC-14). */
    data object Close : CreateGameEffect
}
