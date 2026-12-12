package com.beam.bingle.feature.games.presentation

import com.beam.bingle.core.model.Game

sealed interface HomeUiState {
    data object Loading : HomeUiState

    /** No Games yet: show the empty state with "Create game" (spec 001 AC-1). */
    data object Empty : HomeUiState

    /** The Games could not be read from the device. */
    data object Error : HomeUiState

    /** Active Games in display order (AC-2, AC-3). */
    data class Content(val games: List<Game>) : HomeUiState
}
