package com.beam.bingle.feature.cards.importing.platform

import com.beam.bingle.feature.cards.importing.domain.GrayImage
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGBitmapContextCreate
import platform.CoreGraphics.CGBitmapContextCreateImage
import platform.CoreGraphics.CGColorSpaceCreateDeviceGray
import platform.CoreGraphics.CGColorSpaceRelease
import platform.CoreGraphics.CGContextDrawImage
import platform.CoreGraphics.CGContextRef
import platform.CoreGraphics.CGContextRelease
import platform.CoreGraphics.CGImageAlphaInfo
import platform.CoreGraphics.CGImageGetHeight
import platform.CoreGraphics.CGImageGetWidth
import platform.CoreGraphics.CGImageRef
import platform.CoreGraphics.CGRectMake

/** About this many pixels on a page's long side: enough for the recognizers, little enough for memory (plan R4). */
internal const val PAGE_LONG_SIDE = 2000.0

/**
 * Draws into a new 8-bit gray bitmap of [width]×[height] with [draw], and returns its pixels. The bitmap's first row is
 * the top of the image.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun grayImage(width: Int, height: Int, draw: (CGContextRef) -> Unit): GrayImage {
    val pixels = ByteArray(width * height)
    pixels.usePinned { pinned ->
        val space = CGColorSpaceCreateDeviceGray()
        val context = CGBitmapContextCreate(
            pinned.addressOf(0), width.toULong(), height.toULong(), 8u, width.toULong(), space, CGImageAlphaInfo.kCGImageAlphaNone.value,
        )
        CGColorSpaceRelease(space)
        checkNotNull(context) { "no ${width}x$height gray bitmap" }
        try {
            draw(context)
        } finally {
            CGContextRelease(context)
        }
    }
    return GrayImage(width, height, pixels)
}

/** [image] in gray, scaled down so its long side is at most [PAGE_LONG_SIDE]. */
@OptIn(ExperimentalForeignApi::class)
internal fun grayImage(image: CGImageRef): GrayImage {
    val width = CGImageGetWidth(image).toDouble()
    val height = CGImageGetHeight(image).toDouble()
    val scale = minOf(1.0, PAGE_LONG_SIDE / maxOf(width, height))
    val w = maxOf(1, (width * scale).toInt())
    val h = maxOf(1, (height * scale).toInt())
    return grayImage(w, h) { context -> CGContextDrawImage(context, CGRectMake(0.0, 0.0, w.toDouble(), h.toDouble()), image) }
}

/** [image] as a gray CGImage, for the recognizer. The caller releases it. */
@OptIn(ExperimentalForeignApi::class)
internal fun cgImage(image: GrayImage): CGImageRef = image.pixels.usePinned { pinned ->
    val space = CGColorSpaceCreateDeviceGray()
    val context = CGBitmapContextCreate(
        pinned.addressOf(0), image.width.toULong(), image.height.toULong(), 8u, image.width.toULong(), space, CGImageAlphaInfo.kCGImageAlphaNone.value,
    )
    CGColorSpaceRelease(space)
    checkNotNull(context) { "no gray bitmap" }
    try {
        checkNotNull(CGBitmapContextCreateImage(context)) { "no gray image" }
    } finally {
        CGContextRelease(context)
    }
}
