package com.beam.bingle.feature.cards.importing.platform

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.domain.UnreadableSourceException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.math.roundToInt

/**
 * The sources an import reads on Android (spec 006 AC-4 to AC-6). Files are read through the [ContentResolver] where
 * the pickers point; nothing is copied to storage (AC-41).
 */
internal object AndroidImportSources {
    /**
     * A PDF the system file picker gave, opened now. Throws [UnreadableSourceException] when it is damaged,
     * password-protected, not a PDF, or has no page (AC-9).
     */
    suspend fun pdf(resolver: ContentResolver, uri: Uri, dispatchers: DispatcherProvider): ImportSource = withContext(dispatchers.io) {
        val file = try {
            resolver.openFileDescriptor(uri, "r")
        } catch (e: IOException) {
            throw UnreadableSourceException("the PDF can't be opened", e)
        } catch (e: SecurityException) {
            throw UnreadableSourceException("the PDF can't be opened", e)
        } ?: throw UnreadableSourceException("the PDF can't be opened")
        val renderer = try {
            PdfRenderer(file)
        } catch (e: IOException) {
            file.close()
            throw UnreadableSourceException("the PDF is damaged or password-protected", e)
        } catch (e: SecurityException) {
            file.close()
            throw UnreadableSourceException("the PDF is password-protected", e)
        }
        if (renderer.pageCount == 0) {
            renderer.close()
            file.close()
            throw UnreadableSourceException("the PDF has no page")
        }
        PdfSource(file, renderer, dispatchers)
    }

    /** Photos the system photo picker gave, in order, each turned upright by its EXIF orientation. */
    fun photos(resolver: ContentResolver, uris: List<Uri>, dispatchers: DispatcherProvider): ImportSource =
        PhotoSource(resolver, uris, dispatchers)

    /** Camera pages, in memory and upright. */
    fun bitmaps(bitmaps: List<Bitmap>, dispatchers: DispatcherProvider): ImportSource = BitmapSource(bitmaps, dispatchers)
}

private class PdfSource(
    private val file: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    private val dispatchers: DispatcherProvider,
) : ImportSource {
    // PdfRenderer renders one page at a time, is not thread safe, and can't close while a page is open.
    private val lock = Mutex()

    @Volatile
    private var closed = false
    private var released = false

    override val pageCount: Int = renderer.pageCount

    override suspend fun page(index: Int): GrayImage = withContext(dispatchers.io) {
        try {
            lock.withLock {
                if (closed) throw UnreadableSourceException("the PDF was closed")
                if (index !in 0 until renderer.pageCount) throw UnreadableSourceException("no page ${index + 1}")
                renderer.openPage(index).use { page -> render(page) }
            }
        } finally {
            releaseIfClosed()
        }
    }

    private fun render(page: PdfRenderer.Page): GrayImage {
        val scale = PAGE_LONG_SIDE.toFloat() / maxOf(page.width, page.height)
        val bitmap = Bitmap.createBitmap((page.width * scale).roundToInt(), (page.height * scale).roundToInt(), Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, Matrix().apply { setScale(scale, scale) }, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return grayImage(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    /** Closes now when no page is being rendered; otherwise the render closes it when it ends. */
    override fun close() {
        closed = true
        releaseIfClosed()
    }

    private fun releaseIfClosed() {
        if (!closed || !lock.tryLock()) return
        try {
            if (!released) {
                released = true
                renderer.close()
                file.close()
            }
        } finally {
            lock.unlock()
        }
    }
}

private class PhotoSource(
    private val resolver: ContentResolver,
    private val uris: List<Uri>,
    private val dispatchers: DispatcherProvider,
) : ImportSource {
    override val pageCount: Int = uris.size

    override suspend fun page(index: Int): GrayImage = withContext(dispatchers.io) {
        val bitmap = try {
            decode(uris[index])
        } catch (e: IOException) {
            throw UnreadableSourceException("photo ${index + 1} can't be read", e)
        } catch (e: SecurityException) {
            throw UnreadableSourceException("photo ${index + 1} can't be opened", e)
        } ?: throw UnreadableSourceException("photo ${index + 1} is not an image this device can show")
        try {
            grayImage(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    /** The photo, upright and at most [PAGE_LONG_SIDE] on its long side, or null when it isn't an image. */
    private fun decode(uri: Uri): Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        // ImageDecoder applies the EXIF orientation and reads HEIC.
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            val scale = pageScale(info.size.width, info.size.height)
            decoder.setTargetSize((info.size.width * scale).roundToInt(), (info.size.height * scale).roundToInt())
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        decodeBefore28(uri)
    }

    /** API 26 and 27: no HEIC (plan R5); the EXIF orientation is applied by hand. */
    private fun decodeBefore28(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= PAGE_LONG_SIDE) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val degrees = resolver.openInputStream(uri)?.use { stream ->
            when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        val scale = pageScale(decoded.width, decoded.height)
        if (degrees == 0f && scale == 1f) return decoded
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postRotate(degrees)
        }
        return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also { if (it !== decoded) decoded.recycle() }
    }

    override fun close() = Unit
}

private class BitmapSource(bitmaps: List<Bitmap>, private val dispatchers: DispatcherProvider) : ImportSource {
    override val pageCount: Int = bitmaps.size

    // Let go on close: the camera's pages are full size (plan R4).
    @Volatile private var bitmaps: List<Bitmap> = bitmaps

    override suspend fun page(index: Int): GrayImage = withContext(dispatchers.default) {
        val source = bitmaps.getOrNull(index) ?: throw UnreadableSourceException("closed")
        val scale = pageScale(source.width, source.height)
        if (scale == 1f) return@withContext grayImage(source)
        val scaled = Bitmap.createScaledBitmap(source, (source.width * scale).roundToInt(), (source.height * scale).roundToInt(), true)
        try {
            grayImage(scaled)
        } finally {
            scaled.recycle()
        }
    }

    override fun close() {
        bitmaps = emptyList()
    }
}
