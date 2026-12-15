package com.beam.bingle.feature.games.presentation

import kotlinx.datetime.LocalDate

sealed interface GameDetailUiState {
    data object Loading : GameDetailUiState

    /**
     * The Game's header; its Cards list is `CardListViewModel`'s (spec 002).
     *
     * @property cardCount Cards, Drafts included, and [callCount] Calls: what "Delete game" would delete (spec 009 AC-5).
     * @property isDeletePromptShown the confirm prompt is open (AC-5). Never for an empty Game (AC-5a).
     * @property isDeleting a delete is under way: ignore further taps (AC-16).
     * @property deleteFailed the last delete failed and nothing was deleted (AC-17); show it once, then send
     *   [GameDetailEvent.DeleteErrorShown].
     */
    data class Content(
        val nickname: String,
        val date: LocalDate,
        val cardCount: Int = 0,
        val callCount: Int = 0,
        val isDeletePromptShown: Boolean = false,
        val isDeleting: Boolean = false,
        val deleteFailed: Boolean = false,
    ) : GameDetailUiState

    data object NotFound : GameDetailUiState

    /** The Game is finished (spec 004 AC-7): Game detail never shows it, so the screen leaves at once. */
    data object Finished : GameDetailUiState

    /** The Game could not be read from the device. */
    data object Error : GameDetailUiState
}
