package com.beam.bingle.feature.games.presentation

import com.beam.bingle.feature.games.domain.Nickname
import kotlinx.datetime.LocalDate

/**
 * @property nicknameLength user-visible characters after trimming, for a live "n / 40" counter.
 * @property isNicknameOverLimit the live counter should show as an error (AC-19); the UI never compares itself.
 * @property isLoading "Edit game" is reading the Game (spec 008): the form is disabled, and its values are placeholders
 *   until the Game arrives.
 * @property isSaving true from Confirm until a failure; while true, Confirm and Cancel are ignored
 *   (AC-14, AC-15). It stays true after success, so navigation must replace this screen.
 */
data class CreateGameUiState(
    val date: LocalDate,
    val nickname: String = "",
    val nicknameLength: Int = 0,
    val maxNicknameLength: Int = Nickname.MAX_LENGTH,
    val error: CreateGameError? = null,
    val isSaving: Boolean = false,
    val isLoading: Boolean = false,
) {
    val isNicknameOverLimit: Boolean get() = nicknameLength > maxNicknameLength
}
