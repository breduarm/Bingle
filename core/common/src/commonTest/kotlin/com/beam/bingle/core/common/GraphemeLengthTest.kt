package com.beam.bingle.core.common

import kotlin.test.Test
import kotlin.test.assertEquals

/** Runs on the Android host and the iOS simulator: both must count the same (spec 001 AC-19). */
class GraphemeLengthTest {
    @Test
    fun `empty string has no characters`() {
        assertEquals(0, "".graphemeLength())
    }

    @Test
    fun `plain ascii counts one per letter`() {
        assertEquals(20, "Friday at St. Mary's".graphemeLength())
    }

    @Test
    fun `precomposed accented letter counts as one`() {
        assertEquals(1, "é".graphemeLength())
    }

    @Test
    fun `letter with combining accent counts as one`() {
        assertEquals(1, "é".graphemeLength())
    }

    @Test
    fun `emoji outside the basic plane counts as one`() {
        assertEquals(1, "👍".graphemeLength()) // thumbs up
    }

    @Test
    fun `emoji with skin tone modifier counts as one`() {
        assertEquals(1, "👍🏽".graphemeLength())
    }

    @Test
    fun `zero width joiner family emoji counts as one`() {
        assertEquals(1, "👨‍👩‍👧".graphemeLength())
    }

    @Test
    fun `flag emoji counts as one`() {
        assertEquals(1, "🇪🇨".graphemeLength()) // Ecuador
    }

    @Test
    fun `mixed text counts each visible character once`() {
        assertEquals(10, "Bingo 🎉 éé".graphemeLength())
    }
}
