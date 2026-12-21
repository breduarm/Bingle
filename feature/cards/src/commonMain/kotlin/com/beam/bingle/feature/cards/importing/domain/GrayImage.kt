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

    /**
     * This image at most [longSide] pixels on its long side, each pixel the average of those it covers; itself when it
     * is already that small.
     */
    fun scaledToFit(longSide: Int): GrayImage {
        val step = maxOf(width, height).toFloat() / longSide
        if (step <= 1f) return this
        val w = maxOf(1, (width / step).toInt())
        val h = maxOf(1, (height / step).toInt())
        val out = ByteArray(w * h)
        for (y in 0 until h) {
            val y0 = (y * height) / h
            val y1 = maxOf(y0 + 1, ((y + 1) * height) / h)
            for (x in 0 until w) {
                val x0 = (x * width) / w
                val x1 = maxOf(x0 + 1, ((x + 1) * width) / w)
                var sum = 0
                for (sy in y0 until y1) for (sx in x0 until x1) sum += this[sx, sy]
                out[y * w + x] = (sum / ((y1 - y0) * (x1 - x0))).toByte()
            }
        }
        return GrayImage(w, h, out)
    }

    /** The pixels inside [box], clipped to this image; at least one pixel. */
    fun crop(box: Box): GrayImage {
        val left = box.left.toInt().coerceIn(0, width - 1)
        val top = box.top.toInt().coerceIn(0, height - 1)
        val right = box.right.toInt().coerceIn(left + 1, width)
        val bottom = box.bottom.toInt().coerceIn(top + 1, height)
        val w = right - left
        val out = ByteArray(w * (bottom - top))
        for (y in top until bottom) pixels.copyInto(out, (y - top) * w, y * width + left, y * width + right)
        return GrayImage(w, bottom - top, out)
    }

    override fun equals(other: Any?): Boolean =
        other is GrayImage && other.width == width && other.height == height && other.pixels.contentEquals(pixels)

    override fun hashCode(): Int = 31 * (31 * width + height) + pixels.contentHashCode()

    private companion object {
        const val BYTE = 0xFF
        const val TURNS = 4
    }
}
