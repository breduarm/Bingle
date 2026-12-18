package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.common.PatternNameProblem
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

    // Spec 011 Q8: a built-in's name in any language the app ships is taken, whatever the current language.
    @Test
    fun `a custom name matching a built-in in another language is taken`() {
        val english = listOf("Single line", "Four corners", "X", "Blackout")
        val spanish = listOf("Línea", "Cuatro esquinas", "X", "Tabla llena")

        assertEquals(PatternNameProblem.TAKEN, PatternCheck.of(null, "tabla LLENA", setOf(1), english, custom).nameProblem)
        assertEquals(PatternNameProblem.TAKEN, PatternCheck.of(null, " Línea ", setOf(1), english, custom).nameProblem)
        assertEquals(PatternNameProblem.TAKEN, PatternCheck.of(null, "blackout", setOf(1), spanish, custom).nameProblem)
        assertEquals(PatternNameProblem.TAKEN, PatternCheck.of(null, "Four Corners", setOf(1), spanish, custom).nameProblem)
    }

    // Spec 011 Q8: a custom Pattern saved before Spanish existed, named like a Spanish built-in, isn't renamed and can still be edited.
    @Test
    fun `an existing pattern keeps its name when it matches a built-in in another language`() {
        val old = custom + WinPattern(PatternId("l"), PatternName.Custom("Línea"), listOf(setOf(0, 1)))

        assertTrue(PatternCheck.of(PatternId("l"), "Línea", setOf(2), BUILT_IN_NAMES, old).isValid)
        assertTrue(PatternCheck.of(PatternId("l"), "línea", setOf(2), listOf("Línea", "Cuatro esquinas", "X", "Tabla llena"), old).isValid)
    }

    @Test
    fun `another pattern can't take the name of an existing pattern that matches a built-in`() {
        val old = custom + WinPattern(PatternId("l"), PatternName.Custom("Línea"), listOf(setOf(0, 1)))

        assertEquals(PatternNameProblem.TAKEN, PatternCheck.of(PatternId("t"), "Línea", setOf(1), BUILT_IN_NAMES, old).nameProblem)
    }
}
