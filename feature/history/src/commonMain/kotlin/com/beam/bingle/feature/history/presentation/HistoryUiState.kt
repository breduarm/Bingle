package com.beam.bingle.feature.history.presentation

import kotlinx.datetime.LocalDate

sealed interface HistoryUiState {
    data object Loading : HistoryUiState

    /** No Game is finished yet (spec 004 AC-12). */
    data object Empty : HistoryUiState

    /** Most recently finished first (AC-11). */
    data class Content(val rows: List<HistoryRowUi>) : HistoryUiState

    /** Finished Games could not be read from the device. */
    data object Error : HistoryUiState
}

/** @property winCount 0 means "No bingo" (AC-11). */
data class HistoryRowUi(val gameId: String, val nickname: String, val date: LocalDate, val winCount: Int)
