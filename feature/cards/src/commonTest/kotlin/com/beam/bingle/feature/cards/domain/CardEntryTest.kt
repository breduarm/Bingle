package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.CardRules
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.CellFlag
import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.feature.cards.standardLayout
import com.beam.bingle.feature.cards.with
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The cell index of [column], [row] (1 to 5), in the row-major layout. */
private fun at(column: Column, row: Int): Int = (row - 1) * CardLayout.SIZE_PER_SIDE + column.ordinal

private fun CardEntry.type(digits: String): CardEntry = digits.fold(this) { entry, d -> entry.typeDigit(d) }

private fun CardEntry.cell(column: Column, row: Int): Cell = layout.cells[at(column, row)]

class CardEntryTest {
    private val blank = CardEntry.open(CardLayout.blank())

    // AC-16
    @Test
    fun `opens focused on the first non-free cell in column order`() {
        assertEquals(at(Column.B, 1), blank.focus)

        val bTopFree = CardLayout.blank().with(at(Column.B, 1), Cell.Free).with(at(Column.B, 2), Cell.Free)
        assertEquals(at(Column.B, 3), CardEntry.open(bTopFree).focus)
    }

    @Test
    fun `entry order is column by column`() {
        val afterB = (1..5).fold(blank) { entry, _ -> entry.type("4") }

        assertEquals(at(Column.I, 1), afterB.focus)
        assertEquals(Cell.Number(4), afterB.cell(Column.B, 5))
    }

    @Test
    fun `opens with no focus when every cell is free`() {
        val allFree = CardLayout(List(CardLayout.CELL_COUNT) { Cell.Free })

        assertNull(CardEntry.open(allFree).focus)
    }

    // AC-17
    @Test
    fun `accepts at most two digits`() {
        val entry = blank.type("143")

        assertEquals(Cell.Number(14), entry.cell(Column.B, 1))
        assertEquals(Cell.Number(3), entry.cell(Column.B, 2))
    }

    @Test
    fun `ignores anything but a digit`() {
        val entry = blank.typeDigit('a').typeDigit('-').typeDigit(' ')

        assertEquals(blank, entry)
    }

    // AC-18
    @Test
    fun `B 4 advances at once`() {
        val entry = blank.type("4")

        assertEquals(Cell.Number(4), entry.cell(Column.B, 1))
        assertEquals(at(Column.B, 2), entry.focus)
    }

    @Test
    fun `B 1 waits`() {
        val entry = blank.type("1")

        assertEquals(Cell.Number(1), entry.cell(Column.B, 1))
        assertEquals(at(Column.B, 1), entry.focus)
        assertEquals(setOf(at(Column.B, 1)), entry.unjudged)
    }

    @Test
    fun `B 1 then 5 makes 15 and advances`() {
        val entry = blank.type("15")

        assertEquals(Cell.Number(15), entry.cell(Column.B, 1))
        assertEquals(at(Column.B, 2), entry.focus)
        assertTrue(entry.unjudged.isEmpty())
    }

    @Test
    fun `I 5 advances and is flagged`() {
        val inI = blank.focus(at(Column.I, 1))

        val entry = inI.type("5")

        assertEquals(at(Column.I, 2), entry.focus)
        val flags = CardRules.validate(entry.layout, entry.unjudged).flags
        assertEquals(setOf(CellFlag.OUT_OF_RANGE), flags[at(Column.I, 1)])
    }

    @Test
    fun `I 2 waits because 20 to 29 are possible`() {
        val entry = blank.focus(at(Column.I, 1)).type("2")

        assertEquals(at(Column.I, 1), entry.focus)
    }

    @Test
    fun `skips free cells`() {
        // N row 2 is the last number before the FREE center; the next Cell after the center is N row 4.
        val entry = blank.focus(at(Column.N, 2)).type("33")

        assertEquals(at(Column.N, 4), entry.focus)
    }

    @Test
    fun `no focus after the last cell`() {
        val entry = blank.focus(at(Column.O, 5)).type("75")

        assertNull(entry.focus)
        assertEquals(Cell.Number(75), entry.cell(Column.O, 5))
    }

    @Test
    fun `next completes the cell and moves on`() {
        val entry = blank.type("1").next()

        assertEquals(Cell.Number(1), entry.cell(Column.B, 1))
        assertEquals(at(Column.B, 2), entry.focus)
        assertTrue(entry.unjudged.isEmpty())
    }

    @Test
    fun `next on an empty cell leaves it empty and moves on`() {
        val entry = blank.next()

        assertEquals(Cell.Empty, entry.cell(Column.B, 1))
        assertEquals(at(Column.B, 2), entry.focus)
    }

    @Test
    fun `tapping a cell completes the one being left`() {
        val entry = blank.type("1").focus(at(Column.G, 3))

        assertEquals(Cell.Number(1), entry.cell(Column.B, 1))
        assertEquals(at(Column.G, 3), entry.focus)
        assertTrue(entry.unjudged.isEmpty())
    }

