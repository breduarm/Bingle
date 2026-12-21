package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.Column
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Rebuilds every 5×5 Card on a page from the words a text recognizer read (spec 006 AC-14 to AC-18). Pure.
 *
 * Card numbers are the tallest digits on a sheet, so pieces of about their height are kept and the rest (headers, prices,
 * dates, phone numbers, footers, small artwork) is dropped. The kept numbers are grouped into columns and rows by where
 * they are. A column is named B, I, N, G or O by the range most of its numbers fall in, so a run of B to O columns is one
 * Card across; rows a big gap apart belong to different Cards down. A column or row a lucky Card leaves blank is placed by
 * the spacing of the others, by the Cards beside it, or by the "FECHA" printed in its FREE center. Each number then goes to
 * the nearest cell of its Card's lattice.
 */
internal object SheetParser {
    /** A piece this much shorter or taller than the card numbers is not one. */
    private const val MIN_HEIGHT = 0.7f
    private const val MAX_HEIGHT = 1.6f

    /** Merged and slanted words are read taller than one number. */
    private const val MAX_PRINT_HEIGHT = 2.2f

    private const val MAX_NUMBER_DIGITS = 2

    /** Two centers closer than this, in number heights, are in the same column or row. */
    private const val SAME_LINE = 0.6f

    /** How far from a cell's center a piece may be and still be in it, in cell pitches. */
    private const val IN_CELL = 0.45f

    /** Below this confidence a number is kept but flagged to check (AC-18). */
    private const val CHECK_BELOW = 0.6f

    /** Rows more than this many pitches apart belong to different Cards. */
    private const val CARD_GAP = 1.6f

    /** "FECHA" printed in a FREE center is at most this many number heights tall. */
    private const val MAX_FECHA_HEIGHT = 0.45f

    /** How far from its column a number split out of a word may be, in pitches: the digits' places are estimates. */
    private const val SPLIT_REACH = 0.75f

    /** A column pitch is between these many number heights. */
    private const val MIN_PITCH = 1.1f
    private const val MAX_PITCH = 3.5f

    private const val MIN_NUMBERS_PER_CARD = 3

    /** With fewer whole-word numbers than this on a page, the card-number height comes from every number. */
    private const val MIN_WHOLE_NUMBERS = 8
    private const val MIN_COLUMNS_PER_CARD = 3
    private const val SERIAL_DIGITS = 6
    private const val SIDE = CardLayout.SIZE_PER_SIDE
    private const val CENTER_ROW = 2

    fun parse(pieces: List<TextPiece>, page: Int): List<ParsedCard> {
        val numbers = pieces.flatMap { Number.allOf(it) }
        // Merged words have tall boxes: the height comes from whole-word numbers when there are enough.
        val whole = numbers.filter { it.fit == Fit.WHOLE }
        val height = cardNumberHeight(whole.takeIf { it.size >= MIN_WHOLE_NUMBERS } ?: numbers) ?: return emptyList()
        val singles = numbers.filter { it.box.height in height * MIN_HEIGHT..height * MAX_HEIGHT }
        // Print in a cell: words of card-number size with a digit, however they were split or merged.
        val print = pieces.filter { piece -> piece.box.height in height * MIN_HEIGHT..height * MAX_PRINT_HEIGHT && piece.text.any { it.isDigit() } }
        // Where across a number is, is only known well for a whole word or a run set apart by marks.
        val placed = singles.filter { it.fit != Fit.PAIR }
        val pitch = columnPitch(placed, height) ?: return emptyList()
        // "FECHA" in a FREE center is small print; the header's "FECHA:" is not.
        val fechas = pieces.filter { it.text.trim().uppercase().startsWith("FECHA") && it.box.height < height * MAX_FECHA_HEIGHT }
        val lattices = columnStarts(placed, pitch).flatMap { start -> latticesDown(start, pitch, singles, height, fechas) }
        val cards = lattices.mapNotNull { lattice -> read(lattice, print, pieces, page) }
        return SheetOrder.order(cards)
    }

    private fun read(lattice: Lattice, print: List<TextPiece>, pieces: List<TextPiece>, page: Int): ParsedCard? {
        val reads = mutableMapOf<Int, MutableList<Read>>()
        print.forEach { piece -> lattice.readsOf(piece).forEach { (cell, read) -> reads.getOrPut(cell) { mutableListOf() } += read } }
        val cells = (0 until CardLayout.CELL_COUNT).map { index ->
            if (index == CardLayout.CENTER) ReadCell(Cell.Free) else decide(reads[index].orEmpty(), Column.of(index).range)
        }
        if (cells.count { it.cell is Cell.Number } < MIN_NUMBERS_PER_CARD) return null
        return ParsedCard(cells, serialAbove(lattice, pieces), page, lattice.bounds)
    }

