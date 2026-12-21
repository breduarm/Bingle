package com.beam.bingle.feature.cards.importing.domain


/**
 * Keeps only a page's darkest ink, black on white (ADR-0006, three reads per page). Card numbers are printed solid black;
 * the watermarks, art and shading over them are lighter, so dropping lighter pixels leaves the numbers clear for the
 * recognizer.
 */
internal object InkFilter {
    /** Below this luminance a pixel is ink, on a scan or PDF page. */
    const val INK_LEVEL = 80

    /** Where between a region's ink and its paper the cut falls, on photos with uneven light. */
    const val REGION_FRACTION = 0.3

    private const val BLACK: Byte = 0
    private const val WHITE: Byte = -1
    private const val TILES = 24
    private const val SAMPLE_STEP = 2
    private const val INK_PERCENTILE = 0.02
    private const val PAPER_PERCENTILE = 0.8

    /** A region whose ink is less than this much darker than its paper has no ink. */
    private const val MIN_CONTRAST = 70
    private const val LEVELS = 256

    /** Pixels darker than [level] become black, the rest white. */
    fun fixed(image: GrayImage, level: Int = INK_LEVEL): GrayImage =
        GrayImage(image.width, image.height, ByteArray(image.pixels.size) { if (image.pixels[it].toInt() and 0xFF < level) BLACK else WHITE })

    /**
     * Like [fixed], with a level per region: [fraction] of the way from the region's ink (its darkest 2%) to its paper
     * (80% of it is darker). A region is a 1/24th of the long side, measured with its neighbours. A region with no clear
     * ink turns white.
     */
    fun byRegion(image: GrayImage, fraction: Double = REGION_FRACTION): GrayImage {
        val w = image.width
        val h = image.height
        val tile = maxOf(1, maxOf(w, h) / TILES)
        val columns = (w + tile - 1) / tile
        val rows = (h + tile - 1) / tile
        val cuts = IntArray(columns * rows)
        val histogram = IntArray(LEVELS)
        for (ty in 0 until rows) {
            for (tx in 0 until columns) {
                histogram.fill(0)
                var count = 0
                for (y in maxOf(0, (ty - 1) * tile) until minOf(h, (ty + 2) * tile)) {
                    var x = maxOf(0, (tx - 1) * tile)
                    val end = minOf(w, (tx + 2) * tile)
                    while (x < end) {
                        histogram[image[x, y]]++
                        count++
                        x += SAMPLE_STEP
                    }
                }
                val ink = percentile(histogram, count, INK_PERCENTILE)
                val paper = percentile(histogram, count, PAPER_PERCENTILE)
                cuts[ty * columns + tx] = if (paper - ink < MIN_CONTRAST) -1 else ink + (fraction * (paper - ink)).toInt()
            }
        }
        val out = ByteArray(w * h)
        for (y in 0 until h) {
            val row = (y / tile) * columns
            for (x in 0 until w) {
                out[y * w + x] = if (image[x, y] < cuts[row + x / tile]) BLACK else WHITE
            }
        }
        return GrayImage(w, h, out)
    }

    private fun percentile(histogram: IntArray, count: Int, share: Double): Int {
        var seen = 0
        for (level in 0 until LEVELS) {
            seen += histogram[level]
            if (seen >= share * count) return level
        }
        return LEVELS - 1
    }
}
