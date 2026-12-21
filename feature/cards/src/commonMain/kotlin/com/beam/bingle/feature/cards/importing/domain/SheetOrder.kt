package com.beam.bingle.feature.cards.importing.domain

/** The order Cards are listed in (spec 006 AC-14): as read on a sheet. */
internal object SheetOrder {
    /** Top-to-bottom rows of Cards, each row left to right; Cards side by side may sit a little higher or lower. */
    fun order(cards: List<ParsedCard>): List<ParsedCard> {
        val sorted = cards.sortedBy { it.bounds.top }
        val rows = mutableListOf<MutableList<ParsedCard>>()
        for (card in sorted) {
            val row = rows.lastOrNull()
            if (row != null && card.bounds.top < row.first().bounds.top + row.first().bounds.height / 2) row += card else rows += mutableListOf(card)
        }
        return rows.flatMap { row -> row.sortedBy { it.bounds.left } }
    }
}
