package com.beam.bingle.feature.cards.importing.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val PAPER = 220
private const val WATERMARK = 110
private const val DIGIT = 10

/**
 * A 240×240 page of paper with two "digit" strokes (6 px wide, 40 tall) and a thin "watermark" line crossing both, as
 * printed. With [dim], the right half is that much darker, as uneven light on a photo.
 */
private fun page(dim: Double = 1.0): GrayImage {
    val size = 240
    val pixels = ByteArray(size * size) { i ->
        val x = i % size
        val y = i / size
        val value = when {
            (x in 60..65 || x in 180..185) && y in 100..140 -> DIGIT
            y == 120 || y == 121 -> WATERMARK
            else -> PAPER
        }
        (if (x >= size / 2) (value * dim).toInt() else value).toByte()
    }
    return GrayImage(size, size, pixels)
}

private fun GrayImage.isInk(x: Int, y: Int) = this[x, y] == 0

class InkFilterTest {
    @Test
    fun `the fixed level keeps the digits and drops the watermark and paper`() {
        val clean = InkFilter.fixed(page())

        assertTrue(clean.isInk(62, 110))
        assertEquals(false, clean.isInk(75, 120))
        assertEquals(false, clean.isInk(10, 10))
    }

    @Test
    fun `by region the digits stay and the watermark goes under uneven light`() {
        val clean = InkFilter.byRegion(page(dim = 0.7))

        assertTrue(clean.isInk(62, 110))
        assertTrue(clean.isInk(182, 110))
        assertEquals(false, clean.isInk(75, 120))
        assertEquals(false, clean.isInk(195, 120))
        assertEquals(false, clean.isInk(200, 200))
    }

    @Test
    fun `a page with no ink turns white`() {
        val blank = GrayImage(100, 100, ByteArray(100 * 100) { (PAPER - it % 20).toByte() })

        assertTrue(InkFilter.byRegion(blank).pixels.all { it == (-1).toByte() })
    }

    @Test
    fun `the cleaned image keeps its size`() {
        val clean = InkFilter.byRegion(GrayImage(7, 3, ByteArray(21)))

        assertEquals(7 to 3, clean.width to clean.height)
    }
}
