package com.beam.bingle.core.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class UuidIdGeneratorTest {
    @Test
    fun `generates distinct ids`() {
        val first = UuidIdGenerator.newId()
        val second = UuidIdGenerator.newId()

        assertNotEquals(first, second)
    }

    @Test
    fun `generates ids in canonical uuid form`() {
        val id = UuidIdGenerator.newId()

        assertEquals(36, id.length)
        assertEquals(listOf(8, 13, 18, 23), id.indices.filter { id[it] == '-' })
    }
}