    /**
     * A Cell from what was read in it. A clean number in its column's range is kept, flagged to check when read with low
     * confidence or when another number was read there too (AC-18). Digits split from a merged or dirty word are kept only
     * when exactly one number of the column's range can be made of them, and always to check. Anything else read there
     * couldn't be read; nothing read is a blank Cell.
     */
    private fun decide(reads: List<Read>, range: IntRange): ReadCell {
        val clean = reads.filter { it.clean }.mapNotNull { read -> read.digits.toInt().takeIf { it in range }?.let { it to read } }
        if (clean.isNotEmpty()) {
            val values = clean.map { it.first }.distinct()
            val (value, read) = clean.first()
            val doubt = values.size > 1 || (read.confidence ?: 1f) < CHECK_BELOW || reads.any { !it.clean && it.digits != read.digits }
            return ReadCell(Cell.Number(value), ReadFlag.CHECK.takeIf { doubt })
        }
        if (reads.isEmpty()) return ReadCell(Cell.Empty)
        val made = reads.flatMap { numbersIn(it.digits, range) }.distinct()
        return if (made.size == 1) ReadCell(Cell.Number(made.single()), ReadFlag.CHECK) else ReadCell(Cell.Empty, ReadFlag.UNREADABLE)
    }

    /** The numbers of [range] that [digits] read in one cell can be: all of them, or one or two digits in a row of them. */
    private fun numbersIn(digits: String, range: IntRange): List<Int> {
        if (digits.length <= MAX_NUMBER_DIGITS) return listOfNotNull(digits.toInt().takeIf { it in range })
        val made = (0 until digits.length).flatMap { from -> (1..MAX_NUMBER_DIGITS).mapNotNull { n -> digits.drop(from).take(n).takeIf { it.length == n } } }
        return made.filter { !it.startsWith('0') }.map { it.toInt() }.filter { it in range }.distinct()
    }

    /** The printed serial: a word of 6 or more digits just above the Card ("TABLA # 0158077", AC-17). */
    private fun serialAbove(lattice: Lattice, pieces: List<TextPiece>): String? {
        val top = lattice.bounds.top
        return pieces
            .map { it to it.text.filter { c -> c.isDigit() } }
            .filter { (piece, digits) ->
                digits.length >= SERIAL_DIGITS && digits.length == piece.text.trim().trimStart('#').length &&
                    piece.box.centerY < top && piece.box.centerY > top - 2 * lattice.rowPitch &&
                    piece.box.centerX > lattice.bounds.left - lattice.columnPitch && piece.box.centerX < lattice.bounds.right
            }
            .minByOrNull { (piece, _) -> top - piece.box.centerY }
            ?.second
    }

    /**
     * The distance between two columns of a Card. A number names its column by its range (1 to 15 is B, and so on), so two
     * numbers side by side on a row, k columns apart, are k pitches apart: the median of those, within a plausible range
     * of the number height, so numbers of two Cards side by side don't count.
     */
    private fun columnPitch(numbers: List<Number>, height: Float): Float? {
        val steps = mutableListOf<Float>()
        for (a in numbers) {
            for (b in numbers) {
                val columns = b.column.ordinal - a.column.ordinal
                if (columns <= 0 || abs(a.box.centerY - b.box.centerY) > height / 2) continue
                val step = (b.box.centerX - a.box.centerX) / columns
                if (step in height * MIN_PITCH..height * MAX_PITCH) steps += step
            }
        }
        return steps.median()
    }

    /**
     * Where each Card's B column is across the page: each number puts it [pitch] times its column's place to its left, and
     * where enough numbers of three columns or more agree, a Card's columns start, left to right.
     */
    private fun columnStarts(numbers: List<Number>, pitch: Float): List<Float> =
        cluster(numbers, pitch * IN_CELL) { it.box.centerX - it.column.ordinal * pitch }
            .filter { votes -> votes.size >= MIN_NUMBERS_PER_CARD && votes.map { it.column }.distinct().size >= MIN_COLUMNS_PER_CARD }
            .map { votes -> votes.map { it.box.centerX - it.column.ordinal * pitch }.median() ?: 0f }

