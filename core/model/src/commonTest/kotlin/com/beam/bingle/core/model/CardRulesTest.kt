package com.beam.bingle.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CardRulesTest {
    @Test
    fun `24 numbers with free center is standard`() {
        val result = CardRules.validate(layoutOf(*standardRows()))

        assertTrue(result.isValid)
        assertEquals(CardKind.STANDARD, result.kind)
        assertEquals(24, result.numberCount)
    }

    @Test
    fun `25 numbers is standard`() {
        val rows = standardRows().also { it[2] = listOf(11, 18, 35, 48, 63) }

        val result = CardRules.validate(layoutOf(*rows))

        assertTrue(result.isValid)
        assertEquals(CardKind.STANDARD, result.kind)
    }

    @Test
    fun `numbered center with other free cells is lucky`() {
        val rows = standardRows().also {
            it[2] = listOf(11, 18, 35, 48, 63)
            it[0] = listOf("F", 16, 31, "F", 61)
            it[4] = listOf(7, "F", 34, 50, 65)
        }

        val result = CardRules.validate(layoutOf(*rows))

        assertTrue(result.isValid)
        assertEquals(CardKind.LUCKY_NUMBERS, result.kind)
    }

    @Test
    fun `free center with fewer than 24 numbers is lucky`() {
        val rows = standardRows().also { it[0] = listOf("F", 16, 31, 46, 61) }

        assertEquals(CardKind.LUCKY_NUMBERS, CardRules.validate(layoutOf(*rows)).kind)
    }

    @Test
    fun `one number and 24 free is lucky`() {
        val cells = MutableList<Cell>(25) { Cell.Free }.also { it[index(3, 4)] = Cell.Number(70) }

        val result = CardRules.validate(CardLayout(cells))

        assertTrue(result.isValid)
        assertEquals(CardKind.LUCKY_NUMBERS, result.kind)
        assertEquals(1, result.numberCount)
    }

    @Test
    fun `zero numbers is invalid`() {
        val result = CardRules.validate(CardLayout(List(25) { Cell.Free }))

        assertFalse(result.isValid)
        assertNull(result.kind)
        assertEquals(0, result.numberCount)
        assertTrue(result.flags.isEmpty())
    }

    @Test
    fun `empty is never free`() {
        val rows = standardRows().also { it[1] = listOf(3, 17, null, 47, 62) }

        val result = CardRules.validate(layoutOf(*rows))

        assertFalse(result.isValid)
        assertNull(result.kind)
        assertEquals(setOf(index(1, 2)), result.emptyCells)
        assertEquals(23, result.numberCount)
    }

    @Test
    fun `the blank card is not valid`() {
        val result = CardRules.validate(CardLayout.blank())

        assertFalse(result.isValid)
        assertEquals(24, result.emptyCells.size)
        assertTrue(result.flags.isEmpty())
    }

    @Test
    fun `flags each column's out-of-range numbers`() {
        // One wrong number per column: B 16, I 15, N 46, G 30, O 76 (row 0), plus 0 in B (row 1).
        val rows = standardRows().also {
            it[0] = listOf(16, 15, 46, 30, 76)
            it[1] = listOf(0, 17, 32, 47, 62)
        }

        val result = CardRules.validate(layoutOf(*rows))

        val outOfRange = (0 until 5).map { index(0, it) }.toSet() + index(1, 0)
        assertEquals(outOfRange, result.flags.keys)
        assertTrue(result.flags.values.all { it == setOf(CellFlag.OUT_OF_RANGE) })
        assertFalse(result.isValid)
    }

    @Test
    fun `column ranges are inclusive at both ends`() {
        val rows = standardRows().also {
            it[0] = listOf(1, 16, 31, 46, 61)
            it[4] = listOf(15, 30, 45, 60, 75)
            it[3] = listOf(2, 19, 33, 49, 64)
        }

        assertTrue(CardRules.validate(layoutOf(*rows)).isValid)
    }

    @Test
    fun `ignores free and empty cells for range`() {
        val rows = standardRows().also { it[3] = listOf("F", null, 33, 49, 64) }

        assertTrue(CardRules.validate(layoutOf(*rows)).flags.isEmpty())
    }

    @Test
    fun `flags every copy of a duplicate`() {
        val rows = standardRows().also {
            it[1] = listOf(14, 17, 32, 47, 62)
            it[3] = listOf(14, 19, 33, 49, 64)
        }

        val result = CardRules.validate(layoutOf(*rows))

        assertEquals(setOf(index(0, 0), index(1, 0), index(3, 0)), result.flags.keys)
        assertTrue(result.flags.values.all { it == setOf(CellFlag.DUPLICATE) })
    }

    @Test
    fun `out of range duplicate across columns carries both flags`() {
        // 14 is in range in B, so only the copy in I is also out of range.
        val rows = standardRows().also { it[1] = listOf(3, 14, 32, 47, 62) }

        val result = CardRules.validate(layoutOf(*rows))

        assertEquals(setOf(CellFlag.DUPLICATE), result.flags[index(0, 0)])
        assertEquals(setOf(CellFlag.DUPLICATE, CellFlag.OUT_OF_RANGE), result.flags[index(1, 1)])
    }

    @Test
    fun `a cell still being typed is not judged`() {
        // "1" in I is out of range until the "6" follows (AC-21).
        val pending = index(0, 1)
        val rows = standardRows().also { it[0] = listOf(14, 1, 31, 46, 61) }

        val result = CardRules.validate(layoutOf(*rows), ignoring = setOf(pending))

        assertTrue(result.flags.isEmpty())
        assertFalse(result.isValid, "validity still judges every cell")
    }

    @Test
    fun `a duplicate is flagged only once the last copy is judged`() {
        val pending = index(1, 0)
        val rows = standardRows().also { it[1] = listOf(14, 17, 32, 47, 62) }

        val whileTyping = CardRules.validate(layoutOf(*rows), ignoring = setOf(pending))
        val judged = CardRules.validate(layoutOf(*rows))

        assertTrue(whileTyping.flags.isEmpty())
        assertEquals(setOf(index(0, 0), pending), judged.flags.keys)
    }

    @Test
    fun `a card with flagged or empty cells is a draft`() {
        val game = GameId("g")
        val valid = BingoCard(CardId("a"), game, null, layoutOf(*standardRows()), kotlin.time.Instant.fromEpochMilliseconds(0))

        assertFalse(valid.isDraft)
        assertTrue(valid.copy(layout = CardLayout.blank()).isDraft)
    }

    @Test
    fun `prospective kind treats empty cells as future numbers`() {
        val blank = CardLayout.blank()
        val freeCorner = CardLayout(blank.cells.toMutableList().also { it[0] = Cell.Free })
        val noFree = CardLayout(List(CardLayout.CELL_COUNT) { Cell.Empty })

        assertEquals(CardKind.STANDARD, CardRules.prospectiveKind(blank))
        assertEquals(CardKind.LUCKY_NUMBERS, CardRules.prospectiveKind(freeCorner))
        assertEquals(CardKind.STANDARD, CardRules.prospectiveKind(noFree))
    }

    @Test
    fun `prospective kind is null when every cell is free`() {
        assertNull(CardRules.prospectiveKind(CardLayout(List(CardLayout.CELL_COUNT) { Cell.Free })))
    }

    @Test
    fun `prospective kind matches the kind of a valid card`() {
        val standard = layoutOf(*standardRows())
        val lucky = layoutOf(*standardRows().also { it[0] = listOf("F", 16, 31, 46, 61) })

        assertEquals(CardRules.validate(standard).kind, CardRules.prospectiveKind(standard))
        assertEquals(CardRules.validate(lucky).kind, CardRules.prospectiveKind(lucky))
    }

    // Spec 008 AC-11 to AC-13: empty Cells are saved as FREE.

    @Test
    fun `empty cells become free and nothing else changes`() {
        val typed = layoutOf(
            listOf(14, null, 31, "F", null),
            listOf(null, 17, null, null, 62),
            listOf(null, null, null, null, null),
            listOf(1, null, null, 49, null),
            listOf(null, 20, null, null, 65),
        )

        val filled = CardRules.withEmptyAsFree(typed)

        assertTrue(filled.cells.none { it == Cell.Empty })
        typed.cells.forEachIndexed { i, cell ->
            assertEquals(if (cell == Cell.Empty) Cell.Free else cell, filled.cells[i], "cell $i")
        }
        assertEquals(CardKind.LUCKY_NUMBERS, CardRules.validate(filled).kind)
    }

    @Test
    fun `a full card with the center left empty is standard once filled`() {
        val rows = standardRows().also { it[2] = listOf(11, 18, null, 48, 63) }

        assertEquals(CardKind.STANDARD, CardRules.validate(CardRules.withEmptyAsFree(layoutOf(*rows))).kind)
    }

    @Test
    fun `filling keeps flags and needs a number`() {
        val flagged = layoutOf(*standardRows().also { it[0] = listOf(99, null, 31, 46, 61) })

        assertFalse(CardRules.validate(CardRules.withEmptyAsFree(flagged)).isValid)
        assertFalse(CardRules.validate(CardRules.withEmptyAsFree(CardLayout.blank())).isValid)
    }

    @Test
    fun `a layout with no empty cell is returned as is`() {
        val standard = layoutOf(*standardRows())

        assertEquals(standard, CardRules.withEmptyAsFree(standard))
    }
}
