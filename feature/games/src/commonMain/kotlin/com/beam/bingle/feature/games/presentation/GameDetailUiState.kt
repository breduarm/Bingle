package com.beam.bingle.feature.games.presentation

import kotlinx.datetime.LocalDate

sealed interface GameDetailUiState {
    data object Loading : GameDetailUiState

    /** Header only in spec 001; the Cards list arrives with spec 002 (AC-16, AC-18). */
    data class Content(val nickname: String, val date: LocalDate) : GameDetailUiState

    data object NotFound : GameDetailUiState

    /** The Game is finished (spec 004 AC-7): Game detail never shows it, so the screen leaves at once. */
    data object Finished : GameDetailUiState

    /** The Game could not be read from the device. */
    data object Error : GameDetailUiState
}
