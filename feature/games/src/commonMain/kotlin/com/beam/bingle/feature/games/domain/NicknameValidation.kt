package com.beam.bingle.feature.games.domain

internal sealed interface NicknameValidation {
    /** [nickname] is trimmed and ready to save. */
    data class Valid(val nickname: String) : NicknameValidation

    data class Invalid(val error: NicknameError) : NicknameValidation
}
