package com.beam.bingle.feature.games.presentation

import com.beam.bingle.core.model.GameId

sealed interface CreateGameEffect {
    /** The Game was saved: replace Create game with its Game detail (AC-10). */
    data class NavigateToDetail(val id: GameId) : CreateGameEffect

    /** Cancelled: return to Home with nothing saved (AC-14). */
    data object Close : CreateGameEffect
}
