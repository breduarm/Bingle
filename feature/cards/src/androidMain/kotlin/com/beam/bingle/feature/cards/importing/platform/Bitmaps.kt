package com.beam.bingle.feature.cards.importing.platform

import android.graphics.Bitmap
import android.graphics.Color
import com.beam.bingle.feature.cards.importing.domain.GrayImage

/** About this many pixels on a page's long side: enough for the recognizers, little enough for memory (plan R4). */
internal const val PAGE_LONG_SIDE = 2000

private const val RED = 77
private const val GREEN = 150
private const val BLUE = 29
private const val SHIFT = 8
private const val WHITE = 255

/** [bitmap] in 8-bit luminance on white, row by row, so a page holds a quarter of the memory. */
internal fun grayImage(bitmap: Bitmap): GrayImage {
    val w = bitmap.width
    val h = bitmap.height
    val gray = ByteArray(w * h)
    val row = IntArray(w)
    for (y in 0 until h) {
        bitmap.getPixels(row, 0, w, 0, y, w, 1)
        for (x in 0 until w) {
            val c = row[x]
            val luminance = (RED * Color.red(c) + GREEN * Color.green(c) + BLUE * Color.blue(c)) shr SHIFT
            // On white: a transparent pixel of a screenshot is paper, not ink.
            val alpha = Color.alpha(c)
            gray[y * w + x] = ((luminance * alpha + WHITE * (WHITE - alpha)) / WHITE).toByte()
        }
    }
    return GrayImage(w, h, gray)
}

/** [image] as a bitmap, for the recognizer. The caller recycles it. */
internal fun bitmapOf(image: GrayImage): Bitmap {
    val bitmap = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
    val row = IntArray(image.width)
    for (y in 0 until image.height) {
        for (x in 0 until image.width) {
            val v = image[x, y]
            row[x] = Color.rgb(v, v, v)
        }
        bitmap.setPixels(row, 0, image.width, 0, y, image.width, 1)
    }
    return bitmap
}

/** The scale that brings a [width]×[height] image to at most [PAGE_LONG_SIDE] on its long side. */
internal fun pageScale(width: Int, height: Int): Float = minOf(1f, PAGE_LONG_SIDE.toFloat() / maxOf(width, height))
