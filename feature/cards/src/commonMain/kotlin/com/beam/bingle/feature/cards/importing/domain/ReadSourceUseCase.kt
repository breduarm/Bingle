package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.feature.cards.importing.platform.ImportSource
import com.beam.bingle.feature.cards.importing.platform.TextRecognizer
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** How far reading has got (AC-10): [pagesRead] of [pageCount], with [cardsFound] Cards so far. */
internal data class ReadProgress(val pagesRead: Int, val pageCount: Int, val cardsFound: Int)

/**
 * The Cards found on one page (from 1), and the quarter turns clockwise it was read at: 0 unless it gave no Card upright
 * (AC-19). Their bounds are in the turned page's pixels.
 *
 * @property preview the turned page at most [PREVIEW_LONG_SIDE] px long, to show where each Card was found (AC-25a,
 *   plan R4); [previewScale] is its size over the page's.
 */
internal data class PageCards(
    val page: Int,
    val quarterTurns: Int,
    val cards: List<ParsedCard>,
    val preview: GrayImage,
    val previewScale: Float,
)

/** The long side of a page kept for review (plan R4). */
internal const val PREVIEW_LONG_SIDE = 1200

/**
 * Reads every page of a source, in order (AC-4 to AC-6, AC-14): each page three ways ([PageRead]), merged. A page that
 * gives no Card is read again turned a quarter turn at a time (AC-19). Progress is reported after each page (AC-10).
 * Cancelling the coroutine stops it between reads.
 *
 * Throws what the source and the recognizer throw: [com.beam.bingle.feature.cards.importing.platform.UnreadableSourceException]
 * when a page can't be read, or when the source has no page (AC-9).
 */
internal class ReadSourceUseCase(private val recognizer: TextRecognizer, private val dispatchers: DispatcherProvider) {
    suspend operator fun invoke(source: ImportSource, onProgress: (ReadProgress) -> Unit = {}): List<PageCards> {
        if (source.pageCount == 0) throw UnreadableSourceException("nothing to read")
        val pages = mutableListOf<PageCards>()
        onProgress(ReadProgress(0, source.pageCount, 0))
        for (index in 0 until source.pageCount) {
            val image = source.page(index)
            pages += withContext(dispatchers.default) { read(image, index + 1) }
            onProgress(ReadProgress(index + 1, source.pageCount, pages.sumOf { it.cards.size }))
        }
        return pages
    }

    /** One page, turned until it gives Cards (AC-19); the cleaning and parsing are heavy, so not on the caller's thread. */
    private suspend fun read(image: GrayImage, page: Int): PageCards {
        for (turns in 0 until QUARTER_TURNS) {
            val turned = image.rotated(turns)
            val reads = PageRead.entries.map { variant ->
                currentCoroutineContext().ensureActive()
                recognizer.read(variant.of(turned))
            }
            val cards = PageReading.cards(reads, page)
            if (cards.isNotEmpty()) return pageCards(page, turns, cards, turned)
        }
        return pageCards(page, 0, emptyList(), image)
    }

    private fun pageCards(page: Int, turns: Int, cards: List<ParsedCard>, image: GrayImage): PageCards {
        val preview = image.scaledToFit(PREVIEW_LONG_SIDE)
        return PageCards(page, turns, cards, preview, preview.width.toFloat() / image.width)
    }

    private companion object {
        const val QUARTER_TURNS = 4
    }
}
