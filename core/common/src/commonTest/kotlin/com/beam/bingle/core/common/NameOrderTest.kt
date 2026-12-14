package com.beam.bingle.core.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Runs on the Android host and the iOS simulator: both must order names the same (spec 005 AC-3). */
class NameOrderTest {
    @Test
    fun `orders alphabetically`() {
        assertEquals(listOf("Diamond", "Letter T", "Postage stamp"), listOf("Postage stamp", "Diamond", "Letter T").sortedWith(NameOrder))
    }

    @Test
    fun `ignores case`() {
        assertEquals(listOf("apple", "Banana", "cherry"), listOf("cherry", "Banana", "apple").sortedWith(NameOrder))
        assertEquals(0, NameOrder.compare("letter t", "Letter T"))
    }

    @Test
    fun `an accented letter sorts with its base letter`() {
        assertEquals(listOf("eagle", "élan", "fox"), listOf("fox", "élan", "eagle").sortedWith(NameOrder))
    }

    @Test
    fun `a shorter prefix comes first`() {
        assertTrue(NameOrder.compare("Line", "Line 2") < 0)
    }
}
