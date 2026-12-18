package com.beam.bingle.core.database

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The pre-spec-014 rule (spec 008 AC-12, AC-13), kept for the 4 → 5 migration (spec 014 AC-34). */
class LegacyLuckyRuleTest {
    private val standard24 = "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65"
    private val standard25 = "14,16,31,46,61,3,17,32,47,62,11,18,35,48,63,1,19,33,49,64,7,20,34,50,65"

    @Test
    fun `24 numbers with the center free was standard`() {
        assertFalse(LegacyLuckyRule.wasLucky(standard24))
    }

    @Test
    fun `25 numbers was standard`() {
        assertFalse(LegacyLuckyRule.wasLucky(standard25))
    }

    @Test
    fun `a free cell off the center made it lucky`() {
        assertTrue(LegacyLuckyRule.wasLucky(standard24.replaceFirst("14,", "F,")))
    }

    @Test
    fun `a numbered center with another free cell made it lucky`() {
        assertTrue(LegacyLuckyRule.wasLucky(standard25.replaceFirst("14,", "F,")))
    }

    @Test
    fun `one number and 24 free was lucky`() {
        assertTrue(LegacyLuckyRule.wasLucky((List(24) { "F" } + "70").joinToString(",")))
    }

    @Test
    fun `drafts were never lucky`() {
        assertFalse(LegacyLuckyRule.wasLucky(List(25) { "F" }.joinToString(",")), "no number")
        assertFalse(LegacyLuckyRule.wasLucky("99" + standard24.removePrefix("14")), "out of range")
        assertFalse(LegacyLuckyRule.wasLucky("," + standard24.substringAfter(",")), "an empty cell, saved before spec 008")
    }

    @Test
    fun `cells the app didn't write are left alone`() {
        assertFalse(LegacyLuckyRule.wasLucky("not,cells"))
    }
}
