package com.beam.bingle.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CardLayoutTest {
    @Test
    fun `blank has a free center and 24 empty cells`() {
        val blank = CardLayout.blank()

        assertEquals(25, blank.cells.size)
        assertEquals(Cell.Free, blank.cells[CardLayout.CENTER])
        assertEquals(24, blank.cells.count { it == Cell.Empty })
    }

    @Test
    fun `a layout must have exactly 25 cells`() {
        assertFailsWith<IllegalArgumentException> { CardLayout(List(24) { Cell.Empty }) }
        assertFailsWith<IllegalArgumentException> { CardLayout(List(26) { Cell.Empty }) }
    }

    @Test
    fun `cells are row-major so the column follows the index`() {
        assertEquals(Column.B, Column.of(0))
        assertEquals(Column.O, Column.of(4))
        assertEquals(Column.N, Column.of(CardLayout.CENTER))
        assertEquals(Column.I, Column.of(index(row = 4, column = 1)))
    }

    @Test
    fun `keeps every number in the cell it was typed`() {
        val layout = layoutOf(*standardRows())

        // B column top to bottom, exactly as typed: never sorted (rule 4).
        assertEquals(
            listOf(14, 3, 11, 1, 7),
            (0 until 5).map { (layout.cells[index(it, 0)] as Cell.Number).value },
        )
    }

    @Test
    fun `a number cell holds at most two digits`() {
        Cell.Number(0)
        Cell.Number(99)
        assertFailsWith<IllegalArgumentException> { Cell.Number(100) }
        assertFailsWith<IllegalArgumentException> { Cell.Number(-1) }
    }
}
