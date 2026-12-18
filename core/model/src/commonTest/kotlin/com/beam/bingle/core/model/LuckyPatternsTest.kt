package com.beam.bingle.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

/** Spec 014 AC-11, AC-13, AC-14. */
class LuckyPatternsTest {
    private val plusShape = LuckyBuiltInPattern.PLUS.pattern.preview
    private val pair = setOf(index(0, 0), index(0, 1))
    private val customPair = WinPattern(PatternId("pair"), PatternName.Custom("Pair"), listOf(pair), PatternKind.LUCKY)
    private val regularPair = WinPattern(PatternId("rpair"), PatternName.Custom("Pair"), listOf(pair))
    private val library = LuckyBuiltInPattern.entries.map { it.pattern } + customPair + regularPair

    private fun lucky(id: String, shape: Set<Int>, draft: Boolean = false) = BingoCard(
        id = CardId(id),
        gameId = GameId("g"),
        label = null,
        layout = luckyLayout(shape, draft),
        createdAt = Instant.fromEpochMilliseconds(0),
        kind = CardKind.LUCKY_NUMBERS,
    )

    @Test
    fun `shape of a lucky card is its numbered cells`() {
        assertEquals(plusShape, LuckyPatterns.shapeOf(lucky("a", plusShape)))
    }

    @Test
    fun `find by shape looks only at lucky patterns`() {
        assertEquals(customPair, LuckyPatterns.findByShape(pair, library))
        assertEquals(LuckyBuiltInPattern.PLUS.pattern, LuckyPatterns.findByShape(plusShape, library))
        assertNull(LuckyPatterns.findByShape(setOf(index(4, 4)), library))
        assertNull(LuckyPatterns.findByShape(pair, listOf(regularPair)))
    }

    @Test
    fun `a game's lucky patterns come from its valid lucky cards once each in library order`() {
        val cards = listOf(lucky("a", pair), lucky("b", plusShape), lucky("c", pair))

        assertEquals(listOf(LuckyBuiltInPattern.PLUS.pattern, customPair), LuckyPatterns.forGame(cards, wins = emptyList(), library))
    }

    @Test
    fun `regular cards and drafts bring no lucky pattern`() {
        val regular = lucky("r", plusShape).copy(kind = CardKind.REGULAR)
        val draft = lucky("d", pair, draft = true)

        assertEquals(emptyList(), LuckyPatterns.forGame(listOf(regular, draft), wins = emptyList(), library))
    }

    @Test
    fun `a shape no card has any more leaves the game unless it is won`() {
        val cards = listOf(lucky("a", plusShape))
        val won = listOf(Win(CardId("gone"), customPair.id, callNumber = 5))

        assertEquals(listOf(LuckyBuiltInPattern.PLUS.pattern), LuckyPatterns.forGame(cards, emptyList(), library))
        assertEquals(listOf(LuckyBuiltInPattern.PLUS.pattern, customPair), LuckyPatterns.forGame(cards, won, library))
    }

    @Test
    fun `a shape missing from the library brings nothing`() {
        assertEquals(emptyList(), LuckyPatterns.forGame(listOf(lucky("a", setOf(index(4, 4)))), emptyList(), library))
    }
}

/** A lucky layout with a number in each cell of [shape] and FREE elsewhere; [draft] adds an out-of-range number. */
internal fun luckyLayout(shape: Set<Int>, draft: Boolean = false): CardLayout = CardLayout(
    List(CardLayout.CELL_COUNT) { i ->
        when {
            draft && i == shape.first() -> Cell.Number(99)
            i in shape -> Cell.Number(Column.of(i).range.first + i / CardLayout.SIZE_PER_SIDE)
            else -> Cell.Free
        }
    },
)
