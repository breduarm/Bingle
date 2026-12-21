package com.beam.bingle.feature.cards.importing.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.feature.cards.domain.FakeCardRepository
import com.beam.bingle.feature.cards.domain.LuckyPatternNaming
import com.beam.bingle.feature.cards.domain.LuckySaveOutcome
import com.beam.bingle.feature.cards.testCard
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class SaveImportUseCaseTest {
    private val game = GameId("g1")
    private val clock = FakeClock(Instant.fromEpochMilliseconds(1_000))
    private val builtIns = LuckyPatternNaming.luckyLibrary(emptyList())
    private val repository = FakeCardRepository()
    private val useCase = SaveImportUseCase(repository, FakeIdGenerator("card-"), clock)

    private fun card(vararg rows: String, key: Int, serial: String? = null) = ImportKind.classify(parsed(*rows, serial = serial), key, builtIns)

    private suspend fun save(
        cards: List<ImportedCard>,
        pending: List<WinPattern> = emptyList(),
        duplicates: DuplicatePolicy = DuplicatePolicy.ASK,
    ) = useCase(game, cards, pending, duplicates)

    // AC-35, AC-36
    @Test
    fun `every card is saved in list order with its label and kind`() = runTest {
        val cards = listOf(
            card(*FULL, key = 1, serial = "0125765"),
            card(*EQUALS, key = 2),
            card(*FULL.copyOf().also { it[0] = "c4 27 32 58 73" }, key = 3),
        )

        val result = save(cards)

        assertEquals(SaveImportResult.Saved(regular = 2, lucky = 1, incomplete = 0), result)
        val saved = repository.cards.value
        assertEquals(listOf("card-1", "card-2", "card-3"), saved.map { it.id.value })
        assertEquals(listOf("0125765", null, null), saved.map { it.label })
        assertEquals(listOf(CardKind.REGULAR, CardKind.LUCKY_NUMBERS, CardKind.REGULAR), saved.map { it.kind })
        assertTrue(saved.zipWithNext().all { (a, b) -> a.createdAt < b.createdAt })
        assertTrue(saved.none { it.isDraft })
        assertEquals(cards[1].layout, saved[1].layout)
    }

    // AC-37
    @Test
    fun `a regular card with missing cells is saved as a draft that keeps them`() = runTest {
        val result = save(listOf(card(*CORNER, key = 1)))

        assertEquals(SaveImportResult.Saved(regular = 1, lucky = 0, incomplete = 1), result)
        val saved = repository.cards.value.single()
        assertTrue(saved.isDraft)
        assertEquals(Cell.Missing, saved.layout.cells[3])
    }

    // AC-29, AC-37: a regular Card's Cell emptied in the editor stays Missing, never FREE the user did not choose
    @Test
    fun `a cell emptied in the editor on a regular card is saved missing in a draft`() = runTest {
        val read = card(*FULL, key = 1)
        val edited = ImportReview.withLayout(read, CardLayout(read.layout.cells.toMutableList().also { it[0] = Cell.Empty }))

        save(listOf(edited))

        val saved = repository.cards.value.single()
        assertTrue(saved.isDraft)
        assertEquals(Cell.Missing, saved.layout.cells[0])
    }

    // AC-23: on a lucky Card every Cell outside its shape is FREE
    @Test
    fun `an empty cell on a lucky card is saved free`() = runTest {
        val lucky = card(*EQUALS, key = 1)
        val edited = lucky.copy(layout = CardLayout(lucky.layout.cells.toMutableList().also { it[0] = Cell.Empty }))

        save(listOf(edited))

        val saved = repository.cards.value.single()
        assertFalse(saved.isDraft)
        assertEquals(Cell.Free, saved.layout.cells[0])
    }

    // Spec 014 AC-11: a valid lucky Card always has its Pattern; the Card's own one counts when it isn't passed as pending
    @Test
    fun `a lucky card whose pattern was not passed as pending still saves it`() = runTest {
        val moved = assertIs<LuckyMove.Moved>(ImportReview.asLucky(card(*CORNER, key = 1), emptyList(), emptyList(), BUILT_IN_NAMES, "Flag", FakeIdGenerator("p-")))
        val pattern = assertNotNull(moved.newPattern)

        save(listOf(moved.card), pending = emptyList())

        assertEquals(listOf(pattern), repository.importedPatterns)
    }

    // Kotlin standards: an expected failure is a typed result. The review can ask for another name.
    @Test
    fun `a new pattern name taken meanwhile is reported with its pattern`() = runTest {
        val moved = assertIs<LuckyMove.Moved>(ImportReview.asLucky(card(*CORNER, key = 1), emptyList(), emptyList(), BUILT_IN_NAMES, "Flag", FakeIdGenerator("p-")))
        val pattern = assertNotNull(moved.newPattern)
        repository.luckyOutcomes += LuckySaveOutcome.NAME_TAKEN

        val result = save(listOf(moved.card), pending = listOf(pattern))

        assertEquals(SaveImportResult.PatternNameTaken(pattern), result)
        assertTrue(repository.cards.value.isEmpty())
    }

    // AC-24, spec 014 AC-11, AC-29: a pending lucky Pattern used by a valid lucky Card is saved with it
    @Test
    fun `a new lucky pattern is saved with its cards once`() = runTest {
        val first = assertIs<LuckyMove.Moved>(ImportReview.asLucky(card(*CORNER, key = 1), emptyList(), emptyList(), BUILT_IN_NAMES, "Flag", FakeIdGenerator("p-")))
        val second = assertIs<LuckyMove.Moved>(ImportReview.asLucky(card(*CORNER.copyOf().also { it[0] = "4 21 34 . ." }, key = 2), emptyList(), listOfNotNull(first.newPattern), BUILT_IN_NAMES, null, FakeIdGenerator("p-")))

        val pattern = assertNotNull(first.newPattern)
        save(listOf(first.card, second.card), pending = listOf(pattern))

        assertEquals(listOf(pattern), repository.importedPatterns)
        assertEquals(2, repository.cards.value.count { it.kind == CardKind.LUCKY_NUMBERS })
    }

    // Spec 014 AC-16: activated at once when setup is done, left to the Patterns step before
    @Test
    fun `lucky patterns new to the game are activated only once setup is done`() = runTest {
        save(listOf(card(*EQUALS, key = 1)))
        assertEquals(emptyList(), repository.importedActivations)

        repository.cards.value = emptyList()
        repository.active.value = mapOf(game to setOf(PatternId("blackout")))
        save(listOf(card(*EQUALS, key = 1)))
        assertEquals(listOf(LuckyBuiltInPattern.EQUALS.id), repository.importedActivations)
    }

    @Test
    fun `a lucky shape the game already plays is not activated again`() = runTest {
        repository.active.value = mapOf(game to setOf(PatternId("blackout")))
        repository.cards.value = listOf(testCard("old", layout = card(*EQUALS, key = 9).layout, kind = CardKind.LUCKY_NUMBERS))

        save(listOf(card(*EQUALS.copyOf().also { it[1] = "14 19 44 58 72" }, key = 1)))

        assertEquals(emptyList(), repository.importedActivations)
    }

    // AC-38
    @Test
    fun `duplicates are counted and nothing is saved until the user chooses`() = runTest {
        repository.cards.value = listOf(testCard("old", layout = card(*FULL, key = 9).layout))
        val cards = listOf(card(*FULL, key = 1), card(*EQUALS, key = 2), card(*EQUALS, key = 3), card(*CORNER, key = 4))

        assertEquals(SaveImportResult.Duplicates(count = 3), save(cards))
        assertEquals(1, repository.cards.value.size)

        assertEquals(SaveImportResult.Saved(regular = 2, lucky = 2, incomplete = 1), save(cards, duplicates = DuplicatePolicy.SAVE_ANYWAY))
    }

    @Test
    fun `skip duplicates leaves out cards already in the game and keeps the first of a pair`() = runTest {
        repository.cards.value = listOf(testCard("old", layout = card(*FULL, key = 9).layout))
        val cards = listOf(card(*FULL, key = 1), card(*EQUALS, key = 2), card(*EQUALS, key = 3), card(*CORNER, key = 4))

        val result = save(cards, duplicates = DuplicatePolicy.SKIP)

        assertEquals(SaveImportResult.Saved(regular = 1, lucky = 1, incomplete = 1), result)
        assertEquals(3, repository.cards.value.size)
    }

    // AC-40
    @Test
    fun `a failed save stores nothing`() = runTest {
        repository.failWrites = true

        val result = save(listOf(card(*FULL, key = 1), card(*EQUALS, key = 2)))

        assertEquals(SaveImportResult.Failed(AppError.Storage), result)
        assertTrue(repository.cards.value.isEmpty())
    }

    // Spec 014 AC-14
    @Test
    fun `a lucky draft brings no pattern`() = runTest {
        val moved = assertIs<LuckyMove.Moved>(ImportReview.asLucky(card(*CORNER, key = 1), emptyList(), emptyList(), BUILT_IN_NAMES, "Flag", FakeIdGenerator()))
        val draft = moved.card.copy(layout = CardLayout(moved.card.layout.cells.toMutableList().also { it[0] = Cell.Number(99) }))

        save(listOf(draft), pending = listOfNotNull(moved.newPattern))

        assertTrue(repository.cards.value.single().isDraft)
        assertEquals(emptyList(), repository.importedPatterns)
    }
}
