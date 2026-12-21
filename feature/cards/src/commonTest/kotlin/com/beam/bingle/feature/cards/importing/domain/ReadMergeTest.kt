package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private fun read(vararg rows: String, serial: String? = null, left: Float = 0f, page: Int = 1) =
    parsed(*rows, serial = serial).copy(bounds = Box(left, 0f, left + 500f, 500f), page = page)

private val FULL_ROWS = arrayOf("4 22 41 56 75", "7 27 45 46 70", "8 19 F 60 68", "6 24 33 54 62", "12 23 42 50 69")

class ReadMergeTest {
    @Test
    fun `two cards of one read in the same place are not two reads agreeing`() {
        val twice = listOf(read(*FULL_ROWS), read(*FULL_ROWS, left = 10f))

        assertEquals(emptyList(), ReadMerge.merge(listOf(twice, emptyList(), emptyList())))
    }

    @Test
    fun `a number two reads agree on is sure`() {
        val card = ReadMerge.merge(listOf(listOf(read(*FULL_ROWS)), listOf(read(*FULL_ROWS)), emptyList())).single()

        assertEquals(ReadCell(Cell.Number(4)), card.cells[0])
    }

    @Test
    fun `reads that agree only on a number to check keep it to check`() {
        val doubtful = FULL_ROWS.copyOf().also { it[0] = "c4 22 41 56 75" }

        val card = ReadMerge.merge(listOf(listOf(read(*doubtful)), listOf(read(*doubtful)), emptyList())).single()

        assertEquals(ReadCell(Cell.Number(4), ReadFlag.CHECK), card.cells[0])
    }

    @Test
    fun `a number all three reads agree on is sure even if each read it doubtfully`() {
        val doubtful = FULL_ROWS.copyOf().also { it[0] = "c4 22 41 56 75" }

        val card = ReadMerge.merge(listOf(listOf(read(*doubtful)), listOf(read(*doubtful)), listOf(read(*doubtful)))).single()

        assertEquals(ReadCell(Cell.Number(4)), card.cells[0])
    }

    @Test
    fun `three reads with one blank and two doubtful keep the number to check`() {
        val doubtful = FULL_ROWS.copyOf().also { it[0] = "c4 22 41 56 75" }
        val missed = FULL_ROWS.copyOf().also { it[0] = ". 22 41 56 75" }

        val card = ReadMerge.merge(listOf(listOf(read(*doubtful)), listOf(read(*missed)), listOf(read(*doubtful)))).single()

        assertEquals(ReadCell(Cell.Number(4), ReadFlag.CHECK), card.cells[0])
    }

    @Test
    fun `a number only one read saw is kept to check`() {
        val missed = FULL_ROWS.copyOf().also { it[0] = ". 22 41 56 75" }

        val card = ReadMerge.merge(listOf(listOf(read(*missed)), listOf(read(*FULL_ROWS)), listOf(read(*missed)))).single()

        assertEquals(ReadCell(Cell.Number(4), ReadFlag.CHECK), card.cells[0])
    }

    @Test
    fun `reads that disagree keep the most read number to check`() {
        val other = FULL_ROWS.copyOf().also { it[0] = "9 22 41 56 75" }

        val card = ReadMerge.merge(listOf(listOf(read(*FULL_ROWS)), listOf(read(*FULL_ROWS)), listOf(read(*other)))).single()

        assertEquals(ReadCell(Cell.Number(4), ReadFlag.CHECK), card.cells[0])
    }

    @Test
    fun `on a tie the number with a digit the other dropped wins`() {
        val short = FULL_ROWS.copyOf().also { it[4] = "2 23 42 50 69" }
        val blank = FULL_ROWS.copyOf().also { it[4] = ". 23 42 50 69" }

        val card = ReadMerge.merge(listOf(listOf(read(*short)), listOf(read(*blank)), listOf(read(*FULL_ROWS)))).single()

        assertEquals(ReadCell(Cell.Number(12), ReadFlag.CHECK), card.cells[20])
    }

    @Test
    fun `a cell is unreadable only when half the reads say so`() {
        val smudged = FULL_ROWS.copyOf().also { it[0] = "x 22 41 56 75" }
        val blank = FULL_ROWS.copyOf().also { it[0] = ". 22 41 56 75" }

        val once = ReadMerge.merge(listOf(listOf(read(*smudged)), listOf(read(*blank)), listOf(read(*blank)))).single()
        val twice = ReadMerge.merge(listOf(listOf(read(*smudged)), listOf(read(*smudged)), listOf(read(*blank)))).single()

        assertEquals(ReadCell(Cell.Empty), once.cells[0])
        assertEquals(ReadCell(Cell.Empty, ReadFlag.UNREADABLE), twice.cells[0])
    }

    @Test
    fun `the center stays free and the most read serial wins`() {
        val card = ReadMerge.merge(
            listOf(listOf(read(*FULL_ROWS, serial = "0158077")), listOf(read(*FULL_ROWS, serial = "0158071")), listOf(read(*FULL_ROWS, serial = "0158077"))),
        ).single()

        assertEquals(ReadCell(Cell.Free), card.cells[CardLayout.CENTER])
        assertEquals("0158077", card.serial)
    }

    @Test
    fun `a card found by only one of three reads is dropped`() {
        val cards = ReadMerge.merge(listOf(listOf(read(*FULL_ROWS)), listOf(read(*FULL_ROWS), read(*FULL_ROWS, left = 700f)), listOf(read(*FULL_ROWS))))

        assertEquals(1, cards.size)
    }

    @Test
    fun `cards are matched by place and listed in sheet order`() {
        val left = read(*FULL_ROWS, serial = "1111111")
        val right = read(*FULL_ROWS, serial = "2222222", left = 700f)

        val cards = ReadMerge.merge(listOf(listOf(right, left), listOf(left, right)))

        assertEquals(listOf("1111111", "2222222"), cards.map { it.serial })
    }

    @Test
    fun `with one read its cards are kept as read`() {
        val card = ReadMerge.merge(listOf(listOf(read(*FULL_ROWS)))).single()

        assertNull(card.cells[0].flag)
    }
}
