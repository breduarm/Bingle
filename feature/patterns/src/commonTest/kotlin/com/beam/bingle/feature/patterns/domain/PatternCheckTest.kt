package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.patterns.BUILT_IN_NAMES
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PatternCheckTest {
    private val custom = listOf(WinPattern(PatternId("t"), PatternName.Custom("Letter T"), listOf(setOf(0, 1))))

    @Test
    fun `a valid name and shape pass`() {
        assertTrue(PatternCheck.of(null, "Stamp", setOf(1), BUILT_IN_NAMES, custom).isValid)
    }

    @Test
    fun `built-in and custom names are taken`() {
        assertEquals(PatternNameProblem.TAKEN, PatternCheck.of(null, "x", setOf(1), BUILT_IN_NAMES, custom).nameProblem)
        assertEquals(PatternNameProblem.TAKEN, PatternCheck.of(null, "letter T", setOf(1), BUILT_IN_NAMES, custom).nameProblem)
    }

    @Test
    fun `a pattern's own name is not taken`() {
        assertTrue(PatternCheck.of(PatternId("t"), "letter t", setOf(1), BUILT_IN_NAMES, custom).isValid)
    }

    @Test
    fun `center only needs a cell`() {
        val check = PatternCheck.of(null, "Dot", setOf(CardLayout.CENTER), BUILT_IN_NAMES, custom)

        assertTrue(check.needsCell)
        assertFalse(check.isValid)
    }
}
