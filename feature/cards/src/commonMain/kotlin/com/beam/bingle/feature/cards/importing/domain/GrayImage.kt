package com.beam.bingle.feature.cards.importing.domain

/**
 * A page or photo as 8-bit luminance, row-major, 0 black to 255 white, upright as the user sees it. Held in memory only
 * (spec 006 AC-41).
 */
internal class GrayImage(val width: Int, val height: Int, val pixels: ByteArray) {
    init {
        require(width > 0 && height > 0 && pixels.size == width * height) { "a ${width}x$height image has ${width * height} pixels" }
    }

    /** The luminance at ([x], [y]), 0 to 255. */
    operator fun get(x: Int, y: Int): Int = pixels[y * width + x].toInt() and BYTE

    /** This image turned clockwise by [quarterTurns] quarter turns (AC-19). */
    fun rotated(quarterTurns: Int): GrayImage {
        val turns = ((quarterTurns % TURNS) + TURNS) % TURNS
        if (turns == 0) return this
        val w = if (turns == 2) width else height
        val h = if (turns == 2) height else width
        val out = ByteArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                out[y * w + x] = when (turns) {
                    1 -> pixels[(height - 1 - x) * width + y]
                    2 -> pixels[(height - 1 - y) * width + (width - 1 - x)]
                    else -> pixels[x * width + (width - 1 - y)]
                }
            }
        }
        return GrayImage(w, h, out)
    }

    private companion object {
        const val BYTE = 0xFF
        const val TURNS = 4
    }
}
