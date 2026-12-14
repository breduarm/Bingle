package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.BuiltInPattern.BLACKOUT
import com.beam.bingle.core.model.BuiltInPattern.FOUR_CORNERS
import com.beam.bingle.core.model.BuiltInPattern.SINGLE_LINE
import com.beam.bingle.core.model.BuiltInPattern.X
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.play.numbers
import com.beam.bingle.feature.play.row
import com.beam.bingle.feature.play.standardRows
import com.beam.bingle.feature.play.testCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayRulesTest {
    private val patterns = BuiltInPattern.entries.map { it.pattern }

    /** Standard: B 14 3 11 1 7 · I 16–20 · N 31 32 F 33 34 · G 46–50 · O 61–65. */
    private val a = testCard("a")

    /** Standard, sharing I, N and G with [a]: B 2 4 5 6 8 · O 66–70. */
    private val b = testCard(
        "b",
        listOf(2, 16, 31, 46, 66),
        listOf(4, 17, 32, 47, 67),
        listOf(5, 18, "F", 48, 68),
        listOf(6, 19, 33, 49, 69),
        listOf(8, 20, 34, 50, 70),
    )

    /** A Draft (one empty Cell) that holds the same I column as [a]. */
    private val draft = testCard("d", *standardRows().also { it[0] = listOf(null, 16, 31, 46, 61) })

    private fun snapshot(
        vararg cards: BingoCard = arrayOf(a, b),
        calls: List<Int> = emptyList(),
        active: Set<BuiltInPattern> = setOf(SINGLE_LINE),
        wins: List<Win> = emptyList(),
    ) = PlaySnapshot(cards.toList(), calls, active.map { it.id }.toSet(), wins)

    private fun win(card: BingoCard, pattern: BuiltInPattern, call: Int) = Win(card.id, pattern.id, call)

    private fun recorded(outcome: CallOutcome): CallOutcome.Recorded {
        assertTrue(outcome is CallOutcome.Recorded, "expected Recorded, got $outcome")
        return outcome
    }

    // onCall

    @Test
    fun `0 and 76 to 99 are out of range`() {
        listOf(0, 76, 99).forEach { assertEquals(CallOutcome.OutOfRange, PlayRules.onCall(snapshot(), patterns, it)) }
    }

    @Test
    fun `a repeated number is already called`() {
        assertEquals(CallOutcome.AlreadyCalled(7), PlayRules.onCall(snapshot(calls = listOf(52, 7)), patterns, 7))
    }

    @Test
    fun `after 75 calls every number is called`() {
        assertEquals(CallOutcome.AllCalled, PlayRules.onCall(snapshot(calls = (1..75).toList()), patterns, 7))
    }

    @Test
    fun `counts marked cards and zero when on none and never a draft`() {
        val s = snapshot(a, b, draft)

        assertEquals(2, recorded(PlayRules.onCall(s, patterns, 16)).markedCards)
        assertEquals(1, recorded(PlayRules.onCall(s, patterns, 14)).markedCards)
        assertEquals(0, recorded(PlayRules.onCall(s, patterns, 75)).markedCards)
    }

    @Test
    fun `a call with no win records the number only`() {
        assertEquals(CallOutcome.Recorded(number = 75, markedCards = 0, newWins = emptyList()), PlayRules.onCall(snapshot(), patterns, 75))
    }

    @Test
    fun `completing an active pattern wins it with that call`() {
        val s = snapshot(calls = (a.row(0) - 61).toList())

        assertEquals(listOf(win(a, SINGLE_LINE, 61)), recorded(PlayRules.onCall(s, patterns, 61)).newWins)
    }

    @Test
    fun `no win for an inactive pattern`() {
        val s = snapshot(calls = (a.row(0) - 61).toList(), active = setOf(BLACKOUT))

        assertEquals(emptyList(), recorded(PlayRules.onCall(s, patterns, 61)).newWins)
    }

    @Test
    fun `a won pattern is not announced again`() {
        val s = snapshot(calls = (a.row(0) - 61).toList() + 66, wins = listOf(win(b, SINGLE_LINE, 66)))

        assertEquals(emptyList(), recorded(PlayRules.onCall(s, patterns, 61)).newWins)
    }

    @Test
    fun `one call can win several cards`() {
        val s = snapshot(calls = listOf(16, 17, 18, 19))

        assertEquals(listOf(win(a, SINGLE_LINE, 20), win(b, SINGLE_LINE, 20)), recorded(PlayRules.onCall(s, patterns, 20)).newWins)
    }

    @Test
    fun `one call can win several patterns on one card`() {
        // Column B of card a and its four corners both need 7.
        val s = snapshot(calls = listOf(14, 3, 11, 1, 61, 65), active = setOf(SINGLE_LINE, FOUR_CORNERS))

        assertEquals(
            setOf(win(a, SINGLE_LINE, 7), win(a, FOUR_CORNERS, 7)),
            recorded(PlayRules.onCall(s, patterns, 7)).newWins.toSet(),
        )
    }

    @Test
    fun `a draft never wins`() {
        val s = snapshot(draft, calls = listOf(16, 17, 18, 19))

        assertEquals(emptyList(), recorded(PlayRules.onCall(s, patterns, 20)).newWins)
    }

    @Test
    fun `an active pattern missing from the catalog is ignored`() {
        val s = PlaySnapshot(listOf(a), calls = (a.row(0) - 61).toList(), activePatterns = setOf(PatternId("deleted")), wins = emptyList())

        assertEquals(emptyList(), recorded(PlayRules.onCall(s, patterns, 61)).newWins)
    }

    @Test
    fun `36 cards are all marked and all win together`() {
        val cards = List(36) { testCard("c$it", createdAt = it.toLong()) }
        val s = snapshot(*cards.toTypedArray(), calls = listOf(16, 17, 18, 19))

        val outcome = recorded(PlayRules.onCall(s, patterns, 20))

        assertEquals(36, outcome.markedCards)
        assertEquals(cards.map { win(it, SINGLE_LINE, 20) }, outcome.newWins)
    }

    // reconcile

    @Test
    fun `nothing changes without calls`() {
        assertTrue(PlayRules.reconcile(snapshot(), patterns).isEmpty)
    }

    @Test
    fun `activating a pattern a card already completes wins with the latest call`() {
        val s = snapshot(calls = a.row(0).toList() + 75, active = setOf(SINGLE_LINE))

        assertEquals(WinChanges(add = listOf(win(a, SINGLE_LINE, 75)), remove = emptyList()), PlayRules.reconcile(s, patterns))
    }

    @Test
    fun `an edited card that now completes wins on reconcile`() {
        // Card a was edited so that its first row is now 2 4 … : numbers already called.
        val edited = testCard("a", *standardRows().also { it[0] = listOf(2, 21, 36, 51, 66) })
        val s = snapshot(edited, calls = listOf(2, 21, 36, 51, 66, 9))

        assertEquals(listOf(win(edited, SINGLE_LINE, 9)), PlayRules.reconcile(s, patterns).add)
    }

    @Test
    fun `an edited card that no longer completes loses its win`() {
        val edited = testCard("a", *standardRows().also { it[0] = listOf(2, 16, 31, 46, 61) })
        val s = snapshot(edited, calls = a.row(0).toList(), wins = listOf(win(a, SINGLE_LINE, 61)))

        assertEquals(WinChanges(add = emptyList(), remove = listOf(win(a, SINGLE_LINE, 61))), PlayRules.reconcile(s, patterns))
    }

    @Test
    fun `a card that became a draft loses its win`() {
        val nowDraft = testCard("a", *standardRows().also { it[4] = listOf(null, 20, 34, 50, 65) })
        val s = snapshot(nowDraft, calls = a.row(0).toList(), wins = listOf(win(a, SINGLE_LINE, 61)))

        assertEquals(listOf(win(a, SINGLE_LINE, 61)), PlayRules.reconcile(s, patterns).remove)
    }

    @Test
    fun `a removed win reopens the pattern for another card`() {
        val edited = testCard("a", *standardRows().also { it[0] = listOf(9, 16, 31, 46, 61) })
        val s = snapshot(edited, b, calls = listOf(14, 16, 31, 46, 61, 66, 2, 4, 5, 6, 8), wins = listOf(win(a, SINGLE_LINE, 61)))

        val changes = PlayRules.reconcile(s, patterns)

        assertEquals(listOf(win(a, SINGLE_LINE, 61)), changes.remove)
        assertEquals(listOf(win(b, SINGLE_LINE, 8)), changes.add)
    }

    @Test
    fun `a won pattern gains no new wins on reconcile`() {
        val s = snapshot(calls = a.row(0).toList() + b.row(0), wins = listOf(win(a, SINGLE_LINE, 61)))

        assertTrue(PlayRules.reconcile(s, patterns).isEmpty)
    }

    @Test
    fun `deactivating a won pattern keeps its wins`() {
        val s = snapshot(calls = a.numbers().toList(), active = emptySet(), wins = listOf(win(a, X, 50)))

        assertTrue(PlayRules.reconcile(s, patterns).isEmpty)
    }

    @Test
    fun `a win of a pattern missing from the catalog is kept`() {
        val s = PlaySnapshot(listOf(a), calls = listOf(7), activePatterns = emptySet(), wins = listOf(Win(a.id, PatternId("deleted"), 7)))

        assertTrue(PlayRules.reconcile(s, patterns).isEmpty)
    }

    @Test
    fun `a pattern is won when it has a win`() {
        val s = snapshot(wins = listOf(win(a, X, 7)))

        assertTrue(PlayRules.isWon(s, X.id))
        assertFalse(PlayRules.isWon(s, SINGLE_LINE.id))
    }

    // Spec 005: a custom Pattern's shape changed (AC-23)

    @Test
    fun `a changed shape removes wins that no longer hold and adds new ones`() {
        val id = PatternId("p")
        fun custom(shape: Set<Int>) = WinPattern(id, PatternName.Custom("Row"), listOf(shape))
        // Card a's top row is called; card b's second row (4 17 32 47 67) is called too.
        val s = PlaySnapshot(listOf(a, b), a.row(0).toList() + listOf(4, 17, 32, 47, 67), setOf(id), listOf(Win(a.id, id, 61)))

        val changes = PlayRules.reconcile(s, patterns + custom(setOf(5, 6, 7, 8, 9)))

        assertEquals(listOf(Win(a.id, id, 61)), changes.remove)
        assertEquals(listOf(Win(b.id, id, 67)), changes.add)
    }
}
