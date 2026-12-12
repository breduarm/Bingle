package com.beam.bingle.feature.games.domain

internal sealed interface NicknameError {
    /** Empty, or only whitespace (spec 001 AC-11). */
    data object Blank : NicknameError

    /** Longer than [Nickname.MAX_LENGTH] user-visible characters after trimming (AC-19). */
    data object TooLong : NicknameError
}
