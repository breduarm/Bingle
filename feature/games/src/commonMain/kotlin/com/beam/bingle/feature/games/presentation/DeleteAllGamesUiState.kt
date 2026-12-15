package com.beam.bingle.feature.games.presentation

/**
 * Settings' "Delete all games" (spec 009 AC-11 to AC-17). [isVisible] hides the whole "Data" section, not just
 * disables it, below two Games or when the counts can't be read. The warning reads [activeCount] and [finishedCount].
 */
data class DeleteAllGamesUiState(
    val isVisible: Boolean = false,
    val activeCount: Int = 0,
    val finishedCount: Int = 0,
    val isWarningShown: Boolean = false,
    val isDeleting: Boolean = false,
    val deleteFailed: Boolean = false,
)
