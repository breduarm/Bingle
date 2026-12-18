package com.beam.bingle.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Spec 014 AC-29a: the five built-in lucky Patterns, as the owner drew them (Q13). Columns B I N G O, rows 1 to 5. */
class LuckyBuiltInPatternTest {
    /** "B3" → the index of column B, row 3. */
    private fun cells(vararg names: String): Set<Int> = names.map { name ->
        index(row = name.substring(1).toInt() - 1, column = "BINGO".indexOf(name[0]))
    }.toSet()

    private fun row(n: Int) = (0..4).map { index(n - 1, it) }.toSet()
    private fun column(letter: Char) = (0..4).map { index(it, "BINGO".indexOf(letter)) }.toSet()

    @Test
    fun `one`() {
        assertEquals(cells("B3", "I2", "N1", "N2", "N4", "N5") + row(5), LuckyBuiltInPattern.ONE.pattern.shapes.single())
    }

    @Test
    fun `four`() {
        assertEquals(
            cells("B1", "B2") + row(3) + column('O') - CardLayout.CENTER,
            LuckyBuiltInPattern.FOUR.pattern.shapes.single(),
        )
    }

    @Test
    fun `seven`() {
        assertEquals(
            cells("B1", "I1", "B3", "I3", "G3", "O3") + column('N') - CardLayout.CENTER,
            LuckyBuiltInPattern.SEVEN.pattern.shapes.single(),
        )
    }

    @Test
    fun `equals`() {
        assertEquals(row(2) + row(4), LuckyBuiltInPattern.EQUALS.pattern.shapes.single())
    }

    @Test
    fun `plus`() {
        assertEquals(column('N') + row(3) - CardLayout.CENTER, LuckyBuiltInPattern.PLUS.pattern.shapes.single())
    }

    @Test
    fun `the center is free on every built-in lucky pattern`() {
        LuckyBuiltInPattern.entries.forEach { assertFalse(CardLayout.CENTER in it.pattern.preview, it.name) }
    }

    @Test
    fun `names are the symbols in this order and ids are stable`() {
        assertEquals(listOf("1", "4", "7", "=", "+"), LuckyBuiltInPattern.entries.map { it.symbol })
        assertEquals(
            listOf("lucky_1", "lucky_4", "lucky_7", "lucky_equals", "lucky_plus"),
            LuckyBuiltInPattern.entries.map { it.id.value },
        )
        LuckyBuiltInPattern.entries.forEach {
            assertEquals(PatternName.Custom(it.symbol), it.pattern.name)
            assertEquals(PatternKind.LUCKY, it.pattern.kind)
            assertTrue(it.pattern.isBuiltIn)
            assertEquals(it, LuckyBuiltInPattern.of(it.id))
        }
    }

    @Test
    fun `regular built-ins are regular and built-in`() {
        BuiltInPattern.entries.forEach {
            assertEquals(PatternKind.REGULAR, it.pattern.kind)
            assertTrue(it.pattern.isBuiltIn)
        }
        assertFalse(WinPattern(PatternId("custom"), PatternName.Custom("T"), listOf(setOf(1))).isBuiltIn)
    }
}
