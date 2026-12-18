package com.beam.bingle.feature.history.presentation

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.BuiltInPattern.FOUR_CORNERS
import com.beam.bingle.core.model.BuiltInPattern.SINGLE_LINE
import com.beam.bingle.core.model.BuiltInPattern.X
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.history.GAME
import com.beam.bingle.feature.history.domain.FinishedGame
import com.beam.bingle.feature.history.standardRows
import com.beam.bingle.feature.history.testCard
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class FinishedGameMapperTest {
    /** Standard: B 14 3 11 1 7 · I 16–20 · N 31 32 F 33 34 · G 46–50 · O 61–65. */
    private val a = testCard("a", createdAt = 1)
    private val draft = testCard("d", *standardRows().also { it[0] = listOf(null, 16, 31, 46, 61) }, createdAt = 2)
    private val b = testCard("b", label = "Blue 42", createdAt = 3)

    /** 2026-12-14 21:30 UTC. */
    private val finishedAt = Instant.parse("2026-12-14T21:30:00Z")
    private val game = Game(GameId(GAME), "Friday at St. Mary's", LocalDate(2026, 12, 12), Instant.fromEpochMilliseconds(0), finishedAt)

    /** Row 3 of [a] and [b] (1 19 33 49 64) is complete on 64; X on [a] needs both diagonals. */
    private val calls = listOf(52, 1, 19, 33, 49, 64, 14, 17, 65, 61, 47, 7)

    private fun finished(
        cards: List<BingoCard> = listOf(a, draft, b),
        calls: List<Int> = this.calls,
        patterns: Set<PatternId> = setOf(X.id, SINGLE_LINE.id),
        wins: List<Win> = emptyList(),
        customPatterns: List<WinPattern> = emptyList(),
    ) = FinishedGame(game, cards, calls, patterns, wins, customPatterns)

    private fun content(f: FinishedGame = finished(), zone: TimeZone = TimeZone.UTC) = FinishedGameMapper.toContent(f, zone)

    // AC-14
    @Test
    fun `header shows nickname date and finish time in the time zone`() {
        val utc = content()
        val lima = content(zone = TimeZone.of("America/Lima"))

        assertEquals("Friday at St. Mary's", utc.nickname)
        assertEquals(LocalDate(2026, 12, 12), utc.date)
        assertEquals(LocalDateTime(2026, 12, 14, 21, 30), utc.finishedAt)
        assertEquals(LocalDateTime(2026, 12, 14, 16, 30), lima.finishedAt)
    }

    // AC-15
    @Test
    fun `wins ordered by winning call with card and letter`() {
        val wins = content(
            finished(wins = listOf(Win(a.id, X.id, 7), Win(b.id, SINGLE_LINE.id, 64), Win(a.id, SINGLE_LINE.id, 64))),
        ).wins

        assertEquals(
            listOf(
                FinishedWinUi(null, 1, PatternName.BuiltIn(SINGLE_LINE), FinishedCallUi(6, 64, "O")),
                FinishedWinUi("Blue 42", 3, PatternName.BuiltIn(SINGLE_LINE), FinishedCallUi(6, 64, "O")),
                FinishedWinUi(null, 1, PatternName.BuiltIn(X), FinishedCallUi(12, 7, "B")),
            ),
            wins,
        )
    }

    @Test
    fun `two wins on one call are two entries`() {
        val wins = content(finished(wins = listOf(Win(b.id, SINGLE_LINE.id, 64), Win(a.id, SINGLE_LINE.id, 64)))).wins

        assertEquals(listOf(1, 3), wins.map { it.cardNumber })
        assertTrue(wins.all { it.call == FinishedCallUi(6, 64, "O") })
    }

    @Test
    fun `no wins says no bingo`() {
        assertTrue(content().wins.isEmpty())
    }

    // AC-16
    @Test
    fun `calls numbered in call order with letters`() {
        val shown = content().calls

        assertEquals((1..calls.size).toList(), shown.map { it.position })
        assertEquals(calls, shown.map { it.number })
        assertEquals(FinishedCallUi(1, 52, "G"), shown.first())
        assertEquals(FinishedCallUi(12, 7, "B"), shown.last())
    }

    // AC-17
    @Test
    fun `cards keep list order and card n`() {
        val cards = content().cards

        assertEquals(listOf("a", "d", "b"), cards.map { it.id })
        assertEquals(listOf(1, 2, 3), cards.map { it.number })
        assertEquals(listOf(null, null, "Blue 42"), cards.map { it.label })
    }

    @Test
    fun `marks follow the calls and kinds`() {
        val card = content().cards.first { it.id == "a" }

        assertTrue(card.cells[12].isFree && card.cells[12].isMarked) // FREE center of a standard Card
        assertTrue(card.cells[0].isMarked) // 14 was called
        assertFalse(card.cells[1].isMarked) // 16 was not
        assertEquals(FinishedCellUi(14, false, true, "B", 1), card.cells[0])
    }

    @Test
    fun `winning cells per win`() {
        val card = content(finished(wins = listOf(Win(a.id, SINGLE_LINE.id, 64), Win(a.id, X.id, 7)))).cards.first { it.id == "a" }

        assertEquals(
            listOf(
                CardWinUi(PatternName.BuiltIn(SINGLE_LINE), listOf(15, 16, 17, 18, 19)),
                CardWinUi(PatternName.BuiltIn(X), listOf(0, 4, 6, 8, 12, 16, 18, 20, 24)),
            ),
            card.wins,
        )
    }

    @Test
    fun `drafts are unmarked and flagged not played`() {
        val shown = content().cards.first { it.id == "d" }

        assertTrue(shown.isDraft)
        assertTrue(shown.cells.none { it.isMarked })
        assertEquals(FinishedCellUi(null, false, false, "B", 1), shown.cells[0]) // the empty cell, as saved
        assertTrue(shown.wins.isEmpty())
        assertFalse(content().cards.first { it.id == "a" }.isDraft)
    }

    @Test
    fun `wins whose card or call is missing are left out`() {
        val shown = content(
            finished(wins = listOf(Win(a.id, SINGLE_LINE.id, 64), Win(a.id, X.id, 75), Win(CardId("gone"), X.id, 7))),
        )

        assertEquals(listOf(64), shown.wins.map { it.call.number })
        assertEquals(listOf(PatternName.BuiltIn(SINGLE_LINE)), shown.cards.first { it.id == "a" }.wins.map { it.patternName })
    }

    // AC-18
    @Test
    fun `active patterns show won or not won`() {
        val patterns = content(
            finished(patterns = setOf(X.id, SINGLE_LINE.id, FOUR_CORNERS.id), wins = listOf(Win(a.id, SINGLE_LINE.id, 64))),
        ).patterns

        assertEquals(
            listOf(
                PatternResultUi("single_line", PatternName.BuiltIn(SINGLE_LINE), isWon = true),
                PatternResultUi("four_corners", PatternName.BuiltIn(FOUR_CORNERS), isWon = false),
                PatternResultUi("x", PatternName.BuiltIn(X), isWon = false),
            ),
            patterns,
        )
    }

    @Test
    fun `a pattern that is neither built-in nor copied is left out`() {
        val shown = content(finished(patterns = setOf(PatternId("custom-1"), X.id), wins = listOf(Win(a.id, PatternId("custom-1"), 64))))

        assertEquals(listOf("x"), shown.patterns.map { it.id })
        assertTrue(shown.wins.isEmpty())
    }

    // Spec 005 AC-26: custom Patterns come from the copy made when the Game was finished

    private val row3 = setOf(15, 16, 17, 18, 19)
    private fun custom(id: String, name: String, shape: Set<Int>) = WinPattern(PatternId(id), PatternName.Custom(name), listOf(shape))

    @Test
    fun `custom wins show the copied name and shape`() {
        val stripe = custom("p1", "Stripe", row3)

        val shown = content(finished(patterns = setOf(PatternId("p1")), wins = listOf(Win(a.id, PatternId("p1"), 64)), customPatterns = listOf(stripe)))

        assertEquals(listOf(FinishedWinUi(null, 1, PatternName.Custom("Stripe"), FinishedCallUi(6, 64, "O"))), shown.wins)
        assertEquals(listOf(CardWinUi(PatternName.Custom("Stripe"), row3.sorted())), shown.cards.first { it.id == "a" }.wins)
        assertEquals(listOf(PatternResultUi("p1", PatternName.Custom("Stripe"), isWon = true)), shown.patterns)
    }

    @Test
    fun `custom patterns follow the built-ins by name ignoring case`() {
        val shown = content(
            finished(
                patterns = setOf(PatternId("b"), PatternId("a"), X.id),
                customPatterns = listOf(custom("b", "Banana", setOf(0, 6)), custom("a", "apple", setOf(1, 2))),
            ),
        )

        assertEquals(listOf("x", "a", "b"), shown.patterns.map { it.id })
    }

    @Test
    fun `a won pattern deleted before the finish still shows its win`() {
        // Not active any more (the delete removed it), but its win and its copy were kept.
        val shown = content(
            finished(patterns = setOf(X.id), wins = listOf(Win(a.id, PatternId("gone"), 64)), customPatterns = listOf(custom("gone", "Old row", row3))),
        )

        assertEquals(listOf(PatternName.Custom("Old row")), shown.wins.map { it.patternName })
        assertEquals(listOf("x"), shown.patterns.map { it.id })
    }

    // Spec 014 AC-28: lucky Cards and lucky wins carry the tag; Cards are numbered within their kind.

    /** A lucky "+" Card: 31 32 down N, 1 19 F 49 64 across row 3, 33 34 down N. */
    private val lucky = testCard(
        "l",
        listOf("F", "F", 31, "F", "F"),
        listOf("F", "F", 32, "F", "F"),
        listOf(1, 19, "F", 49, 64),
        listOf("F", "F", 33, "F", "F"),
        listOf("F", "F", 34, "F", "F"),
        createdAt = 4,
        kind = CardKind.LUCKY_NUMBERS,
    )
    private val plus = LuckyBuiltInPattern.PLUS.pattern

    @Test
    fun `lucky cards and wins are tagged and numbered among lucky cards`() {
        val c = content(
            finished(
                cards = listOf(a, lucky, b),
                calls = calls + listOf(31, 32, 34),
                patterns = setOf(SINGLE_LINE.id, plus.id),
                wins = listOf(Win(lucky.id, plus.id, 34)),
            ),
        )

        assertEquals(listOf("a", "b", "l"), c.cards.map { it.id })
        assertEquals(listOf(1, 2, 1), c.cards.map { it.number })
        assertEquals(listOf(false, false, true), c.cards.map { it.isLuckyNumbers })
        assertEquals(listOf(true), c.cards.last().wins.map { it.isLucky })
        assertEquals(plus.preview.sorted(), c.cards.last().wins.single().winningCells)
        assertEquals(listOf(true), c.wins.map { it.isLuckyPattern })
        assertEquals(listOf(1), c.wins.map { it.cardNumber })
        assertEquals(listOf(false, true), c.patterns.map { it.isLucky })
        assertEquals(PatternName.Custom("+"), c.patterns.last().name)
    }

    @Test
    fun `a custom lucky pattern copied at finish is shown after the regular ones`() {
        val pair = WinPattern(PatternId("pair"), PatternName.Custom("Pair"), listOf(setOf(0, 1)), PatternKind.LUCKY)
        val kite = WinPattern(PatternId("kite"), PatternName.Custom("Kite"), listOf(setOf(0, 6, 12)))

        val c = content(finished(patterns = setOf(pair.id, kite.id, X.id), customPatterns = listOf(pair, kite)))

        assertEquals(listOf("x", "kite", "pair"), c.patterns.map { it.id })
    }
}

