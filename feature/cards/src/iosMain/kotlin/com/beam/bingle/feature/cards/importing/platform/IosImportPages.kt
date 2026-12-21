package com.beam.bingle.feature.cards.importing.platform

import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.presentation.ImportImage
import com.beam.bingle.feature.cards.importing.presentation.ImportPages
import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreGraphics.CGImageRelease
import platform.Foundation.NSURL
import platform.UIKit.UIImage

/** What an iOS screen gives `ImportViewModel` (spec 006 AC-4 to AC-6). Nothing is copied to storage (AC-41). */
object IosImportPages {
    /** The PDF `.fileImporter` gave (AC-6); hold its security-scoped access until reading ends. */
    fun pdf(url: NSURL): ImportPages = ImportPages { IosImportSources.pdf(url, it) }

    /** Image files, in the order chosen (AC-5). */
    fun photoFiles(urls: List<NSURL>): ImportPages = ImportPages { IosImportSources.imageFiles(urls, it) }

    /** Images in memory, the camera's pages or loaded photos, in order (AC-4, AC-5); each drawn upright. */
    fun images(images: List<UIImage>): ImportPages = ImportPages { IosImportSources.images(images, it) }

    /**
     * A Card's region of its page (AC-25a) as an image to show, made in Kotlin so Swift never copies the pixels one by
     * one. Kept in memory only (AC-41).
     */
    @OptIn(ExperimentalForeignApi::class)
    fun uiImage(image: ImportImage): UIImage {
        val cg = cgImage(GrayImage(image.width, image.height, image.pixels))
        try {
            return UIImage.imageWithCGImage(cg)
        } finally {
            CGImageRelease(cg)
        }
    }
}
