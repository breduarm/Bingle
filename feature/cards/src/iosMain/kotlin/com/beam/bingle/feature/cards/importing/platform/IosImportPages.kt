package com.beam.bingle.feature.cards.importing.platform

import com.beam.bingle.feature.cards.importing.presentation.ImportPages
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
}
