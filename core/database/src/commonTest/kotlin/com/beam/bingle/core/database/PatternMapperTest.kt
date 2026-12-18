package com.beam.bingle.core.database

import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PatternMapperTest {
    @Test
    fun `a shape is stored as sorted indices`() {
        assertEquals("0,4,20,24", customPatternEntity(PatternId("p"), "Corners", setOf(24, 0, 20, 4), createdAtEpochMs = 5).cells)
    }

    @Test
    fun `a custom pattern reads back with its name and one shape`() {
        val entity = customPatternEntity(PatternId("p"), "Letter T", setOf(0, 1, 2, 3, 4, 7, 12, 17, 22), createdAtEpochMs = 5)

        assertEquals(
            WinPattern(PatternId("p"), PatternName.Custom("Letter T"), listOf(setOf(0, 1, 2, 3, 4, 7, 12, 17, 22))),
            entity.toWinPattern(),
        )
        assertEquals(5, entity.createdAtEpochMs)
    }

    @Test
    fun `a finished game copy reads back the same way`() {
        val copy = FinishedGamePatternEntity(gameId = "g", patternId = "p", name = "Stamp", cells = "0,1,5,6")

        assertEquals(WinPattern(PatternId("p"), PatternName.Custom("Stamp"), listOf(setOf(0, 1, 5, 6))), copy.toWinPattern())
    }

    @Test
    fun `a lucky pattern round-trips its kind`() {
        val entity = customPatternEntity(PatternId("p"), "Pair", setOf(0, 1), createdAtEpochMs = 5, kind = PatternKind.LUCKY)
        val copy = FinishedGamePatternEntity(gameId = "g", patternId = "p", name = "Pair", cells = "0,1", isLucky = true)

        assertEquals(true, entity.isLucky)
        assertEquals(PatternKind.LUCKY, entity.toWinPattern().kind)
        assertEquals(PatternKind.LUCKY, copy.toWinPattern().kind)
    }

    @Test
    fun `a corrupt shape fails`() {
        assertFailsWith<IllegalArgumentException> { CustomPatternEntity("p", "Bad", "0,x", 0).toWinPattern() }
        assertFailsWith<IllegalArgumentException> { CustomPatternEntity("p", "Bad", "0,25", 0).toWinPattern() }
    }
}
