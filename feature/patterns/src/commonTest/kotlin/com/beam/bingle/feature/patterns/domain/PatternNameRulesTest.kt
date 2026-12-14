package com.beam.bingle.feature.patterns.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PatternNameRulesTest {
    private val taken = listOf("Single line", "Four corners", "X", "Blackout", "Letter T")

    @Test
    fun `blank name is empty`() {
        assertEquals(PatternNameProblem.EMPTY, PatternNameRules.problem("", taken))
        assertEquals(PatternNameProblem.EMPTY, PatternNameRules.problem("   ", taken))
    }

    @Test
    fun `30 characters after trimming is accepted`() {
        assertNull(PatternNameRules.problem("  " + "a".repeat(30) + " ", taken))
    }

    @Test
    fun `31 characters is too long`() {
        assertEquals(PatternNameProblem.TOO_LONG, PatternNameRules.problem("a".repeat(31), taken))
    }

    @Test
    fun `emoji count as one character`() {
        val thirty = "🎱".repeat(30)

        assertEquals(30, PatternNameRules.length(thirty))
        assertNull(PatternNameRules.problem(thirty, taken))
        assertEquals(PatternNameProblem.TOO_LONG, PatternNameRules.problem(thirty + "🎱", taken))
    }

    @Test
    fun `name taken ignoring case`() {
        assertEquals(PatternNameProblem.TAKEN, PatternNameRules.problem(" letter t", taken))
        assertEquals(PatternNameProblem.TAKEN, PatternNameRules.problem("BLACKOUT", taken))
    }

    @Test
    fun `a free name has no problem`() {
        assertNull(PatternNameRules.problem("Postage stamp", taken))
    }
}
