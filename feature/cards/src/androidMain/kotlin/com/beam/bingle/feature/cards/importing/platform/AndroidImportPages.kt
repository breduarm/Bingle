package com.beam.bingle.feature.cards.importing.platform

import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import com.beam.bingle.feature.cards.importing.presentation.ImportPages

/**
 * What an Android screen gives `ImportViewModel` (spec 006 AC-4 to AC-6). Files are read in place through the
 * [ContentResolver]; nothing is copied (AC-41).
 */
object AndroidImportPages {
    /** The PDF the file picker gave (AC-6). */
    fun pdf(resolver: ContentResolver, uri: Uri): ImportPages = ImportPages { AndroidImportSources.pdf(resolver, uri, it) }

    /** The photos the photo picker gave, in the order chosen (AC-5). */
    fun photos(resolver: ContentResolver, uris: List<Uri>): ImportPages =
        ImportPages { AndroidImportSources.photos(resolver, uris, it) }

    /** The camera's pages, in memory and upright, in the order taken (AC-4). */
    fun camera(pages: List<Bitmap>): ImportPages = ImportPages { AndroidImportSources.bitmaps(pages, it) }
}
