package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.graphemeLength

/** The rules for a Game's nickname (spec 001 AC-11, AC-12, AC-19). */
internal object Nickname {
    /** In user-visible characters: an emoji or an accented letter counts as one. */
    const val MAX_LENGTH: Int = 40

    fun validate(raw: String): NicknameValidation {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> NicknameValidation.Invalid(NicknameError.Blank)
            trimmed.graphemeLength() > MAX_LENGTH -> NicknameValidation.Invalid(NicknameError.TooLong)
            else -> NicknameValidation.Valid(trimmed)
        }
    }

    /** The length the user sees, after trimming, for a live counter. */
    fun length(raw: String): Int = raw.trim().graphemeLength()
}
