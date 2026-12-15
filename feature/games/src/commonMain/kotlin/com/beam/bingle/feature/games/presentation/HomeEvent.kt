package com.beam.bingle.feature.games.presentation

sealed interface HomeEvent {
    /** The "Delete" button a swipe revealed on a row: deletes at once, with no prompt (spec 009 AC-5b). [id] is a [GameRow.id]. */
    data class DeleteGame(val id: String) : HomeEvent
}
