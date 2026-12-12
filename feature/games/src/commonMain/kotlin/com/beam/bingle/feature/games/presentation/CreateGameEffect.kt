package com.beam.bingle.feature.games.presentation

sealed interface CreateGameEffect {
    /** The Game was saved: replace Create game with its Game detail (AC-10). A plain String so Swift can read it. */
    data class NavigateToDetail(val gameId: String) : CreateGameEffect

    /** Cancelled: return to Home with nothing saved (AC-14). */
    data object Close : CreateGameEffect
}
