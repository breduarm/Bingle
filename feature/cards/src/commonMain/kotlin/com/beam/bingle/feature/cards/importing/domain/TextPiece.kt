package com.beam.bingle.feature.cards.importing.domain

/**
 * One word the platform's text recognizer read on a page (ADR-0006): whitespace never inside it, so a row of numbers
 * read as one line comes as one piece per number.
 *
 * @property box where it is on the page, in the page image's pixels, origin top left.
 * @property confidence 0 to 1 when the recognizer gives one, else null.
 */
internal data class TextPiece(val text: String, val box: Box, val confidence: Float?)
