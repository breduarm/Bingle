package com.beam.bingle.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CallsTest {
    @Test
    fun `letter follows the range`() {
        val expected = mapOf(
            1 to Column.B, 15 to Column.B,
            16 to Column.I, 30 to Column.I,
            31 to Column.N, 45 to Column.N,
            46 to Column.G, 60 to Column.G,
            61 to Column.O, 75 to Column.O,
        )

        expected.forEach { (number, column) -> assertEquals(column, Calls.columnOf(number), "for $number") }
    }

    @Test
    fun `range is 1 to 75`() {
        assertTrue(Calls.isValid(1))
        assertTrue(Calls.isValid(75))
        assertFalse(Calls.isValid(0))
        assertFalse(Calls.isValid(76))
        assertEquals(75, Calls.COUNT)
    }

    @Test
    fun `no column outside the range`() {
        assertFailsWith<IllegalArgumentException> { Calls.columnOf(0) }
        assertFailsWith<IllegalArgumentException> { Calls.columnOf(76) }
    }
}