    @Test
    fun `typing into a filled cell replaces its number`() {
        val entry = CardEntry.open(standardLayout()).type("9")

        assertEquals(Cell.Number(9), entry.cell(Column.B, 1))
        assertEquals(at(Column.B, 2), entry.focus)
    }

    @Test
    fun `digits on a focused free cell are ignored`() {
        val onCenter = blank.focus(CardLayout.CENTER)

        val entry = onCenter.type("3")

        assertEquals(Cell.Free, entry.layout.cells[CardLayout.CENTER])
        assertEquals(CardLayout.CENTER, entry.focus)
    }

    // AC-20
    @Test
    fun `07 becomes 7`() {
        val afterZero = blank.type("0")
        assertEquals(at(Column.B, 1), afterZero.focus)

        val entry = afterZero.type("7")

        assertEquals(Cell.Number(7), entry.cell(Column.B, 1))
        assertEquals(at(Column.B, 2), entry.focus)
    }

    @Test
    fun `0 and 00 are 0 and flagged`() {
        val single = blank.type("0").next()
        val double = blank.type("00")

        for (entry in listOf(single, double)) {
            assertEquals(Cell.Number(0), entry.cell(Column.B, 1))
            val flags = CardRules.validate(entry.layout, entry.unjudged).flags
            assertEquals(setOf(CellFlag.OUT_OF_RANGE), flags[at(Column.B, 1)])
        }
    }

    // AC-21, AC-22
    @Test
    fun `a cell still typing is not judged`() {
        // "1" in I could still become 16 to 19.
        val entry = blank.focus(at(Column.I, 1)).type("1")

        assertEquals(setOf(at(Column.I, 1)), entry.unjudged)
        assertTrue(CardRules.validate(entry.layout, entry.unjudged).flags.isEmpty())
    }

    @Test
    fun `a duplicate is judged once its last copy is complete`() {
        val first = blank.type("12")
        val typing = first.type("1")
        assertTrue(CardRules.validate(typing.layout, typing.unjudged).flags.isEmpty())

        val done = typing.type("2")

        val flags = CardRules.validate(done.layout, done.unjudged).flags
        assertEquals(setOf(CellFlag.DUPLICATE), flags[at(Column.B, 1)])
        assertEquals(setOf(CellFlag.DUPLICATE), flags[at(Column.B, 2)])
    }

    @Test
    fun `backspace removes the last digit then empties the cell`() {
        val typing = blank.type("1")

        val cleared = typing.backspace()

        assertEquals(Cell.Empty, cleared.cell(Column.B, 1))
        assertEquals(at(Column.B, 1), cleared.focus)
    }

    @Test
    fun `backspace on a complete number empties the focused cell`() {
        val entry = CardEntry.open(standardLayout()).backspace()

        assertEquals(Cell.Empty, entry.cell(Column.B, 1))
        assertEquals(at(Column.B, 1), entry.focus)
    }

    // AC-10
    @Test
    fun `make free clears the number`() {
        val entry = CardEntry.open(standardLayout()).makeFree(at(Column.G, 2))

        assertEquals(Cell.Free, entry.cell(Column.G, 2))
    }

    // AC-19
    @Test
    fun `make free moves focus to the next non-free cell`() {
        val entry = blank.type("1").makeFree(at(Column.B, 1))

        assertEquals(Cell.Free, entry.cell(Column.B, 1))
        assertEquals(at(Column.B, 2), entry.focus)
        assertTrue(entry.unjudged.isEmpty())
    }

    @Test
    fun `make free on another cell keeps focus and the cell being typed`() {
        val entry = blank.type("1").makeFree(at(Column.O, 5))

        assertEquals(Cell.Free, entry.cell(Column.O, 5))
        assertEquals(at(Column.B, 1), entry.focus)
        assertEquals(setOf(at(Column.B, 1)), entry.unjudged)
    }

    // AC-11
    @Test
    fun `make number empties the cell and focuses it`() {
        val entry = blank.makeNumber(CardLayout.CENTER)

        assertEquals(Cell.Empty, entry.layout.cells[CardLayout.CENTER])
        assertEquals(CardLayout.CENTER, entry.focus)
    }

    @Test
    fun `make number on a numbered cell keeps its number and focuses it`() {
        val entry = CardEntry.open(standardLayout()).makeNumber(at(Column.O, 4))

        assertEquals(Cell.Number(64), entry.cell(Column.O, 4))
        assertEquals(at(Column.O, 4), entry.focus)
    }

    @Test
    fun `commit leaves no cell pending and keeps focus`() {
        val entry = blank.type("1").commit()

        assertTrue(entry.unjudged.isEmpty())
        assertEquals(Cell.Number(1), entry.cell(Column.B, 1))
        assertEquals(at(Column.B, 1), entry.focus)
    }

