package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.LuckyPatterns
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.feature.cards.domain.LuckyPatternNaming
import com.beam.bingle.feature.cards.testCard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImportReviewTest {
    private val builtIns = LuckyPatternNaming.luckyLibrary(emptyList())
    private val ids = FakeIdGenerator()

    private fun card(vararg rows: String, key: Int = 1) = ImportKind.classify(parsed(*rows), key, builtIns)

    private fun toLucky(card: ImportedCard, pending: List<com.beam.bingle.core.model.WinPattern> = emptyList(), name: String? = null) =
        ImportReview.asLucky(card, custom = emptyList(), pending = pending, builtInNames = BUILT_IN_NAMES, name = name, ids = ids)

    // AC-26
    @Test
    fun `a card already in the game is flagged, comparing only cards of the same kind`() {
        val regular = card(*FULL, key = 1)
        val lucky = card(*EQUALS, key = 2)
        val gameCards = listOf(
            testCard("a", layout = regular.layout),
            testCard("b", layout = lucky.layout, kind = CardKind.REGULAR),
        )

        val duplicates = ImportReview.duplicates(listOf(regular, lucky), gameCards)

        assertEquals(setOf(Duplicate.IN_GAME), duplicates[1])
        assertNull(duplicates[2])
    }

    // AC-27
    @Test
    fun `a card found twice in the import flags both`() {
        val duplicates = ImportReview.duplicates(listOf(card(*FULL, key = 1), card(*FULL, key = 2), card(*EQUALS, key = 3)), emptyList())

        assertEquals(setOf(Duplicate.IN_IMPORT), duplicates[1])
        assertEquals(setOf(Duplicate.IN_IMPORT), duplicates[2])
        assertNull(duplicates[3])
    }

    // AC-31: the library's lucky Pattern of its numbered Cells' shape
    @Test
    fun `move to lucky uses the library pattern of its shape and frees its missing cells`() {
        val regular = card(*EQUALS).copy(kind = CardKind.REGULAR, luckyPattern = null)
            .let { ImportReview.asRegular(it) }

        val moved = assertIs<LuckyMove.Moved>(toLucky(regular))

        assertEquals(CardKind.LUCKY_NUMBERS, moved.card.kind)
        assertEquals(LuckyBuiltInPattern.EQUALS.pattern, moved.card.luckyPattern)
        assertNull(moved.newPattern)
        assertEquals(Cell.Free, moved.card.cell(1, 1))
        assertTrue(moved.card.flags.isEmpty())
    }

    // AC-31, spec 014 AC-12: the regular Pattern of the same shape lends its name
    @Test
    fun `move to lucky of a new shape takes the regular pattern's name`() {
        val moved = assertIs<LuckyMove.Moved>(toLucky(card(*ROW_TWO)))

        val pattern = moved.newPattern!!
        assertEquals(PatternName.Custom("Single line"), pattern.name)
        assertEquals(LuckyPatterns.shapeOf(moved.card.layout), pattern.shapes.single())
        assertEquals(pattern, moved.card.luckyPattern)
    }

    @Test
    fun `move to lucky of a shape with no name asks for one, and cancelling keeps it regular`() {
        val regular = card(*CORNER)

        assertIs<LuckyMove.NeedsName>(toLucky(regular))
        assertEquals(CardKind.REGULAR, regular.kind)
    }

    @Test
    fun `move to lucky with a name makes a pending pattern, and a taken name is refused`() {
        val moved = assertIs<LuckyMove.Moved>(toLucky(card(*CORNER), name = " Flag "))
        assertEquals(PatternName.Custom("Flag"), moved.newPattern!!.name)
        assertEquals(PatternId("id-1"), moved.newPattern!!.id)

        val other = card(*ROW_TWO, key = 2)
        val refused = assertIs<LuckyMove.InvalidName>(
            ImportReview.asLucky(other, emptyList(), pending = listOf(moved.newPattern!!), BUILT_IN_NAMES, name = "flag", ids = ids),
        )
        assertEquals(PatternNameProblem.TAKEN, refused.problem)
    }

    // AC-31: lucky Cards of the same import with the same new shape share it
    @Test
    fun `a second card of the same new shape shares the pending pattern`() {
        val first = assertIs<LuckyMove.Moved>(toLucky(card(*CORNER, key = 1), name = "Flag"))

        val second = assertIs<LuckyMove.Moved>(toLucky(card(*CORNER, key = 2), pending = listOfNotNull(first.newPattern)))

        assertNull(second.newPattern)
        assertEquals(first.newPattern, second.card.luckyPattern)
    }

    // AC-31a
    @Test
    fun `move to regular makes its free cells other than the center missing`() {
        val lucky = card(*EQUALS)

        val regular = ImportReview.asRegular(lucky)

        assertEquals(CardKind.REGULAR, regular.kind)
        assertNull(regular.luckyPattern)
        assertEquals(Cell.Missing, regular.cell(1, 1))
        assertEquals(ReadFlag.MISSING, regular.flag(1, 1))
        assertEquals(Cell.Free, regular.cell(3, 3))
        assertEquals(Cell.Number(15), regular.cell(2, 1))
    }

    // AC-31a: a lucky Pattern this import would make, and no Card uses any more, is not made
    @Test
    fun `pending patterns no card uses are dropped`() {
        val moved = assertIs<LuckyMove.Moved>(toLucky(card(*CORNER), name = "Flag"))
        val back = ImportReview.asRegular(moved.card)

        assertEquals(listOf(moved.newPattern!!), ImportReview.usedPending(listOf(moved.newPattern!!), listOf(moved.card)))
        assertEquals(emptyList(), ImportReview.usedPending(listOf(moved.newPattern!!), listOf(back)))
    }

    // AC-28: the editor's changes come back; read flags stay only where the Cell is unchanged
    @Test
    fun `a new layout keeps the flags of unchanged cells only`() {
        val rows = FULL.copyOf().also { it[0] = "c5 x 32 . 73" }
        val read = card(*rows)
        val edited = read.layout.cells.toMutableList().also {
            it[1] = Cell.Number(27)
            it[0] = Cell.Number(6)
        }

        val updated = ImportReview.withLayout(read, com.beam.bingle.core.model.CardLayout(edited))

        assertNull(updated.flag(1, 1))
        assertNull(updated.flag(1, 2))
        assertEquals(ReadFlag.MISSING, updated.flag(1, 4))
    }

    // AC-25, AC-39
    @Test
    fun `the summary counts kinds, cards to check and incomplete cards`() {
        val cards = listOf(
            card(*FULL, key = 1),
            card(*FULL.copyOf().also { it[0] = "c4 27 32 58 73" }, key = 2),
            card(*CORNER, key = 3),
            card(*EQUALS, key = 4),
        )

        val summary = ImportReview.summary(cards, ImportReview.duplicates(cards, emptyList()))

        assertEquals(ImportSummary(regular = 3, lucky = 1, toCheck = 2, incomplete = 1), summary)
    }
}
