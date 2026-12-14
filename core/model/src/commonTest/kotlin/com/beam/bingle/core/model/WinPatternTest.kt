package com.beam.bingle.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WinPatternTest {
    private fun pattern(vararg shapes: Set<Int>) = WinPattern(PatternId("p"), PatternName.Custom("Custom"), shapes.toList())

    @Test
    fun `a pattern needs at least one shape`() {
        assertFailsWith<IllegalArgumentException> { pattern() }
    }

    @Test
    fun `a shape can't be empty`() {
        assertFailsWith<IllegalArgumentException> { pattern(setOf(0), emptySet()) }
    }

    @Test
    fun `a shape stays on the 5x5 card`() {
        assertFailsWith<IllegalArgumentException> { pattern(setOf(-1)) }
        assertFailsWith<IllegalArgumentException> { pattern(setOf(25)) }
    }

    @Test
    fun `preview is the first shape`() {
        assertEquals(setOf(0, 24), pattern(setOf(0, 24), setOf(12)).preview)
    }
}
