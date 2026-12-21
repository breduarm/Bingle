package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun ParsedCard.cell(row: Int, column: Int): ReadCell = cells[(row - 1) * 5 + (column - 1)]

class SheetParserTest {
    // AC-14
    @Test
    fun `every card on a sheet is found left to right and top to bottom`() {
        val cards = SheetParser.parse(fourCards().pieces, page = 2)

        assertEquals(listOf(numbersOf(*CARD_A), numbersOf(*CARD_B), numbersOf(*CARD_C), numbersOf(*CARD_D)), cards.map { it.numbers() })
        assertTrue(cards.all { it.page == 2 })
    }

    // AC-16
    @Test
    fun `the center is free and the date printed in it is never read`() {
        val cards = SheetParser.parse(fourCards().pieces, page = 1)

        assertTrue(cards.all { it.cells[CardLayout.CENTER] == ReadCell(Cell.Free) })
    }

    @Test
    fun `a number printed in the center is ignored`() {
        val sheet = Sheet().apply {
            card(150f, 500f, *CARD_A)
            number("35", 150f + 2 * Sheet.PITCH, 500f + 2 * Sheet.PITCH)
        }

        assertEquals(ReadCell(Cell.Free), SheetParser.parse(sheet.pieces, 1).single().cells[CardLayout.CENTER])
    }

    // AC-15
    @Test
    fun `numbers outside the grids are never read`() {
        val sheet = fourCards().apply {
            add("$30.000", 700f, 150f, height = 98f)
            add("100", 520f, 190f, height = 38f)
            add("0986631836", 500f, 280f, height = 27f)
            add("03-", 410f, 250f, height = 27f)
            number("600", 700f, 900f)
            number("12", 700f, 1000f)
            add("41", 150f + Sheet.PITCH, 500f + Sheet.PITCH, height = 30f)
        }

        val cards = SheetParser.parse(sheet.pieces, 1)

        assertEquals(listOf(numbersOf(*CARD_A), numbersOf(*CARD_B), numbersOf(*CARD_C), numbersOf(*CARD_D)), cards.map { it.numbers() })
    }

    // AC-17
    @Test
    fun `the serial above a card is read and a card with none has no serial`() {
        val cards = SheetParser.parse(fourCards().pieces, 1)

        assertEquals(listOf("0158077", "0158078", "0158079", null), cards.map { it.serial })
    }

    // AC-18
    @Test
    fun `a number read with low confidence is kept to check`() {
        val rows = CARD_A.copyOf().also { it[0] = "c4 22 41 56 75" }

        val card = SheetParser.parse(Sheet().apply { card(150f, 500f, *rows) }.pieces, 1).single()

        assertEquals(ReadCell(Cell.Number(4), ReadFlag.CHECK), card.cell(1, 1))
        assertEquals(ReadCell(Cell.Number(22)), card.cell(1, 2))
    }

    @Test
    fun `print that is not a number in its column is unreadable and no print is blank`() {
        val rows = CARD_A.copyOf().also { it[0] = ". 2O 41 56 75"; it[1] = "7 27 45 46 90" }

        val card = SheetParser.parse(Sheet().apply { card(150f, 500f, *rows) }.pieces, 1).single()

        assertEquals(ReadCell(Cell.Empty), card.cell(1, 1))
        assertEquals(ReadCell(Cell.Empty, ReadFlag.UNREADABLE), card.cell(1, 2))
        assertEquals(ReadCell(Cell.Empty, ReadFlag.UNREADABLE), card.cell(2, 5))
    }

    @Test
    fun `punctuation stuck to a number is dropped`() {
        val rows = CARD_A.copyOf().also { it[1] = "7 27. 45 46 70" }

        assertEquals(numbersOf(*CARD_A), SheetParser.parse(Sheet().apply { card(150f, 500f, *rows) }.pieces, 1).single().numbers())
    }

    @Test
    fun `two numbers read as one piece are split by their columns`() {
        val sheet = Sheet().apply {
            card(150f, 500f, *CARD_A.copyOf().also { it[0] = "4 22 . . 75" })
            // "41 56" read as one word, spanning both cells.
            add("4156", 150f + 2.5f * Sheet.PITCH, 500f, height = 58f)
        }

        assertEquals(numbersOf(*CARD_A), SheetParser.parse(sheet.pieces, 1).single().numbers())
    }

    // Lucky Cards: blank rows and columns are placed by the other Cards and the FREE center.
    @Test
    fun `a lucky card beside a full card takes its rows from it`() {
        val equals = arrayOf(". . . . .", "15 19 44 58 72", ". . F . .", "5 28 43 53 63", ". . . . .")
        val sheet = Sheet().apply {
            card(150f, 500f, *CARD_A)
            card(800f, 500f, *equals)
        }

        val cards = SheetParser.parse(sheet.pieces, 1)

        assertEquals(numbersOf(*equals), cards[1].numbers())
    }

    @Test
    fun `a lone lucky card with an empty column and rows is placed by its free center`() {
        // The built-in "4": column N has no number.
        val four = arrayOf("12 . . . 75", "9 . . . 68", "10 26 F 49 73", ". . . . 69", ". . . . 64")
        val equals = arrayOf(". . . . .", "15 19 44 58 72", ". . F . .", "5 28 43 53 63", ". . . . .")

        val fourCard = SheetParser.parse(Sheet().apply { card(150f, 500f, *four) }.pieces, 1).single()
        val equalsCard = SheetParser.parse(Sheet().apply { card(150f, 500f, *equals) }.pieces, 1).single()

        assertEquals(numbersOf(*four), fourCard.numbers())
        assertEquals(numbersOf(*equals), equalsCard.numbers())
    }

    @Test
    fun `the bounds cover the card's cells`() {
        val card = SheetParser.parse(Sheet().apply { card(150f, 500f, *CARD_A) }.pieces, 1).single()

        assertEquals(Box(95f, 445f, 645f, 995f), card.bounds)
    }

    @Test
    fun `a page with no grid gives no card`() {
        val sheet = Sheet().apply {
            add("BINGO", 200f, 200f, height = 58f)
            number("12", 300f, 300f)
            number("45", 900f, 1300f)
        }

        assertTrue(SheetParser.parse(sheet.pieces, 1).isEmpty())
        assertTrue(SheetParser.parse(emptyList(), 1).isEmpty())
        assertNull(SheetParser.parse(fourCards().pieces, 1).firstOrNull { it.cells.size != 25 })
    }
}
