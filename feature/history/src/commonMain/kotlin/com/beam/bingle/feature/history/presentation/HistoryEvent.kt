package com.beam.bingle.feature.history.presentation

sealed interface HistoryEvent {
    /** The "Delete" button a swipe revealed on a row: deletes at once, with no prompt (spec 009 AC-5b). [id] is a [HistoryRowUi.gameId]. */
    data class DeleteGame(val id: String) : HistoryEvent
}
