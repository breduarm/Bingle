package com.beam.bingle.feature.cards.importing.platform

import com.beam.bingle.feature.cards.importing.domain.Box
import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.domain.TextPiece

/** The platform's on-device text recognizer: ML Kit on Android, Vision on iOS (ADR-0006). */
internal interface TextRecognizer {
    /** Every word on [image], boxes in its pixels. Throws when the recognizer fails; a page with no text gives an empty list. */
    suspend fun read(image: GrayImage): List<TextPiece>
}
