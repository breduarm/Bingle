package com.beam.bingle.feature.history.presentation

import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Calls
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.core.model.WinRules
import com.beam.bingle.feature.history.domain.FinishedGame
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * Builds the Finished game view from what was kept (spec 004 AC-14 to AC-18). Marks and winning cells
 * come from the shared [WinRules], so the view draws a Card exactly as Play did.
 *
 * Only built-in Patterns are known until spec 005; a win or an active Pattern with another id is left out.
 * A win whose Card or Call is not in the Game can't be shown either, so it is left out too (storage keeps them consistent).
 */
internal object FinishedGameMapper {
    fun toContent(finished: FinishedGame, timeZone: TimeZone): FinishedGameUiState.Content {
        val game = finished.game
        val finishedAt = requireNotNull(game.finishedAt) { "the game must be finished" }
        val position = finished.calls.withIndex().associate { (i, number) -> number to i + 1 }
        fun callUi(number: Int) = FinishedCallUi(position.getValue(number), number, Calls.columnOf(number).name)

        val numbers = finished.cards.withIndex().associate { (i, card) -> card.id to i + 1 }
        val cardsById = finished.cards.associateBy { it.id }
        val known = finished.wins.mapNotNull { win ->
            val card = cardsById[win.cardId] ?: return@mapNotNull null
            val pattern = patternOf(win.patternId) ?: return@mapNotNull null
            if (win.callNumber !in position) return@mapNotNull null
            Triple(win, card, pattern)
        }.sortedWith(
            // Earliest winning Call first; wins on the same Call by Card, then by Pattern (AC-15).
            compareBy(
                { (win) -> position.getValue(win.callNumber) },
                { (_, card) -> numbers.getValue(card.id) },
                { (_, _, pattern) -> builtInOrder(pattern.id) },
            ),
        )

        return FinishedGameUiState.Content(
            nickname = game.nickname,
            date = game.date,
            finishedAt = finishedAt.toLocalDateTime(timeZone),
            wins = known.map { (win, card, pattern) ->
                FinishedWinUi(card.label, numbers.getValue(card.id), pattern.name, callUi(win.callNumber))
            },
            patterns = finished.activePatterns.mapNotNull(::patternOf)
                .sortedBy { builtInOrder(it.id) }
                .map { pattern -> PatternResultUi(pattern.id.value, pattern.name, finished.wins.any { it.patternId == pattern.id }) },
            calls = finished.calls.map(::callUi),
            cards = finished.cards.map { card ->
                val cardWins = known.filter { (_, c) -> c.id == card.id }.mapNotNull { (win, _, pattern) ->
                    // The shape as it was completed: only the Calls up to the winning one count.
                    val calledThen = finished.calls.take(position.getValue(win.callNumber)).toSet()
                    // Null only if storage and the rules disagree: the win stays in the list, without a shape to draw.
                    WinRules.completedShape(card, pattern, calledThen)?.let { CardWinUi(pattern.name, it.sorted()) }
                }
                FinishedCardUi(
                    id = card.id.value,
                    label = card.label,
                    number = numbers.getValue(card.id),
                    isDraft = card.isDraft,
                    cells = cellsUi(card, if (card.isDraft) emptySet() else finished.calls.toSet()),
                    wins = cardWins,
                )
            },
        )
    }

    private fun patternOf(id: PatternId): WinPattern? = BuiltInPattern.of(id)?.pattern

    private fun builtInOrder(id: PatternId): Int = BuiltInPattern.entries.indexOfFirst { it.id == id }

    /** A Draft gets no Calls, so nothing on it is marked: it was never played (spec 003). */
    private fun cellsUi(card: BingoCard, called: Set<Int>): List<FinishedCellUi> = card.layout.cells.mapIndexed { i, cell ->
        FinishedCellUi(
            number = (cell as? Cell.Number)?.value,
            isFree = cell == Cell.Free,
            isMarked = !card.isDraft && WinRules.isMarked(card, i, called),
            column = Column.of(i).name,
            row = i / CardLayout.SIZE_PER_SIDE + 1,
        )
    }
}
