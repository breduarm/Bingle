package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.LuckyPatterns
import com.beam.bingle.feature.cards.domain.LuckyPatternNaming
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImportKindTest {
    private val builtIns = LuckyPatternNaming.luckyLibrary(emptyList())

    // AC-20, AC-23
    @Test
    fun `an exact built in lucky shape is a lucky card with free cells outside it`() {
        val card = ImportKind.classify(parsed(*EQUALS), key = 1, luckyLibrary = builtIns)

        assertEquals(CardKind.LUCKY_NUMBERS, card.kind)
        assertEquals(LuckyBuiltInPattern.EQUALS.pattern, card.luckyPattern)
        assertEquals(Cell.Free, card.cell(1, 1))
        assertEquals(Cell.Number(15), card.cell(2, 1))
        assertTrue(card.flags.isEmpty())
    }

    // AC-20
    @Test
    fun `an exact custom lucky shape is a lucky card`() {
        val shape = LuckyPatterns.shapeOf(ImportKind.classify(parsed(*CORNER), 1, builtIns).layout)
        val custom = luckyPattern("p", "Corner", shape)

        val card = ImportKind.classify(parsed(*CORNER), key = 1, luckyLibrary = builtIns + custom)

        assertEquals(custom, card.luckyPattern)
    }

    // AC-20: a shape no lucky Pattern has is a regular Card with missing Cells
    @Test
    fun `a shape no lucky pattern has is regular with its blank cells missing`() {
        val card = ImportKind.classify(parsed(*CORNER), key = 1, luckyLibrary = builtIns)

        assertEquals(CardKind.REGULAR, card.kind)
        assertNull(card.luckyPattern)
        assertEquals(Cell.Missing, card.cell(1, 4))
        assertEquals(ReadFlag.MISSING, card.flag(1, 4))
        assertEquals(Cell.Free, card.cell(3, 3))
        assertNull(card.flag(3, 3))
    }

    // AC-14 (Q14): never lucky from a guess
    @Test
    fun `an unreadable cell makes the card regular even when the read cells match a lucky shape`() {
        val rows = EQUALS.copyOf().also { it[0] = "x . . . ." }

        val card = ImportKind.classify(parsed(*rows), key = 1, luckyLibrary = builtIns)

        assertEquals(CardKind.REGULAR, card.kind)
        assertEquals(Cell.Missing, card.cell(1, 1))
        assertEquals(ReadFlag.UNREADABLE, card.flag(1, 1))
        assertEquals(ReadFlag.MISSING, card.flag(1, 2))
    }

    // AC-21
    @Test
    fun `a full card is regular even when a lucky pattern has its shape`() {
        val full = ImportKind.classify(parsed(*FULL), 1, builtIns)
        val blackoutLucky = luckyPattern("b", "Blackout", LuckyPatterns.shapeOf(full.layout))

        val card = ImportKind.classify(parsed(*FULL), key = 1, luckyLibrary = builtIns + blackoutLucky)

        assertEquals(CardKind.REGULAR, card.kind)
        assertTrue(card.flags.isEmpty())
    }

    // AC-18
    @Test
    fun `a number to check keeps its number and flag on either kind`() {
        val regularRows = FULL.copyOf().also { it[0] = "c5 27 32 58 73" }
        val luckyRows = EQUALS.copyOf().also { it[1] = "c15 19 44 58 72" }

        val regular = ImportKind.classify(parsed(*regularRows), 1, builtIns)
        val lucky = ImportKind.classify(parsed(*luckyRows), 2, builtIns)

        assertEquals(Cell.Number(5), regular.cell(1, 1))
        assertEquals(ReadFlag.CHECK, regular.flag(1, 1))
        assertEquals(CardKind.LUCKY_NUMBERS, lucky.kind)
        assertEquals(ReadFlag.CHECK, lucky.flag(2, 1))
    }

    // AC-17
    @Test
    fun `the serial pre-fills the label, and a label too long is left out`() {
        assertEquals("0125765", ImportKind.classify(parsed(*FULL, serial = "0125765"), 1, builtIns).label)
        assertNull(ImportKind.classify(parsed(*FULL, serial = "1".repeat(21)), 1, builtIns).label)
        assertNull(ImportKind.classify(parsed(*FULL), 1, builtIns).label)
    }

    @Test
    fun `the key, page and bounds are kept`() {
        val card = ImportKind.classify(parsed(*FULL, page = 3), key = 7, luckyLibrary = builtIns)

        assertEquals(7, card.key)
        assertEquals(3, card.page)
        assertEquals(PAGE_BOX, card.bounds)
    }
}
