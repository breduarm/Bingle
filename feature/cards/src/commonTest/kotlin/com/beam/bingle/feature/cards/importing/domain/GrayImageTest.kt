package com.beam.bingle.feature.cards.importing.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** A 3×2 image whose pixels are 1 to 6, row by row. */
private fun numbered() = GrayImage(3, 2, ByteArray(6) { (it + 1).toByte() })

private fun GrayImage.rows(): List<List<Int>> = (0 until height).map { y -> (0 until width).map { x -> this[x, y] } }

class GrayImageTest {
    // AC-19
    @Test
    fun `a quarter turn clockwise puts the bottom left at the top left`() {
        assertEquals(listOf(listOf(4, 1), listOf(5, 2), listOf(6, 3)), numbered().rotated(1).rows())
    }

    @Test
    fun `two and three quarter turns and a full turn`() {
        assertEquals(listOf(listOf(6, 5, 4), listOf(3, 2, 1)), numbered().rotated(2).rows())
        assertEquals(listOf(listOf(3, 6), listOf(2, 5), listOf(1, 4)), numbered().rotated(3).rows())
        assertEquals(numbered().rows(), numbered().rotated(4).rows())
    }

    @Test
    fun `luminance reads as 0 to 255`() {
        assertEquals(255, GrayImage(1, 1, byteArrayOf(-1))[0, 0])
    }
}
