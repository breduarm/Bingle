package com.beam.bingle.feature.cards.importing.domain


/** The three reads of every page (ADR-0006): the page as it is, then cleaned of everything but its darkest ink two ways. */
internal enum class PageRead {
    AS_IS,
    INK,
    INK_BY_REGION,
    ;

    fun of(page: GrayImage): GrayImage = when (this) {
        AS_IS -> page
        INK -> InkFilter.fixed(page)
        INK_BY_REGION -> InkFilter.byRegion(page)
    }
}

internal object PageReading {
    /** The Cards on page [page] (from 1), from what each of its reads recognized, in [PageRead] order. */
    fun cards(reads: List<List<TextPiece>>, page: Int): List<ParsedCard> =
        ReadMerge.merge(reads.map { pieces -> SheetParser.parse(pieces, page) })
}
