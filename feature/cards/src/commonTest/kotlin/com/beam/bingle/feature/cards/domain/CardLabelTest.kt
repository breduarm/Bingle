package com.beam.bingle.feature.cards.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CardLabelTest {
    @Test
    fun `trims leading and trailing whitespace`() {
        assertEquals(CardLabelValidation.Valid("Sheet 2"), CardLabel.validate("  Sheet 2 \n"))
    }

    @Test
    fun `blank means no label`() {
        assertEquals(CardLabelValidation.Valid(null), CardLabel.validate(""))
        assertEquals(CardLabelValidation.Valid(null), CardLabel.validate("   "))
    }

    @Test
    fun `accepts 20 characters and rejects 21`() {
        assertEquals(CardLabelValidation.Valid("a".repeat(20)), CardLabel.validate("a".repeat(20)))
        assertEquals(CardLabelValidation.TooLong, CardLabel.validate("a".repeat(21)))
    }

    @Test
    fun `counts emoji and accented letters as one character`() {
        val family = "👨‍👩‍👧" // one grapheme
        val twenty = family.repeat(10) + "é".repeat(10)

        assertEquals(20, CardLabel.length(twenty))
        assertEquals(CardLabelValidation.Valid(twenty), CardLabel.validate(twenty))
    }

    @Test
    fun `length is counted after trimming`() {
        assertEquals(4, CardLabel.length("  Blue  "))
    }
}
