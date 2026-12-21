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

    // AC-25a, plan R4: a page is kept only as a small preview
    @Test
    fun `scaled down to a long side averaging the pixels it covers`() {
        val page = GrayImage(4, 2, byteArrayOf(0, 100, 50, 50, 100, 0, 50, 50))

        val half = page.scaledToFit(2)

        assertEquals(listOf(listOf(50, 50)), half.rows())
        assertEquals(page, page.scaledToFit(10))
    }

    // AC-25a: the Card's region of its page
    @Test
    fun `a crop keeps the pixels inside the box clipped to the image`() {
        assertEquals(listOf(listOf(2, 3), listOf(5, 6)), numbered().crop(Box(1f, 0f, 3f, 2f)).rows())
        assertEquals(listOf(listOf(4, 5)), numbered().crop(Box(-5f, 1f, 2f, 9f)).rows())
    }
}
