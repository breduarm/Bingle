package com.beam.bingle.feature.cards.data

import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.feature.cards.standardLayout
import com.beam.bingle.feature.cards.testCard
import com.beam.bingle.feature.cards.with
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
}
