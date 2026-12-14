package com.beam.bingle.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PatternRulesTest {
    private fun custom(id: String, name: String, shape: Set<Int>) = WinPattern(PatternId(id), PatternName.Custom(name), listOf(shape))

    private val catalog = BuiltInPattern.entries.map { it.pattern } + custom("t", "Letter T", setOf(0, 1, 2, 3, 4, 7, 12, 17, 22))

    @Test
    fun `center only has no cell besides center`() {
        assertFalse(PatternRules.hasCellBesidesCenter(emptySet()))
        assertFalse(PatternRules.hasCellBesidesCenter(setOf(CardLayout.CENTER)))
    }

    @Test
    fun `any other cell counts with or without the center`() {
        assertTrue(PatternRules.hasCellBesidesCenter(setOf(0)))
        assertTrue(PatternRules.hasCellBesidesCenter(setOf(0, CardLayout.CENTER)))
    }

    @Test
    fun `name key ignores case and surrounding whitespace`() {
        assertEquals(PatternRules.nameKey("Letter T"), PatternRules.nameKey("  letter t "))
    }

    @Test
    fun `name key keeps inner spaces`() {
        assertFalse(PatternRules.nameKey("Letter T") == PatternRules.nameKey("LetterT"))
    }

    @Test
    fun `same shape as four corners`() {
        assertEquals(BuiltInPattern.FOUR_CORNERS.id, PatternRules.sameShapeAs(setOf(24, 0, 20, 4), catalog)?.id)
    }

    @Test
    fun `same shape as one line of single line`() {
        assertEquals(BuiltInPattern.SINGLE_LINE.id, PatternRules.sameShapeAs(setOf(2, 7, 12, 17, 22), catalog)?.id)
    }

    @Test
    fun `a full grid is blackout`() {
        assertEquals(BuiltInPattern.BLACKOUT.id, PatternRules.sameShapeAs((0 until 25).toSet(), catalog)?.id)
    }

    @Test
    fun `same shape as a custom pattern`() {
        assertEquals(PatternId("t"), PatternRules.sameShapeAs(setOf(0, 1, 2, 3, 4, 7, 12, 17, 22), catalog)?.id)
    }

    @Test
    fun `a pattern never matches itself`() {
        assertNull(PatternRules.sameShapeAs(setOf(0, 1, 2, 3, 4, 7, 12, 17, 22), catalog, except = PatternId("t")))
    }

    @Test
    fun `a subset is not the same shape`() {
        assertNull(PatternRules.sameShapeAs(setOf(0, 4, 20), catalog))
    }
}