    @Test
    fun `open keeps every cell exactly as given`() {
        val prefilled = standardLayout().with(0, Cell.Number(99)).with(1, Cell.Empty).with(2, Cell.Free)

        assertEquals(prefilled, CardEntry.open(prefilled).layout)
    }

    // Spec 014 AC-7b, AC-7c: a chosen lucky Pattern routes typing through its Cells.

    private val allEmpty = CardEntry.open(CardLayout(List(CardLayout.CELL_COUNT) { Cell.Empty }))
    private val plus = LuckyBuiltInPattern.PLUS.pattern.preview

    @Test
    fun `choosing a pattern focuses its first cell in column order`() {
        val chosen = allEmpty.choose(plus)

        assertEquals(at(Column.B, 3), chosen.focus)
        assertEquals(plus, chosen.route?.toSet())
    }

    @Test
    fun `typing follows the route in column order and skips the free center`() {
        // "+" in column order: B3, I3, N1, N2, N4, N5, G3, O3.
        val expected = listOf(at(Column.B, 3), at(Column.I, 3), at(Column.N, 1), at(Column.N, 2), at(Column.N, 4), at(Column.N, 5), at(Column.G, 3), at(Column.O, 3))
        var entry = allEmpty.choose(plus)
        val visited = mutableListOf<Int>()
        repeat(expected.size) {
            visited += entry.focus!!
            entry = entry.next()
        }

        assertEquals(expected, visited)
        assertNull(entry.focus) // AC-7b: no Cell keeps focus after the last one
        assertEquals(Cell.Empty, entry.layout.cells[CardLayout.CENTER])
    }

    @Test
    fun `a complete number moves to the next route cell`() {
        val typed = allEmpty.choose(plus).type("4")

        assertEquals(Cell.Number(4), typed.cell(Column.B, 3))
        assertEquals(at(Column.I, 3), typed.focus)
    }

    @Test
    fun `tapping a cell outside the route clears it and keeps the numbers`() {
        val typed = allEmpty.choose(plus).type("4")
        val tapped = typed.focus(at(Column.B, 1))

        assertNull(tapped.route)
        assertEquals(at(Column.B, 1), tapped.focus)
        assertEquals(Cell.Number(4), tapped.cell(Column.B, 3))
        // Typing now runs through every Cell again (spec 002 AC-16).
        assertEquals(at(Column.B, 2), tapped.type("5").focus)
    }

    @Test
    fun `tapping a cell inside the route keeps it`() {
        val tapped = allEmpty.choose(plus).focus(at(Column.G, 3))

        assertEquals(plus, tapped.route?.toSet())
        assertEquals(at(Column.O, 3), tapped.type("50").focus)
    }

    @Test
    fun `choosing again keeps every number typed`() {
        val typed = allEmpty.type("4").type("5")
        val chosen = typed.choose(plus)

        assertEquals(Cell.Number(4), chosen.cell(Column.B, 1))
        assertEquals(Cell.Number(5), chosen.cell(Column.B, 2))
        assertEquals(at(Column.B, 3), chosen.focus)
    }

    @Test
    fun `unchoosing returns to the full entry order and keeps focus`() {
        val chosen = allEmpty.choose(plus)
        val cleared = chosen.unchoose()

        assertNull(cleared.route)
        assertEquals(chosen.focus, cleared.focus)
        assertEquals(at(Column.B, 4), cleared.type("4").focus)
    }

    // Spec 006 AC-29: a Missing Cell takes a number, and emptying it again leaves it Missing, never a plain empty Cell
    @Test
    fun `a missing cell takes a number`() {
        val entry = CardEntry.open(standardLayout().with(at(Column.B, 1), Cell.Missing)).focus(at(Column.B, 1))

        assertEquals(Cell.Number(4), entry.type("4").cell(Column.B, 1))
    }

    @Test
    fun `backspace on a cell that opened missing keeps it missing`() {
        val entry = CardEntry.open(standardLayout().with(at(Column.B, 1), Cell.Missing)).focus(at(Column.B, 1))

        assertEquals(Cell.Missing, entry.type("4").focus(at(Column.B, 1)).backspace().cell(Column.B, 1))
    }

    @Test
    fun `make free then make number on a cell that opened missing makes it missing again`() {
        val entry = CardEntry.open(standardLayout().with(at(Column.B, 1), Cell.Missing))

        val freed = entry.makeFree(at(Column.B, 1))
        assertEquals(Cell.Free, freed.cell(Column.B, 1))
        assertEquals(Cell.Missing, freed.makeNumber(at(Column.B, 1)).cell(Column.B, 1))
    }

    @Test
    fun `backspace on a cell that opened as a number empties it`() {
        val entry = CardEntry.open(standardLayout()).focus(at(Column.B, 1))

        assertEquals(Cell.Empty, entry.backspace().cell(Column.B, 1))
    }
}
