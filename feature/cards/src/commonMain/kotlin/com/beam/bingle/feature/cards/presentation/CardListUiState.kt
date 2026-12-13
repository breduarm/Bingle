package com.beam.bingle.feature.cards.presentation

/** The cards section of Game detail (spec 002 AC-1 to AC-8). The app layer composes it under the Game header. */
sealed interface CardListUiState {
    data object Loading : CardListUiState

    /** No Cards yet: explain it and offer "Add card" (AC-2). */
    data object Empty : CardListUiState

    /** The Cards could not be read from the device. */
    data object Error : CardListUiState

    /** Cards and Drafts, oldest first (AC-4). */
    data class Content(val rows: List<CardRow>) : CardListUiState
}
