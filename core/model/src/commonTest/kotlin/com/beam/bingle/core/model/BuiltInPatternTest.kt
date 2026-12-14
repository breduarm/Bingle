package com.beam.bingle.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BuiltInPatternTest {
    @Test
    fun `single line has 12 shapes of 5 cells`() {
        val shapes = BuiltInPattern.SINGLE_LINE.pattern.shapes

        assertEquals(12, shapes.size)
        assertTrue(shapes.all { it.size == 5 })
        assertEquals(12, shapes.toSet().size, "no shape twice")
        assertTrue((0..4).map { row -> (0..4).map { index(row, it) }.toSet() }.all { it in shapes }, "rows")
        assertTrue((0..4).map { col -> (0..4).map { index(it, col) }.toSet() }.all { it in shapes }, "columns")
        assertTrue(setOf(0, 6, 12, 18, 24) in shapes)
        assertTrue(setOf(4, 8, 12, 16, 20) in shapes)
    }

    @Test
    fun `four corners`() {
        assertEquals(listOf(setOf(0, 4, 20, 24)), BuiltInPattern.FOUR_CORNERS.pattern.shapes)
    }

    @Test
    fun `x has 9 cells in one shape`() {
        assertEquals(listOf(setOf(0, 6, 12, 18, 24, 4, 8, 16, 20)), BuiltInPattern.X.pattern.shapes)
    }

    @Test
    fun `blackout has 25 cells`() {
        assertEquals(listOf((0 until 25).toSet()), BuiltInPattern.BLACKOUT.pattern.shapes)
    }

    @Test
    fun `ids are stable because they are stored`() {
        assertEquals(
            listOf("single_line", "four_corners", "x", "blackout"),
            BuiltInPattern.entries.map { it.id.value },
        )
    }

    @Test
    fun `a built-in pattern is named by its built-in and previews its first shape`() {
        BuiltInPattern.entries.forEach { builtIn ->
            val pattern = builtIn.pattern
            assertEquals(builtIn.id, pattern.id)
            assertEquals(PatternName.BuiltIn(builtIn), pattern.name)
            assertEquals(pattern.shapes.first(), pattern.preview)
        }
    }

    @Test
    fun `lookup by id`() {
        assertEquals(BuiltInPattern.X, BuiltInPattern.of(PatternId("x")))
        assertEquals(null, BuiltInPattern.of(PatternId("custom-1")))
    }
}
