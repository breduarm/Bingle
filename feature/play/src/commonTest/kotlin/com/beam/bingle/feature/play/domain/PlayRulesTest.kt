package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.BuiltInPattern.BLACKOUT
import com.beam.bingle.core.model.BuiltInPattern.FOUR_CORNERS
import com.beam.bingle.core.model.BuiltInPattern.SINGLE_LINE
import com.beam.bingle.core.model.BuiltInPattern.X
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.play.luckyCard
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

    // Spec 010: onTap and onRemove. a's first row is 14 16 31 46 61; b's is 2 16 31 46 66.

    private val aRow = listOf(14, 16, 31, 46, 61)

    @Test
    fun `tapping a number not called records it`() {
        val outcome = PlayRules.onTap(snapshot(calls = listOf(14, 16, 31, 46)), patterns, 61)

        assertEquals(TapOutcome.Call(CallOutcome.Recorded(61, markedCards = 1, newWins = listOf(win(a, SINGLE_LINE, 61)))), outcome)
    }

    @Test
    fun `tapping a called number removes it`() {
        val outcome = PlayRules.onTap(snapshot(calls = listOf(52, 7)), patterns, 52)

        assertEquals(TapOutcome.Removed(52, WinChanges.NONE), outcome)
    }

    @Test
    fun `with every number called a tap removes`() {
        val outcome = PlayRules.onTap(snapshot(calls = (1..75).toList(), active = emptySet()), patterns, 7)

        assertEquals(TapOutcome.Removed(7, WinChanges.NONE), outcome)
    }

    @Test
    fun `removing a winning call removes its win`() {
        val won = win(a, SINGLE_LINE, 61)
        val changes = PlayRules.onRemove(snapshot(calls = aRow, wins = listOf(won)), patterns, 61)

        assertEquals(WinChanges(add = emptyList(), remove = listOf(won)), changes)
    }

    @Test
    fun `removing an earlier call of the winning shape removes the win`() {
        val won = win(a, SINGLE_LINE, 61)
        val changes = PlayRules.onRemove(snapshot(calls = aRow, wins = listOf(won)), patterns, 14)

        assertEquals(WinChanges(add = emptyList(), remove = listOf(won)), changes)
    }

    @Test
    fun `a win that still holds is kept`() {
        val won = win(a, SINGLE_LINE, 61)
        val changes = PlayRules.onRemove(snapshot(calls = listOf(3) + aRow, wins = listOf(won)), patterns, 3)

        assertEquals(WinChanges.NONE, changes)
    }

    @Test
    fun `a reopened pattern another card completes wins with the latest call`() {
        // a won Single line with 61; b completed its own first row with 66 later, not announced (spec 003 AC-28).
        val won = win(a, SINGLE_LINE, 61)
        val changes = PlayRules.onRemove(snapshot(calls = aRow + listOf(2, 66, 7), wins = listOf(won)), patterns, 14)

        val bWin = win(b, SINGLE_LINE, 7)
        assertEquals(WinChanges(add = listOf(bWin), remove = listOf(won)), changes)
    }

    @Test
    fun `an inactive pattern is not won by a removal`() {
        val won = win(a, SINGLE_LINE, 61)
        val changes = PlayRules.onRemove(snapshot(calls = aRow + listOf(2, 66), active = setOf(SINGLE_LINE), wins = listOf(won)).copy(activePatterns = emptySet()), patterns, 14)

        assertEquals(WinChanges(add = emptyList(), remove = listOf(won)), changes)
    }

    @Test
    fun `removing the only call adds nothing`() {
        assertEquals(WinChanges.NONE, PlayRules.onRemove(snapshot(calls = listOf(7)), patterns, 7))
    }

    @Test
    fun `removing a number not called changes nothing`() {
        assertEquals(WinChanges.NONE, PlayRules.onRemove(snapshot(calls = listOf(7)), patterns, 52))
    }

    // A won Card that completes the Pattern again by a shape only it has: a's column O is 61 to 65, its column B is
    // 14 3 11 1 7 (b's are 66 to 70 and 2 4 5 6 8). 52 is on no Card.

    @Test
    fun `a win whose shape lost an earlier call is won again by another shape with the latest call`() {
        // a won Single line with its first row on 61; its column O was completed on 65, not announced.
        val won = win(a, SINGLE_LINE, 61)
        val calls = aRow + listOf(62, 63, 64, 65, 52)
        val changes = PlayRules.onRemove(snapshot(calls = calls, wins = listOf(won)), patterns, 14)

        assertEquals(WinChanges(add = listOf(win(a, SINGLE_LINE, 52)), remove = listOf(won)), changes)
    }

    @Test
    fun `a win whose winning call is removed is won again by another shape with the latest call`() {
        val won = win(a, SINGLE_LINE, 61)
        val calls = aRow + listOf(3, 11, 1, 7, 52)
        val changes = PlayRules.onRemove(snapshot(calls = calls, wins = listOf(won)), patterns, 61)

        assertEquals(WinChanges(add = listOf(win(a, SINGLE_LINE, 52)), remove = listOf(won)), changes)
    }

    @Test
    fun `a win that no longer holds at its call is not re-won while another card holds the pattern`() {
        // a and b both won Single line; removing 14 breaks a's row only. The Pattern stays won by b (spec 003 AC-28).
        val aWon = win(a, SINGLE_LINE, 61)
        val bWon = win(b, SINGLE_LINE, 66)
        val calls = aRow + listOf(2, 66, 17, 18, 19, 20)
        val changes = PlayRules.onRemove(snapshot(calls = calls, wins = listOf(aWon, bWon)), patterns, 14)

        assertEquals(WinChanges(add = emptyList(), remove = listOf(aWon)), changes)
    }

    // Spec 014: lucky Cards win only the lucky Pattern of exactly their shape.

    private val plus = LuckyBuiltInPattern.PLUS.pattern
    private val withLucky = patterns + LuckyBuiltInPattern.entries.map { it.pattern }

    // AC-21, AC-24
    @Test
    fun `a lucky card wins its lucky pattern on its last number with every same shape card`() {
        val one = luckyCard("one", plus.preview)
        val two = luckyCard("two", plus.preview) // same numbers: both win on the same Call
        val calls = one.numbers().sorted()
        val state = PlaySnapshot(listOf(a, one, two), calls.dropLast(1), setOf(plus.id, SINGLE_LINE.id), emptyList())

        val outcome = recorded(PlayRules.onCall(state, withLucky, calls.last()))

        assertEquals(listOf(Win(one.id, plus.id, calls.last()), Win(two.id, plus.id, calls.last())), outcome.newWins)
    }

    // AC-21
    @Test
    fun `a regular card never wins a lucky pattern even when it completes the shape`() {
        val called = a.numbers().toList()
        val state = PlaySnapshot(listOf(a), called.dropLast(1), setOf(plus.id), emptyList())

        assertEquals(emptyList(), recorded(PlayRules.onCall(state, withLucky, called.last())).newWins)
    }

    // AC-22
    @Test
    fun `a lucky card never wins a regular pattern`() {
        val line = luckyCard("line", (0 until 5).toSet()) // the whole top row
        val state = PlaySnapshot(listOf(line), line.numbers().toList().dropLast(1), setOf(SINGLE_LINE.id), emptyList())

        assertEquals(emptyList(), recorded(PlayRules.onCall(state, withLucky, line.numbers().last())).newWins)
    }

    // AC-21: a lucky Card of a bigger shape that contains "+" never wins "+".
    @Test
    fun `a lucky card of another shape never wins even when it contains the shape`() {
        val bigger = luckyCard("bigger", plus.preview + 0)
        val state = PlaySnapshot(listOf(bigger), bigger.numbers().toList(), setOf(plus.id), emptyList())

        assertEquals(WinChanges.NONE, PlayRules.reconcile(state, withLucky))
    }
}

