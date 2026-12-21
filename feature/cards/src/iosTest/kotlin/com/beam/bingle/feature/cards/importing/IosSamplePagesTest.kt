package com.beam.bingle.feature.cards.importing

import com.beam.bingle.core.common.DefaultDispatcherProvider
import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.domain.PageRead
import com.beam.bingle.feature.cards.importing.platform.ImportSource
import com.beam.bingle.feature.cards.importing.platform.IosImportSources
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.create
import platform.Foundation.writeToFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * The iOS side of reading the samples: PDFKit and ImageIO make every page, upright and about 2,000 px long, and the
 * shared cleaning makes its reads. Each read is written to [Samples.PAGES] as a PGM image, which
 * `feature/cards/tools/record-vision-fixtures.swift` gives to Vision on a Mac (Vision returns no text in the iOS
 * simulator), so the fixtures are what the app gives Vision.
 */
class IosSamplePagesTest {
    @Test
    fun `every sample page is made upright and its reads are written`() = runTest(timeout = 5.minutes) {
        Samples.all.forEach { sample ->
            val source = sourceOf(sample)
            try {
                assertEquals(Samples.pageCounts.getValue(sample), source.pageCount, "$sample pages")
                for (index in 0 until source.pageCount) {
                    val page = source.page(index)
                    assertTrue(maxOf(page.width, page.height) in 1900..2000, "$sample page ${index + 1} is ${page.width}x${page.height}")
                    // Upright: the samples are portrait.
                    assertTrue(page.height > page.width, "$sample page ${index + 1} is not upright")
                    assertTrue(page.pixels.count { (it.toInt() and 0xFF) < 60 } > page.pixels.size / 100, "$sample page ${index + 1} is blank")
                    PageRead.entries.forEach { read -> write("$sample/${Samples.pageName(index + 1, read)}.pgm", read.of(page)) }
                }
            } finally {
                source.close()
            }
        }
    }

    private suspend fun sourceOf(sample: String): ImportSource {
        val dir = "$REPO_ROOT/${Samples.DOCS}/$sample"
        return when {
            sample.startsWith("pdfs/") -> IosImportSources.pdf(NSURL.fileURLWithPath("$dir/card.pdf"), DefaultDispatcherProvider)
            else -> IosImportSources.imageFiles(listOf(NSURL.fileURLWithPath("$dir/card.heic")), DefaultDispatcherProvider)
        }
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun write(path: String, image: GrayImage) {
        val file = "$REPO_ROOT/${Samples.PAGES}/$path"
        NSFileManager.defaultManager.createDirectoryAtPath(file.substringBeforeLast('/'), withIntermediateDirectories = true, attributes = null, error = null)
        val bytes = "P5\n${image.width} ${image.height}\n255\n".encodeToByteArray() + image.pixels
        val data = bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
        data.writeToFile(file, atomically = true)
    }
}
