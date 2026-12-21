package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.model.Cell
import kotlin.math.max
import kotlin.math.min

/**
 * Joins the Cards found by several reads of one page (spec 006 AC-18): the page as it is and cleaned of watermarks and
 * shading, each read on its own. Recognizers miss different numbers on different reads, so a vote per Cell is right more
 * often than any one read, and tells which Cells to check.
 */
internal object ReadMerge {
    /** Two Cards whose bounds overlap this much are one Card. */
    private const val SAME_CARD = 0.5f
    private const val THREE_READS = 3

    /**
     * One Card for each place a Card was found by at least [minReads] of the [reads], in page order.
     *
     * A Cell takes the number most reads agree on; on a tie, the one with more digits. It is flagged to check unless at
     * least two reads agree on it, one of them read it without doubt, and no read saw another number there; a number
     * only one read saw is kept, to check. A Cell no read put a number in is blank, or couldn't be read when at least
     * half the reads said so: one read's smudge does not make a lucky Card regular.
     */
    fun merge(reads: List<List<ParsedCard>>, minReads: Int = if (reads.size > 2) 2 else 1): List<ParsedCard> {
        // A group holds at most one Card of each read, so a read can't agree with itself.
        val groups = mutableListOf<MutableMap<Int, ParsedCard>>()
        reads.forEachIndexed { read, cards ->
            cards.forEach { card ->
                val group = groups.firstOrNull { group ->
                    read !in group && overlap(group.values.first().bounds, card.bounds) > SAME_CARD
                }
                if (group != null) group[read] = card else groups += mutableMapOf(read to card)
            }
        }
        return groups
            .filter { it.size >= minReads }
            .map { group -> join(group.values.toList()) }
            .let { cards -> SheetOrder.order(cards) }
    }

    private fun join(group: List<ParsedCard>): ParsedCard {
        val cells = (0 until group.first().cells.size).map { index -> vote(group.map { it.cells[index] }) }
        val serial = group.mapNotNull { it.serial }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
        val bounds = group.maxBy { card -> card.cells.count { it.cell is Cell.Number } }.bounds
        return ParsedCard(cells, serial, group.first().page, bounds)
    }

    private fun vote(cells: List<ReadCell>): ReadCell {
        if (cells.size == 1) return cells.single()
        if (cells.any { it.cell == Cell.Free }) return ReadCell(Cell.Free)
        val numbers = cells.mapNotNull { it.cell as? Cell.Number }
        if (numbers.isEmpty()) {
            val unreadable = cells.count { it.flag == ReadFlag.UNREADABLE } * 2 >= cells.size
            return if (unreadable) ReadCell(Cell.Empty, ReadFlag.UNREADABLE) else ReadCell(Cell.Empty)
        }
        val counts = numbers.groupingBy { it }.eachCount()
        val votes = counts.values.max()
        // On a tie, a recognizer drops a digit far more often than it adds one: "5" and "15" is more likely 15.
        val winner = counts.filterValues { it == votes }.keys.maxBy { it.value.toString().length }
        // Reads of near-alike images can agree on the same guess, so two reads make a number sure only if one read it
        // clean. Three of three is trusted as is: ML Kit flags every number it splits out of a row it glued into one
        // word, so without it half the right Cells were "to check"; no wrong Cell on the samples passed three reads
        // (ADR-0006, 2026-12-21).
        val sure = counts.size == 1 &&
            (votes >= THREE_READS || votes >= 2 && cells.any { it.cell == winner && it.flag == null })
        return ReadCell(winner, ReadFlag.CHECK.takeUnless { sure })
    }

    /** How much of the smaller box the two boxes share. */
    private fun overlap(a: Box, b: Box): Float {
        val width = min(a.right, b.right) - max(a.left, b.left)
        val height = min(a.bottom, b.bottom) - max(a.top, b.top)
        if (width <= 0 || height <= 0) return 0f
        return width * height / min(a.width * a.height, b.width * b.height)
    }
}
