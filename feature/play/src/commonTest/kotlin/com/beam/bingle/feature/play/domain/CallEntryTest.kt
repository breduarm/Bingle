package com.beam.bingle.feature.play.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CallEntryTest {
    private fun typed(vararg digits: Int) = digits.fold(CallEntry.EMPTY) { entry, d -> entry.typeDigit(d) }

    @Test
    fun `starts empty with nothing to call`() {
        assertEquals("", CallEntry.EMPTY.digits)
        assertNull(CallEntry.EMPTY.parse())
    }

    @Test
    fun `accepts at most two digits`() {
        assertEquals("52", typed(5, 2, 7).digits)
        assertEquals(52, typed(5, 2, 7).parse())
    }

    @Test
    fun `ignores anything that is not a digit`() {
        assertEquals("4", typed(4, 10, -1).digits)
    }

    @Test
    fun `07 is 7`() {
        assertEquals(7, typed(0, 7).parse())
    }

    @Test
    fun `0 and 00 are 0`() {
        assertEquals(0, typed(0).parse())
        assertEquals(0, typed(0, 0).parse())
    }

    @Test
    fun `backspace removes the last digit`() {
        assertEquals("5", typed(5, 2).backspace().digits)
        assertEquals("", CallEntry.EMPTY.backspace().digits)
    }
}
