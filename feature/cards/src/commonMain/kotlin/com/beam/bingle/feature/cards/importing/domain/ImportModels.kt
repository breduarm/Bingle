package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.WinPattern

/** A rectangle on a page, in the page image's pixels, origin top left. */
internal data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}

/** What import points out on a Cell (spec 006 AC-18, AC-22). */
internal enum class ReadFlag {
    /** A number read with low confidence: kept, to compare with the paper. */
    CHECK,

    /** Print that could not be read as a number: the Cell has no number, and is never treated as blank. */
    UNREADABLE,

    /** Blank on the paper, on a regular Card. */
    MISSING,
}

/**
 * One Cell as the parser read it: a number ([ReadFlag.CHECK] when unsure), the FREE center, a blank ([Cell.Empty], no
 * flag: the kind decides what it becomes), or unreadable print ([Cell.Empty] with [ReadFlag.UNREADABLE]).
 */
internal data class ReadCell(val cell: Cell, val flag: ReadFlag? = null)

/** One 5×5 Card found on a page (AC-14), row-major as [CardLayout]. */
internal data class ParsedCard(val cells: List<ReadCell>, val serial: String?, val page: Int, val bounds: Box) {
    init {
        require(cells.size == CardLayout.CELL_COUNT) { "a card has ${CardLayout.CELL_COUNT} cells" }
    }
}

/**
 * A Card of an import, as reviewed (AC-25). Never stored until "Save all".
 *
 * @property key its place in the import, stable while the user edits, moves or removes Cards.
 * @property flags by Cell index: [ReadFlag.CHECK] on numbers, [ReadFlag.UNREADABLE] and [ReadFlag.MISSING] on
 *   [Cell.Missing] Cells of a regular Card.
 * @property luckyPattern a lucky Card's lucky Pattern: from the library, or one this import will make; null on a regular
 *   Card, and on a lucky Card whose shape has none yet.
 * @property label the printed serial, or null (AC-17).
 * @property page the page or photo it was found on, from 1; [bounds] is where on it (AC-25a).
 */
internal data class ImportedCard(
    val key: Int,
    val layout: CardLayout,
    val flags: Map<Int, ReadFlag>,
    val kind: CardKind,
    val luckyPattern: WinPattern?,
    val label: String?,
    val page: Int,
    val bounds: Box,
)

/** Why a Card of an import is flagged as a duplicate (AC-26, AC-27). */
internal enum class Duplicate { IN_GAME, IN_IMPORT }

/** The totals at the top of the review screen (AC-25) and in the message after "Save all" (AC-39). */
internal data class ImportSummary(val regular: Int, val lucky: Int, val toCheck: Int, val incomplete: Int)
