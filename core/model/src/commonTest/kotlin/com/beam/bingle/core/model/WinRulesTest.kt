package com.beam.bingle.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class WinRulesTest {
    private fun card(vararg rows: List<Any?>, kind: CardKind = CardKind.REGULAR) =
        BingoCard(CardId("c"), GameId("g"), label = null, layout = layoutOf(*rows), createdAt = Instant.fromEpochMilliseconds(0), kind = kind)

    private val standard = card(*standardRows())

    /** Lucky numbers (spec 014): center numbered, a FREE in row 1 and row 5. */
    private val lucky = card(
        listOf("F", 16, 31, 46, 61),
        listOf(3, 17, 32, 47, 62),
        listOf(11, 18, 35, 48, 63),
        listOf(1, 19, 33, 49, 64),
        listOf(7, 20, 34, 50, "F"),
        kind = CardKind.LUCKY_NUMBERS,
    )

    /** A lucky Pattern with exactly [lucky]'s shape, and one with only its middle row. */
    private val luckyShape = WinPattern(PatternId("ls"), PatternName.Custom("L"), listOf((0 until 25).toSet() - index(0, 0) - index(4, 4)), PatternKind.LUCKY)
    private val luckyMiddleRow = WinPattern(PatternId("lr"), PatternName.Custom("R"), listOf((0..4).map { index(2, it) }.toSet()), PatternKind.LUCKY)

    private val singleLine = BuiltInPattern.SINGLE_LINE.pattern

    @Test
    fun `a called number is marked`() {
        assertTrue(WinRules.isMarked(standard, index(0, 0), called = setOf(14)))
        assertFalse(WinRules.isMarked(standard, index(0, 0), called = setOf(3)))
    }

    @Test
    fun `standard free center is marked`() {
        assertTrue(WinRules.isMarked(standard, CardLayout.CENTER, called = emptySet()))
    }

    @Test
    fun `lucky free cells are never marked`() {
        assertFalse(WinRules.isMarked(lucky, index(0, 0), called = (1..75).toSet()))
        assertFalse(WinRules.isMarked(lucky, index(4, 4), called = (1..75).toSet()))
    }

    @Test
    fun `standard line through the center counts free as marked`() {
        val middleRow = setOf(11, 18, 48, 63)

        val shape = WinRules.completedShape(standard, singleLine, called = middleRow)

        assertEquals((0..4).map { index(2, it) }.toSet(), shape)
    }

    @Test
    fun `nothing is complete until every cell of a shape is marked`() {
        assertNull(WinRules.completedShape(standard, singleLine, called = setOf(11, 18, 48)))
    }

    @Test
    fun `any one shape of single line wins`() {
        val columnO = setOf(61, 62, 63, 64, 65)

        val shape = WinRules.completedShape(standard, singleLine, called = columnO + setOf(14))

        assertEquals((0..4).map { index(it, 4) }.toSet(), shape)
    }

    // Spec 014 AC-21, AC-22: a lucky Card wins only the lucky Pattern of exactly its shape; a regular Card never does.

    @Test
    fun `lucky card wins its exact shape once every number is called`() {
        val numbers = lucky.layout.cells.filterIsInstance<Cell.Number>().map { it.value }.toSet()

        assertEquals(luckyShape.preview, WinRules.completedShape(lucky, luckyShape, numbers))
        assertNull(WinRules.completedShape(lucky, luckyShape, numbers - 35))
    }

    @Test
    fun `lucky card never wins a smaller lucky shape its numbers contain`() {
        assertNull(WinRules.completedShape(lucky, luckyMiddleRow, (1..75).toSet()))
    }

    @Test
    fun `lucky card never wins a regular pattern`() {
        val all = (1..75).toSet()

        BuiltInPattern.entries.forEach { assertNull(WinRules.completedShape(lucky, it.pattern, all), it.name) }
    }

    @Test
    fun `regular card never wins a lucky pattern`() {
        val full = card(*standardRows().also { it[2] = listOf(11, 18, 35, 48, 63) })

        assertNull(WinRules.completedShape(full, luckyMiddleRow, (1..75).toSet()))
        LuckyBuiltInPattern.entries.forEach { assertNull(WinRules.completedShape(standard, it.pattern, (1..75).toSet()), it.name) }
    }

    @Test
    fun `lucky built-in won by a lucky card of its shape`() {
        val plus = LuckyBuiltInPattern.PLUS.pattern
        val card = BingoCard(CardId("p"), GameId("g"), null, luckyLayout(plus.preview), Instant.fromEpochMilliseconds(0), CardKind.LUCKY_NUMBERS)
        val numbers = card.layout.cells.filterIsInstance<Cell.Number>().map { it.value }.toSet()

        assertEquals(plus.preview, WinRules.completedShape(card, plus, numbers))
    }

    // Spec 014 AC-23: on a regular Card only the FREE center counts.

    @Test
    fun `regular card free cell off the center is never marked`() {
        val holed = card(*standardRows().also { it[0] = listOf("F", 16, 31, 46, 61) })
        val topRow = setOf(16, 31, 46, 61)

        assertFalse(WinRules.isMarked(holed, index(0, 0), called = (1..75).toSet()))
        assertTrue(WinRules.isMarked(holed, CardLayout.CENTER, called = emptySet()))
        assertNull(WinRules.completedShape(holed, singleLine, topRow))
    }

    @Test
    fun `blackout on a standard card needs every number`() {
        val numbers = standard.layout.cells.filterIsInstance<Cell.Number>().map { it.value }.toSet()

        assertEquals((0 until 25).toSet(), WinRules.completedShape(standard, BuiltInPattern.BLACKOUT.pattern, numbers))
        assertNull(WinRules.completedShape(standard, BuiltInPattern.BLACKOUT.pattern, numbers - 7))
    }

    @Test
    fun `a draft never completes`() {
        val draft = card(*standardRows().also { it[0] = listOf(null, 16, 31, 46, 61) })

        assertNull(WinRules.completedShape(draft, BuiltInPattern.BLACKOUT.pattern, (1..75).toSet()))
        assertFalse(WinRules.isMarked(draft, index(1, 0), called = setOf(3)))
    }

    @Test
    fun `a flagged draft never completes`() {
        // Every Cell filled, but 99 is out of range in B and 16 is in I twice: a Draft (bingo rules: card kinds).
        val outOfRange = card(*standardRows().also { it[0] = listOf(99, 16, 31, 46, 61) })
        val duplicate = card(*standardRows().also { it[1] = listOf(3, 16, 32, 47, 62) })

        listOf(outOfRange, duplicate).forEach { draft ->
            assertNull(WinRules.completedShape(draft, BuiltInPattern.BLACKOUT.pattern, (1..99).toSet()))
            assertNull(WinRules.completedShape(draft, singleLine, (1..99).toSet()))
        }
    }

    @Test
    fun `a standard card with 25 numbers needs its center called`() {
        val full = card(*standardRows().also { it[2] = listOf(11, 18, 35, 48, 63) })
        val middleRow = setOf(11, 18, 48, 63)

        assertFalse(WinRules.isMarked(full, CardLayout.CENTER, called = middleRow))
        assertNull(WinRules.completedShape(full, singleLine, middleRow))
        assertEquals((0..4).map { index(2, it) }.toSet(), WinRules.completedShape(full, singleLine, middleRow + 35))
    }

    // A custom Pattern (spec 005 AC-29) follows the same rules: one shape, the center allowed in it.

    @Test
    fun `custom shape with the center counts free as marked on a standard card`() {
        val corner = WinPattern(PatternId("p"), PatternName.Custom("Corner and center"), listOf(setOf(index(0, 0), CardLayout.CENTER)))

        assertEquals(setOf(index(0, 0), CardLayout.CENTER), WinRules.completedShape(standard, corner, called = setOf(14)))
    }

    @Test
    fun `custom regular shape never completes on a lucky card`() {
        val center = WinPattern(PatternId("p"), PatternName.Custom("Center"), listOf(setOf(index(1, 1), CardLayout.CENTER)))

        assertNull(WinRules.completedShape(lucky, center, called = (1..75).toSet()))
    }
}
