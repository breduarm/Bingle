package com.beam.bingle.feature.cards.importing.platform
import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.domain.UnreadableSourceException

/**
 * What the user picked (spec 006 AC-4 to AC-6): photos, camera pages, or a PDF. Pages are made one at a time, so a long
 * PDF never sits in memory whole.
 */
internal interface ImportSource {
    val pageCount: Int

    /**
     * Page [index], from 0, upright (a photo's orientation applied), about 2,000 px on its long side. Throws
     * [UnreadableSourceException] when it can't be read (AC-9).
     */
    suspend fun page(index: Int): GrayImage

    /** Lets go of everything the source holds (AC-41). */
    fun close()
}

