package com.beam.bingle.core.database

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.GameId
import kotlin.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CardMapperTest {
    @Test
    fun `encodes cells row-major as comma separated tokens`() {
        assertEquals(
            "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65",
            encodeCells(standardLayout()),
        )
    }

    @Test
    fun `keeps every number in the cell it was typed`() {
        val layout = standardLayout()

        assertEquals(layout, decodeCells(encodeCells(layout)))
    }

    @Test
    fun `empty and free round-trip distinctly`() {
        val blank = CardLayout.blank()

        assertEquals(blank, decodeCells(encodeCells(blank)))
        assertEquals(",,,,,,,,,,,,F,,,,,,,,,,,,", encodeCells(blank))
    }

    @Test
    fun `a missing cell round-trips as a question mark`() {
        // Spec 006 AC-37: an imported Draft keeps its Missing Cells. Stored in the same column, no migration.
        val draft = standardLayout().with(0, Cell.Missing).with(1, Cell.Empty)

        assertEquals("?,,31", encodeCells(draft).take(5))
        assertEquals(draft, decodeCells(encodeCells(draft)))
    }

    @Test
    fun `invalid values round-trip unchanged`() {
        // A Draft may hold 0 or 99: kept exactly as typed (rule 5, spec 002 AC-37).
        val draft = standardLayout().with(0, Cell.Number(0)).with(1, Cell.Number(99))

        assertEquals(draft, decodeCells(encodeCells(draft)))
    }

    @Test
    fun `rejects a malformed cells column`() {
        assertFailsWith<IllegalArgumentException> { decodeCells("1,2,3") }
        assertFailsWith<IllegalArgumentException> { decodeCells(encodeCells(CardLayout.blank()).replace("F", "X")) }
    }

    @Test
    fun `maps a card to an entity and back`() {
        val card = testCard("a", label = "Sheet 2", createdAt = 42)

        assertEquals(card, card.toEntity().toCard())
    }

    @Test
    fun `the kind round-trips as isLucky`() {
        val lucky = testCard("a", label = null, createdAt = 1).copy(kind = CardKind.LUCKY_NUMBERS)

        assertEquals(true, lucky.toEntity().isLucky)
        assertEquals(lucky, lucky.toEntity().toCard())
        assertEquals(CardKind.REGULAR, testCard("b", label = null, createdAt = 1).toEntity().toCard().kind)
    }
}

// Moved from feature/cards with the mapper (spec 003, plan decision 5).

/** A valid standard card: 24 numbers, FREE center, columns deliberately not sorted. */
private fun standardLayout(): CardLayout = CardLayout(
    listOf(
        14, 16, 31, 46, 61,
        3, 17, 32, 47, 62,
        11, 18, null, 48, 63,
        1, 19, 33, 49, 64,
        7, 20, 34, 50, 65,
    ).map { if (it == null) Cell.Free else Cell.Number(it) },
)

private fun CardLayout.with(index: Int, cell: Cell): CardLayout = CardLayout(cells.toMutableList().also { it[index] = cell })

private fun testCard(id: String, label: String? = null, createdAt: Long = 0) =
    BingoCard(CardId(id), GameId("g1"), label, standardLayout(), Instant.fromEpochMilliseconds(createdAt), CardKind.REGULAR)