    /** The Cards whose B column is at [start], top to bottom, each as a 5×5 lattice of cell centers. */
    private fun latticesDown(start: Float, columnPitch: Float, numbers: List<Number>, height: Float, fechas: List<TextPiece>): List<Lattice> {
        val xs = (0 until SIDE).map { start + it * columnPitch }
        val inGroup = numbers.filter { abs(it.box.centerX - nearest(xs, it.box.centerX)) < IN_CELL * columnPitch }
        val rowGroups = cluster(inGroup, height * SAME_LINE) { it.box.centerY }
        val rows = rowGroups.map { row -> row.map { it.box.centerY }.average().toFloat() }
        val countOf = rows.zip(rowGroups.map { it.size }).toMap()
        if (rows.isEmpty()) return emptyList()
        val rowPitch = rows.zipWithNext().map { (a, b) -> b - a }
            .map { gap -> gap / maxOf(1, (gap / columnPitch).roundToInt()) }
            .filter { it < CARD_GAP * columnPitch }
            .median() ?: columnPitch
        val centerX = xs[CENTER_ROW]
        val centers = fechas
            .filter { abs(it.box.centerX - centerX) < IN_CELL * columnPitch }
            .map { it.box.centerY + FECHA_TO_CENTER * rowPitch }
            .sorted()
            .fold(mutableListOf<Float>()) { kept, y -> kept.apply { if (isEmpty() || y - last() > SIDE * rowPitch / 2) add(y) } }
        // A Card with "FECHA" in its center is placed by it; its rows are the ones within its five.
        val anchored = centers.map { center -> center to rows.filter { abs(it - center) < (CENTER_ROW + IN_CELL) * rowPitch } }
            .filter { (_, own) -> own.isNotEmpty() }
        val placed = anchored.map { (center, own) -> snap(center - CENTER_ROW * rowPitch, own, rowPitch) }
        val left = rows.filter { row -> anchored.none { (_, own) -> row in own } }
        // A stray row (a number in the header art, say) is not a Card: a Card has a few numbers of its own.
        val unplaced = bands(left, rowPitch) { countOf.getValue(it) }
            .map { band -> band.sumOf { countOf.getValue(it) } to band }
            .filter { (count, _) -> count >= MIN_NUMBERS_PER_CARD }
            .sortedByDescending { (count, _) -> count }
            .map { (_, band) -> snap(band.first(), band, rowPitch) }
        // Cards placed by "FECHA" first, then the fullest: a Card overlapping one already kept is a misplaced one.
        val tops = (placed + unplaced).fold(mutableListOf<Float>()) { kept, top ->
            kept.apply { if (none { abs(it - top) < (SIDE - IN_CELL) * rowPitch }) add(top) }
        }
        return tops.sorted().map { top -> Lattice(xs, (0 until SIDE).map { top + it * rowPitch }, columnPitch, rowPitch) }
    }

    /**
     * Rows of Cards without "FECHA", top to bottom. Rows a whole number of row pitches apart, and at most four pitches,
     * form a run; a gap that isn't whole (the space between two Cards) ends it. A run of more than five rows (a stray row
     * of numbers in the header art above a Card, say) is cut into the five-row windows that hold the most numbers
     * ([countOf] gives a row's), so a stray row never pushes a Card's rows down. A Card's first row read is its row 1.
     */
    private fun bands(rows: List<Float>, pitch: Float, countOf: (Float) -> Int): List<List<Float>> {
        val runs = mutableListOf<MutableList<Float>>()
        for (row in rows) {
            val run = runs.lastOrNull()
            val steps = run?.let { (row - it.last()) / pitch }
            val whole = steps != null && abs(steps - steps.roundToInt()) < OFF_PITCH && steps.roundToInt() < SIDE
            if (run != null && whole) run += row else runs += mutableListOf(row)
        }
        return runs.flatMap { run -> windows(run, pitch, countOf) }
    }

    /** [run] cut into Cards of five rows at most, the fullest window first. */
    private fun windows(run: List<Float>, pitch: Float, countOf: (Float) -> Int): List<List<Float>> {
        val left = run.toMutableList()
        val cards = mutableListOf<List<Float>>()
        while (left.isNotEmpty()) {
            val best = left.map { first -> left.filter { it >= first && it - first < (SIDE - 1 + IN_CELL) * pitch } }
                .maxBy { window -> window.sumOf(countOf) }
            cards += best
            left.removeAll(best)
        }
        return cards.sortedBy { it.first() }
    }

