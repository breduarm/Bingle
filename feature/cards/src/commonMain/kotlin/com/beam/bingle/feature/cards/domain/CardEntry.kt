package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.Column

/**
 * The Card editor's typing state, as a pure reducer (spec 002 AC-10, AC-11, AC-16 to AC-21).
 *
 * Entry order is column by column: B rows 1 to 5, then I, N, G and O. The focused Cell's number is
 * always in [layout] as typed so far; [pending] holds its digits while it can still take another one.
 *
 * @property focus the Cell that takes digits, or null when no Cell has focus.
 * @property pending the digits typed into [focus] that do not make a complete number yet ("1" in B,
 *   or "0"). Empty when the focused Cell is complete or untouched.
 * @property route the Cells of a chosen lucky Pattern, in entry order (spec 014 AC-7b), or null. While set, typing
 *   moves only through these Cells; focusing a Cell outside it clears it (AC-7c).
 * @property missing the Cells that were [Cell.Missing] when the editor opened (spec 006 AC-29). Emptied again, such a Cell
 *   goes back to Missing, so only a number or FREE ever clears it.
 */
internal data class CardEntry(
    val layout: CardLayout,
    val focus: Int?,
    val pending: String,
    val route: List<Int>? = null,
    val missing: Set<Int> = emptySet(),
) {
    /** The focused Cell while it can still take a digit. It is not judged yet (AC-21, AC-22). */
    val unjudged: Set<Int> get() = if (focus != null && pending.isNotEmpty()) setOf(focus) else emptySet()

    /** Digits only, at most two (AC-17). A complete Cell moves focus on (AC-18); "07" is 7 (AC-20). */
    fun typeDigit(d: Char): CardEntry {
        val index = focus ?: return this
        if (d !in '0'..'9' || layout.cells[index] == Cell.Free) return this
        val digits = pending + d
        val typed = copy(layout = layout.set(index, Cell.Number(digits.toInt())))
        return if (canTakeAnotherDigit(digits, Column.of(index))) typed.copy(pending = digits) else typed.moveOn(index)
    }

    /**
     * Empties the focused number Cell. A Cell holds at most one pending digit (two digits always
     * complete it), so this also removes the digit being typed. Focus stays.
     */
    fun backspace(): CardEntry {
        val index = focus ?: return this
        return if (layout.cells[index] is Cell.Number) copy(layout = layout.set(index, emptied(index)), pending = "") else this
    }

    /** The keypad's next action: completes the focused Cell and moves to the next non-FREE one (AC-18). */
    fun next(): CardEntry {
        val index = focus ?: return this
        return moveOn(index)
    }

    /**
     * Tapping a Cell completes the one being left (AC-18). A FREE Cell can take focus, for "Make number". A Cell outside
     * the [route] unchooses its Pattern (spec 014 AC-7c).
     */
    fun focus(index: Int): CardEntry = copy(focus = index, pending = "", route = route?.takeIf { index in it })

    /** Spec 014 AC-7b: typing follows [shape]'s Cells in entry order, from its first one. Every Cell keeps its value. */
    fun choose(shape: Set<Int>): CardEntry {
        val cells = ENTRY_ORDER.filter { it in shape }
        return copy(route = cells, focus = cells.firstOrNull { layout.cells[it] != Cell.Free }, pending = "")
    }

    /** Typing runs through every Cell again; focus and Cells stay. */
    fun unchoose(): CardEntry = copy(route = null)

    /** AC-10. On the focused Cell, focus moves to the next non-FREE Cell (AC-19). */
    fun makeFree(index: Int): CardEntry {
        val freed = copy(layout = layout.set(index, Cell.Free))
        return if (index == focus) freed.moveOn(index) else freed
    }

    /** AC-11: a FREE Cell becomes empty. Either way the Cell takes focus, ready for a number. */
    fun makeNumber(index: Int): CardEntry {
        val cell = if (layout.cells[index] == Cell.Free) emptied(index) else layout.cells[index]
        return copy(layout = layout.set(index, cell)).focus(index)
    }

    /** Before Save or leaving: no Cell is left pending, so every Cell is judged. Focus stays. */
    fun commit(): CardEntry = copy(pending = "")

    /** What a Cell becomes when its number or FREE is taken away. */
    private fun emptied(index: Int): Cell = if (index in missing) Cell.Missing else Cell.Empty

    private fun moveOn(from: Int): CardEntry = copy(focus = nextNonFree(after = from), pending = "")

    private fun nextNonFree(after: Int): Int? {
        val order = route ?: ENTRY_ORDER
        val position = order.indexOf(after)
        return order.drop(position + 1).firstOrNull { layout.cells[it] != Cell.Free }
    }

    companion object {
        /** Cell indices in entry order: column by column, top to bottom. */
        private val ENTRY_ORDER: List<Int> = (0 until CardLayout.SIZE_PER_SIDE).flatMap { column ->
            (0 until CardLayout.SIZE_PER_SIDE).map { row -> row * CardLayout.SIZE_PER_SIDE + column }
        }

        /** Focus starts on the first non-FREE Cell in entry order (AC-16). Cells are kept exactly as given (AC-14). */
        fun open(layout: CardLayout): CardEntry = CardEntry(
            layout,
            focus = ENTRY_ORDER.firstOrNull { layout.cells[it] != Cell.Free },
            pending = "",
            missing = layout.cells.indices.filter { layout.cells[it] == Cell.Missing }.toSet(),
        )

        /** One digit can still grow when "0" (a leading zero) or when a two-digit number in range starts with it. */
        private fun canTakeAnotherDigit(digits: String, column: Column): Boolean =
            digits.length == 1 && (digits == "0" || column.range.any { it >= 10 && it.toString().startsWith(digits) })

        private fun CardLayout.set(index: Int, cell: Cell): CardLayout =
            CardLayout(cells.toMutableList().also { it[index] = cell })
    }
}
