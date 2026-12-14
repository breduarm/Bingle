package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.Calls
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.core.model.WinRules

/**
 * The decisions Play makes (spec 003), pure. Marks come from [WinRules]; this decides what a Call
 * records and which wins a change adds or removes.
 *
 * Only a Pattern that is active and not yet won can gain wins (AC-24, AC-28), so every win it emits is
 * for a (Card, Pattern) that has none: storage rejects a duplicate.
 */
internal object PlayRules {
    fun onCall(snapshot: PlaySnapshot, patterns: List<WinPattern>, number: Int): CallOutcome {
        if (!Calls.isValid(number)) return CallOutcome.OutOfRange
        if (snapshot.calls.size >= Calls.COUNT) return CallOutcome.AllCalled
        if (number in snapshot.calls) return CallOutcome.AlreadyCalled(number)

        val called = snapshot.calls.toSet() + number
        val playable = snapshot.playableCards()
        return CallOutcome.Recorded(
            number = number,
            markedCards = playable.count { card -> card.layout.cells.any { it == Cell.Number(number) } },
            newWins = newWins(snapshot, patterns, playable, called, winningCall = number, alreadyWon = snapshot.wonPatterns()),
        )
    }

    /**
     * After the active Patterns or the Cards change (AC-29, AC-31, AC-32):
     * - removes each win whose Card no longer completes its Pattern (a deleted Card's wins are already
     *   gone with it). A win is never removed only because its Pattern is inactive (AC-9), nor when its
     *   Pattern is not in the catalog (e.g. a deleted custom Pattern).
     * - then adds wins, with the latest Call, for active Patterns that are still not won.
     */
    fun reconcile(snapshot: PlaySnapshot, patterns: List<WinPattern>): WinChanges {
        val latest = snapshot.calls.lastOrNull() ?: return WinChanges.NONE
        val called = snapshot.calls.toSet()
        val cardsById = snapshot.cards.associateBy { it.id }
        val patternsById = patterns.associateBy { it.id }

        val remove = snapshot.wins.filter { win ->
            val card = cardsById[win.cardId]
            val pattern = patternsById[win.patternId]
            card != null && pattern != null && WinRules.completedShape(card, pattern, called) == null
        }
        val stillWon = (snapshot.wins - remove.toSet()).map { it.patternId }.toSet()
        val add = newWins(snapshot, patterns, snapshot.playableCards(), called, winningCall = latest, alreadyWon = stillWon)
        return WinChanges(add = add, remove = remove)
    }

    /** A Pattern is won once any Card has won it (AC-24). */
    fun isWon(snapshot: PlaySnapshot, pattern: PatternId): Boolean = snapshot.wins.any { it.patternId == pattern }

    private fun newWins(
        snapshot: PlaySnapshot,
        patterns: List<WinPattern>,
        playable: List<BingoCard>,
        called: Set<Int>,
        winningCall: Int,
        alreadyWon: Set<PatternId>,
    ): List<Win> = patterns
        .filter { it.id in snapshot.activePatterns && it.id !in alreadyWon }
        .flatMap { pattern ->
            playable
                .filter { WinRules.completedShape(it, pattern, called) != null }
                .map { Win(it.id, pattern.id, winningCall) }
        }

    private fun PlaySnapshot.playableCards(): List<BingoCard> = cards.filterNot { it.isDraft }

    private fun PlaySnapshot.wonPatterns(): Set<PatternId> = wins.map { it.patternId }.toSet()
}
