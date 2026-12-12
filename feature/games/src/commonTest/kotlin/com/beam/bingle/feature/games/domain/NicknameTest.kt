package com.beam.bingle.feature.games.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class NicknameTest {
    @Test
    fun `rejects empty`() {
        assertEquals(NicknameValidation.Invalid(NicknameError.Blank), Nickname.validate(""))
    }

    @Test
    fun `rejects whitespace only`() {
        assertEquals(NicknameValidation.Invalid(NicknameError.Blank), Nickname.validate("  \t\n "))
    }

    @Test
    fun `trims leading and trailing whitespace`() {
        assertEquals(NicknameValidation.Valid("Friday at St. Mary's"), Nickname.validate("  Friday at St. Mary's \n"))
    }

    @Test
    fun `keeps inner whitespace`() {
        assertEquals(NicknameValidation.Valid("Friday  night"), Nickname.validate("Friday  night"))
    }

    @Test
    fun `accepts exactly 40 characters`() {
        val forty = "a".repeat(40)

        assertEquals(NicknameValidation.Valid(forty), Nickname.validate(forty))
    }

    @Test
    fun `rejects 41 characters`() {
        assertEquals(NicknameValidation.Invalid(NicknameError.TooLong), Nickname.validate("a".repeat(41)))
    }

    @Test
    fun `measures length after trimming`() {
        val forty = "a".repeat(40)

        assertEquals(NicknameValidation.Valid(forty), Nickname.validate("   $forty   "))
    }

    @Test
    fun `counts emoji and accented letters as one character`() {
        val familyEmoji = "👨‍👩‍👧" // 8 UTF-16 units, 1 character
        val combiningE = "é"                                            // 2 UTF-16 units, 1 character
        val fortyCharacters = familyEmoji.repeat(20) + combiningE.repeat(20)

        assertEquals(NicknameValidation.Valid(fortyCharacters), Nickname.validate(fortyCharacters))
        assertEquals(NicknameValidation.Invalid(NicknameError.TooLong), Nickname.validate(fortyCharacters + "x"))
    }

    @Test
    fun `reports length in user visible characters`() {
        assertEquals(3, Nickname.length(" 🇪🇨 é "))
    }
}