    /** [top] moved so the [rows] read sit on whole row pitches from it. */
    private fun snap(top: Float, rows: List<Float>, pitch: Float): Float {
        val offset = rows.map { it - (top + ((it - top) / pitch).roundToInt() * pitch) }.average().toFloat()
        return top + offset
    }

    /** How far from a whole number of row pitches two rows of one Card may be. */
    private const val OFF_PITCH = 0.25f

    /** "FECHA" sits in the top half of the center cell, about this many row pitches above its middle. */
    private const val FECHA_TO_CENTER = 0.25f

    /**
     * The height of the card numbers: the height whose band ([MIN_HEIGHT] to [MAX_HEIGHT] of it) holds the most number
     * area, count times height, and then the median of the heights in it. Card numbers are the tallest print in number;
     * small print (a table of numbers in a header, dates) can be more but is much smaller.
     */
    private fun cardNumberHeight(numbers: List<Number>): Float? {
        fun band(h: Float) = numbers.map { it.box.height }.filter { it in h * MIN_HEIGHT..h * MAX_HEIGHT }
        val best = numbers.map { it.box.height }.maxByOrNull { h -> h * band(h).size } ?: return null
        // The band's own median: the candidate itself can sit anywhere in it.
        return band(best).median()
    }

    private fun <T> cluster(items: List<T>, gap: Float, at: (T) -> Float): List<List<T>> {
        val sorted = items.sortedBy(at)
        val groups = mutableListOf<MutableList<T>>()
        for (item in sorted) {
            val last = groups.lastOrNull()
            if (last != null && at(item) - at(last.last()) <= gap) last += item else groups += mutableListOf(item)
        }
        return groups
    }

    private fun nearest(values: List<Float>, value: Float): Float = values.minBy { abs(it - value) }

    private fun List<Float>.median(): Float? = if (isEmpty()) null else sorted()[size / 2]

    /** One Card's 25 cell centers, row-major. */
    private class Lattice(val xs: List<Float>, val ys: List<Float>, val columnPitch: Float, val rowPitch: Float) {
        val bounds = Box(xs.first() - columnPitch / 2, ys.first() - rowPitch / 2, xs.last() + columnPitch / 2, ys.last() + rowPitch / 2)

        fun cellOf(x: Float, y: Float): Int? {
            val column = ((x - xs.first()) / columnPitch).roundToInt()
            val row = ((y - ys.first()) / rowPitch).roundToInt()
            if (column !in 0 until SIDE || row !in 0 until SIDE) return null
            if (abs(x - xs[column]) > IN_CELL * columnPitch || abs(y - ys[row]) > IN_CELL * rowPitch) return null
            return row * SIDE + column
        }

        /**
         * What [piece] puts in each cell. A clean number goes to the cell of its center. Any other word is split into its
         * runs of digits ("38-49", "|14|174249"); each run is split into the numbers of the columns it spans ([split]),
         * so "101857" across B, I and G reads 10, 18 and 57. A run no split fits is read digit by digit, by where each
         * digit is, the characters taken as equally wide.
         */
        fun readsOf(piece: TextPiece): List<Pair<Int, Read>> {
            val text = piece.text.trim()
            val centerY = piece.box.centerY
            if (text.length <= MAX_NUMBER_DIGITS && text.all { it.isDigit() }) {
                val cell = cellOf(piece.box.centerX, centerY) ?: return emptyList()
                return listOf(cell to Read(text, clean = true, piece.confidence))
            }
            val row = rowOf(centerY) ?: return emptyList()
            val width = piece.box.width / text.length
            return Regex("\\d+").findAll(text).flatMap { run ->
                val left = piece.box.left + run.range.first * width
                val right = piece.box.left + (run.range.last + 1) * width
                val numbers = split(run.value, row, left, right)
                    ?: byDigit(run.value, row, left, width)
                numbers.map { (column, digits) -> row * SIDE + column to Read(digits, clean = false, piece.confidence) }
            }.toList()
        }

        private fun rowOf(y: Float): Int? {
            val row = ((y - ys.first()) / rowPitch).roundToInt()
            return row.takeIf { it in 0 until SIDE && abs(y - ys[it]) <= IN_CELL * rowPitch }
        }

