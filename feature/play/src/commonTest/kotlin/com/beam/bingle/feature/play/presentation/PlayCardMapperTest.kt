package com.beam.bingle.feature.play.presentation

import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.BuiltInPattern.FOUR_CORNERS
import com.beam.bingle.core.model.BuiltInPattern.SINGLE_LINE
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win
import com.beam.bingle.feature.play.domain.PlaySnapshot
import com.beam.bingle.feature.play.luckyCard
import com.beam.bingle.feature.play.numbers
import com.beam.bingle.feature.play.row
import com.beam.bingle.feature.play.standardRows
import com.beam.bingle.feature.play.testCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Spec 013: which Cells of a Card glow gold (AC-17 to AC-19, AC-21). Card layout: see `standardRows`. */
class PlayCardMapperTest {
    private val a = testCard("a")
    private val b = testCard("b")
    private val patterns = BuiltInPattern.entries.map { it.pattern }
    private val topRow = (0..4).toList()

    private fun mapper(calls: List<Int>, wins: List<Win>) =
        PlayCardMapper(PlaySnapshot(listOf(a, b), calls, setOf(SINGLE_LINE.id, FOUR_CORNERS.id), wins), patterns)

    // AC-17, AC-18: the union of every won shape, a shared Cell once.
    @Test
    fun `won cells are the union of the card's won shapes`() {
        val calls = a.row(0).toList() + listOf(7, 65) // top row, then the bottom corners
        val wins = listOf(Win(a.id, SINGLE_LINE.id, a.row(0).last()), Win(a.id, FOUR_CORNERS.id, 65))

        val card = mapper(calls, wins).cardUi(a)

        assertEquals(topRow + listOf(20, 24), card.wonCells)
    }

    @Test
    fun `a card with no win has no won cells`() {
        val card = mapper(a.row(0).toList(), listOf(Win(a.id, SINGLE_LINE.id, a.row(0).last()))).cardUi(b)

        assertTrue(card.wonCells.isEmpty())
        assertTrue(card.cells.none { it.isWon })
    }

    // AC-19: the glow follows the stored wins, so a removed win stops glowing.
    @Test
    fun `a removed win leaves no won cells`() {
        assertTrue(mapper(a.row(0).toList(), wins = emptyList()).cardUi(a).wonCells.isEmpty())
    }

    // A win glows with the shape that won it, not one completed after it.
    @Test
    fun `won cells are the shape at the winning call`() {
        val calls = a.row(0).toList() + a.row(1).toList()
        val wins = listOf(Win(a.id, SINGLE_LINE.id, a.row(0).last()))

        assertEquals(topRow, mapper(calls, wins).cardUi(a).wonCells)
    }

    // Edge case of spec 010: a deleted custom Pattern's shape is unknown, so it can't glow.
    @Test
    fun `a win of an unknown pattern is skipped`() {
        val wins = listOf(Win(a.id, PatternId("gone"), a.row(0).last()))

        assertTrue(mapper(a.row(0).toList(), wins).cardUi(a).wonCells.isEmpty())
    }

    // AC-21: screen readers say "won".
    @Test
    fun `won cells are flagged on the cells`() {
        val card = mapper(a.row(0).toList(), listOf(Win(a.id, SINGLE_LINE.id, a.row(0).last()))).cardUi(a)

        assertEquals(topRow, card.cells.withIndex().filter { it.value.isWon }.map { it.index })
    }

    // A win kept after a Card edit (spec 003 AC-31, AC-32) may hold only with Calls after its winning Call: it still glows.
    @Test
    fun `a win kept after an edit glows with its current shape`() {
        val edited = testCard("a", listOf(14, 16, 31, 46, 66), *standardRows().drop(1).toTypedArray())
        val snapshot = PlaySnapshot(listOf(edited, b), listOf(14, 16, 31, 46, 61, 66), setOf(SINGLE_LINE.id), listOf(Win(a.id, SINGLE_LINE.id, 61)))

        assertEquals(topRow, PlayCardMapper(snapshot, patterns).cardUi(edited).wonCells)
    }

    // Spec 014 AC-9, AC-24, AC-27

    private val plus = LuckyBuiltInPattern.PLUS.pattern

    @Test
    fun `cards are numbered within their kind and lucky ones are tagged`() {
        val lucky = luckyCard("l", plus.preview)
        val mapper = PlayCardMapper(PlaySnapshot(listOf(a, lucky, b), emptyList(), emptySet(), emptyList()), patterns)

        assertEquals(listOf(1, 1, 2), listOf(a, lucky, b).map { mapper.cardUi(it).number })
        assertEquals(listOf(false, true, false), listOf(a, lucky, b).map { mapper.cardUi(it).isLuckyNumbers })
    }

    @Test
    fun `a lucky win is tagged`() {
        val lucky = luckyCard("l", plus.preview)
        val calls = lucky.numbers().toList()
        val win = Win(lucky.id, plus.id, calls.last())
        val mapper = PlayCardMapper(PlaySnapshot(listOf(a, lucky), calls, setOf(plus.id), listOf(win)), patterns + plus)

        val shown = mapper.bingoUi(listOf(win))?.wins?.single()

        assertEquals(true, shown?.isLuckyPattern)
        assertEquals(plus.preview.sorted(), shown?.winningCells)
        assertEquals(plus.preview.sorted(), mapper.cardUi(lucky).wonCells)
    }
}

