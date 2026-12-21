package com.beam.bingle.feature.cards.importing.platform

import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.domain.UnreadableSourceException
import kotlinx.cinterop.DoubleVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.useContents
import kotlinx.cinterop.value
import kotlinx.coroutines.withContext
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionarySetValue
import platform.CoreFoundation.CFNumberCreate
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFURLRef
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFNumberDoubleType
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.CoreGraphics.CGContextFillRect
import platform.CoreGraphics.CGContextScaleCTM
import platform.CoreGraphics.CGContextSetGrayFillColor
import platform.CoreGraphics.CGImageRef
import platform.CoreGraphics.CGImageRelease
import platform.CoreGraphics.CGRectMake
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSURL
import platform.ImageIO.CGImageSourceCreateThumbnailAtIndex
import platform.ImageIO.CGImageSourceCreateWithURL
import platform.ImageIO.CGImageSourceGetCount
import platform.ImageIO.kCGImageSourceCreateThumbnailFromImageAlways
import platform.ImageIO.kCGImageSourceCreateThumbnailWithTransform
import platform.ImageIO.kCGImageSourceThumbnailMaxPixelSize
import platform.PDFKit.PDFDocument
import platform.PDFKit.kPDFDisplayBoxMediaBox
import platform.UIKit.UIImage

/**
 * The sources an import reads on iOS (spec 006 AC-4 to AC-6). Built from what the app's pickers and camera give; nothing
 * is copied to storage (AC-41).
 */
internal object IosImportSources {
    /**
     * A PDF file, opened now; the caller holds its security-scoped access while it is read. Throws
     * [UnreadableSourceException] when it is damaged, password-protected, not a PDF, or has no page (AC-9).
     */
    internal suspend fun pdf(url: NSURL, dispatchers: DispatcherProvider): ImportSource = withContext(dispatchers.io) {
        val document = PDFDocument(uRL = url) ?: throw UnreadableSourceException("the PDF can't be opened")
        if (document.isLocked()) throw UnreadableSourceException("the PDF is password-protected")
        if (document.pageCount == 0uL) throw UnreadableSourceException("the PDF has no page")
        PdfSource(document, dispatchers)
    }

    /** Image files (photos), in order, each turned upright by its orientation. */
    internal fun imageFiles(urls: List<NSURL>, dispatchers: DispatcherProvider): ImportSource = ImageFilesSource(urls, dispatchers)

    /** Images already in memory (camera pages, loaded photos), in order, each drawn upright by its orientation. */
    internal fun images(images: List<UIImage>, dispatchers: DispatcherProvider): ImportSource = ImagesSource(images, dispatchers)
}

@OptIn(ExperimentalForeignApi::class)
private class PdfSource(document: PDFDocument, private val dispatchers: DispatcherProvider) : ImportSource {
    private var document: PDFDocument? = document
    override val pageCount: Int = document.pageCount.toInt()

    override suspend fun page(index: Int): GrayImage = withContext(dispatchers.io) {
        val doc = document ?: throw UnreadableSourceException("the PDF was closed")
        val page = doc.pageAtIndex(index.toULong()) ?: throw UnreadableSourceException("no page ${index + 1}")
        val (pageWidth, pageHeight) = page.boundsForBox(kPDFDisplayBoxMediaBox).useContents { size.width to size.height }
        if (pageWidth <= 0 || pageHeight <= 0) throw UnreadableSourceException("page ${index + 1} is empty")
        val scale = PAGE_LONG_SIDE / maxOf(pageWidth, pageHeight)
        val w = (pageWidth * scale).toInt()
        val h = (pageHeight * scale).toInt()
        grayImage(w, h) { context ->
            CGContextSetGrayFillColor(context, 1.0, 1.0)
            CGContextFillRect(context, CGRectMake(0.0, 0.0, w.toDouble(), h.toDouble()))
            CGContextScaleCTM(context, scale, scale)
            page.drawWithBox(kPDFDisplayBoxMediaBox, toContext = context)
        }
    }

    override fun close() {
        document = null
    }
}

@OptIn(ExperimentalForeignApi::class)
private class ImageFilesSource(private val urls: List<NSURL>, private val dispatchers: DispatcherProvider) : ImportSource {
    override val pageCount: Int = urls.size

    override suspend fun page(index: Int): GrayImage = withContext(dispatchers.io) {
        val image = upright(urls[index]) ?: throw UnreadableSourceException("photo ${index + 1} can't be read")
        try {
            grayImage(image)
        } finally {
            CGImageRelease(image)
        }
    }

    override fun close() = Unit
}

private class ImagesSource(images: List<UIImage>, private val dispatchers: DispatcherProvider) : ImportSource {
    override val pageCount: Int = images.size

    // Let go on close: the camera's pages are full size (plan R4).
    private var images: List<UIImage> = images

    override suspend fun page(index: Int): GrayImage = withContext(dispatchers.default) {
        val image = images.getOrNull(index) ?: throw UnreadableSourceException("closed")
        grayImage(image) ?: throw UnreadableSourceException("image ${index + 1} has no pixels")
    }

    override fun close() {
        images = emptyList()
    }
}

/** The image at [url], turned upright by its EXIF orientation, at most [PAGE_LONG_SIDE] on its long side. */
@OptIn(ExperimentalForeignApi::class)
private fun upright(url: NSURL): CGImageRef? {
    val cfUrl = CFBridgingRetain(url)
    val source = try {
        CGImageSourceCreateWithURL(cfUrl as CFURLRef?, null)
    } finally {
        CFRelease(cfUrl)
    } ?: return null
    try {
        if (CGImageSourceGetCount(source) == 0uL) return null
        val options = CFDictionaryCreateMutable(null, 3, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        val maxSize = memScoped {
            val value = alloc<DoubleVar>().apply { this.value = PAGE_LONG_SIDE }
            CFNumberCreate(null, kCFNumberDoubleType, value.ptr)
        }
        CFDictionarySetValue(options, kCGImageSourceCreateThumbnailFromImageAlways, kCFBooleanTrue)
        CFDictionarySetValue(options, kCGImageSourceCreateThumbnailWithTransform, kCFBooleanTrue)
        CFDictionarySetValue(options, kCGImageSourceThumbnailMaxPixelSize, maxSize)
        val image = CGImageSourceCreateThumbnailAtIndex(source, 0u, options)
        CFRelease(maxSize)
        CFRelease(options)
        return image
    } finally {
        CFRelease(source)
    }
}