        /**
         * The best way to read [digits], printed from [left] to [right] on [row], as numbers of one or two digits in
         * columns left to right: every number in its column's range and within [SPLIT_REACH] of a pitch of it, the FREE
         * center skipped, and each as near its column as the digits' places allow. Null when no way fits.
         */
        private fun split(digits: String, row: Int, left: Float, right: Float): List<Pair<Int, String>>? {
            val columns = (0 until SIDE).filter { column ->
                xs[column] > left - columnPitch * IN_CELL && xs[column] < right + columnPitch * IN_CELL &&
                    !(row == CENTER_ROW && column == CENTER_ROW)
            }
            val digitWidth = (right - left) / digits.length
            var best: List<Pair<Int, String>>? = null
            var bestCost = Float.MAX_VALUE
            fun search(from: Int, columnFrom: Int, parts: List<Pair<Int, String>>, cost: Float) {
                if (cost >= bestCost) return
                if (from == digits.length) {
                    best = parts
                    bestCost = cost
                    return
                }
                for (length in 1..MAX_NUMBER_DIGITS) {
                    if (from + length > digits.length) break
                    val part = digits.substring(from, from + length)
                    if (part.startsWith('0')) continue
                    val center = left + (from + length / 2f) * digitWidth
                    for (c in columnFrom until columns.size) {
                        val column = columns[c]
                        if (part.toInt() !in Column.entries[column].range) continue
                        if (abs(center - xs[column]) > SPLIT_REACH * columnPitch) continue
                        search(from + length, c + 1, parts + (column to part), cost + abs(center - xs[column]))
                    }
                }
            }
            search(0, 0, emptyList(), 0f)
            return best
        }

        /** [digits] read one by one, each in the cell under it. */
        private fun byDigit(digits: String, row: Int, left: Float, width: Float): List<Pair<Int, String>> {
            val byColumn = linkedMapOf<Int, StringBuilder>()
            digits.forEachIndexed { i, c ->
                val column = ((left + (i + 0.5f) * width - xs.first()) / columnPitch).roundToInt()
                if (column in 0 until SIDE && abs(left + (i + 0.5f) * width - xs[column]) <= IN_CELL * columnPitch) {
                    byColumn.getOrPut(column) { StringBuilder() }.append(c)
                }
            }
            return byColumn.map { (column, found) -> column to found.toString() }
        }
    }

    /** How a [Number] was found in its word: the whole word, a run set apart by marks ("16|41"), or half of four digits. */
    private enum class Fit { WHOLE, SET_APART, PAIR }

    /** Digits read in one cell; [clean] when they were a whole word of one or two digits. */
    private data class Read(val digits: String, val clean: Boolean, val confidence: Float?)

    /**
     * A number of one or two digits in a word, with its own box: what places the columns and rows. A word is split at
     * anything that isn't a digit ("44|5872" read across a grid line), and four digits in a row are two numbers ("2838");
     * each part's box is its share of the word's, the characters taken as equally wide.
     */
    private data class Number(val value: Int, val box: Box, val fit: Fit) {
        /** The column its range puts it in. */
        val column: Column get() = Column.entries.first { value in it.range }

        companion object {
            private const val PAIR_DIGITS = 4

            fun allOf(piece: TextPiece): List<Number> {
                val text = piece.text.trim()
                if (text.isEmpty()) return emptyList()
                val width = piece.box.width / text.length
                val runs = Regex("\\d+").findAll(text).toList()
                val whole = runs.size == 1 && text.trim { !it.isLetterOrDigit() } == runs.single().value
                fun part(from: Int, digits: String, fit: Fit) = Number(
                    digits.toInt(),
                    Box(piece.box.left + from * width, piece.box.top, piece.box.left + (from + digits.length) * width, piece.box.bottom),
                    fit,
                )
                return runs.asSequence().flatMap { run ->
                    val digits = run.value
                    val from = run.range.first
                    when (digits.length) {
                        1, MAX_NUMBER_DIGITS -> sequenceOf(part(from, digits, if (whole) Fit.WHOLE else Fit.SET_APART))
                        PAIR_DIGITS -> sequenceOf(part(from, digits.take(2), Fit.PAIR), part(from + 2, digits.drop(2), Fit.PAIR))
                        else -> emptySequence()
                    }
                }.filter { it.value in 1..Column.O.range.last }.toList()
            }
        }
    }
}

private val Box.centerX: Float get() = (left + right) / 2
private val Box.centerY: Float get() = (top + bottom) / 2
