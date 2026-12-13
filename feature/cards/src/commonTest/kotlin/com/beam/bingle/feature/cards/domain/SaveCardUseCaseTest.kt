package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.feature.cards.standardLayout
import com.beam.bingle.feature.cards.testCard
import com.beam.bingle.feature.cards.with
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class SaveCardUseCaseTest {
    private val game = GameId("g1")
    private val clock = FakeClock(Instant.fromEpochMilliseconds(1_000))

    private fun useCase(repository: FakeCardRepository) = SaveCardUseCase(repository, FakeIdGenerator(), clock)

    private suspend fun SaveCardUseCase.save(
        layout: CardLayout,
        existing: CardId? = null,
        label: String = "",
        asDraft: Boolean = false,
        allowDuplicate: Boolean = false,
    ) = this(game, existing, layout, label, asDraft, allowDuplicate)

    @Test
    fun `saves a new valid card with a new id and trimmed label and now as createdAt`() = runTest {
        val repository = FakeCardRepository()

        val result = useCase(repository).save(standardLayout(), label = "  Blue ")

        assertEquals(SaveCardResult.Saved(CardId("id-1")), result)
        val saved = repository.cards.value.single()
        assertEquals("Blue", saved.label)
        assertEquals(clock.current, saved.createdAt)
        assertEquals(standardLayout(), saved.layout)
    }

    @Test
    fun `an invalid card is not saved unless as a draft`() = runTest {
        val repository = FakeCardRepository()

        val result = useCase(repository).save(CardLayout.blank())

        assertIs<SaveCardResult.Invalid>(result)
        assertTrue(repository.cards.value.isEmpty())
    }

    @Test
    fun `an invalid card is saved as a draft when asked`() = runTest {
        val repository = FakeCardRepository()

        val result = useCase(repository).save(CardLayout.blank(), asDraft = true)

        assertIs<SaveCardResult.Saved>(result)
        assertTrue(repository.cards.value.single().isDraft)
    }

    @Test
    fun `a label over 20 characters is not saved`() = runTest {
        val repository = FakeCardRepository()

        assertEquals(SaveCardResult.InvalidLabel, useCase(repository).save(standardLayout(), label = "a".repeat(21)))
        assertEquals(SaveCardResult.InvalidLabel, useCase(repository).save(CardLayout.blank(), label = "a".repeat(21), asDraft = true))
        assertTrue(repository.cards.value.isEmpty())
    }

    @Test
    fun `identical card in the same game is a duplicate`() = runTest {
        val repository = FakeCardRepository(testCard("a"))

        val result = useCase(repository).save(standardLayout())

        assertEquals(SaveCardResult.DuplicateCard, result)
        assertEquals(1, repository.cards.value.size)
    }

    @Test
    fun `save anyway saves a duplicate`() = runTest {
        val repository = FakeCardRepository(testCard("a"))

        assertIs<SaveCardResult.Saved>(useCase(repository).save(standardLayout(), allowDuplicate = true))
        assertEquals(2, repository.cards.value.size)
    }

    @Test
    fun `same numbers in other cells is not a duplicate`() = runTest {
        val swapped = standardLayout().with(0, Cell.Number(3)).with(5, Cell.Number(14))
        val repository = FakeCardRepository(testCard("a"))

        assertIs<SaveCardResult.Saved>(useCase(repository).save(swapped))
    }

    @Test
    fun `another game's card is not a duplicate`() = runTest {
        val repository = FakeCardRepository(testCard("a", game = "g2"))

        assertIs<SaveCardResult.Saved>(useCase(repository).save(standardLayout()))
    }

    @Test
    fun `the card itself is not a duplicate`() = runTest {
        val repository = FakeCardRepository(testCard("a"))

        assertEquals(SaveCardResult.Saved(CardId("a")), useCase(repository).save(standardLayout(), existing = CardId("a")))
    }

    @Test
    fun `a draft is never checked for duplicates`() = runTest {
        val draft = standardLayout().with(0, Cell.Empty)
        val repository = FakeCardRepository(testCard("a", layout = draft))

        assertIs<SaveCardResult.Saved>(useCase(repository).save(draft, asDraft = true))
    }

    @Test
    fun `editing updates the same card and keeps createdAt`() = runTest {
        val repository = FakeCardRepository(testCard("a", createdAt = 5, label = "Old"))
        val edited = standardLayout().with(0, Cell.Number(15))

        val result = useCase(repository).save(edited, existing = CardId("a"), label = "New")

        assertEquals(SaveCardResult.Saved(CardId("a")), result)
        val saved = repository.cards.value.single()
        assertEquals(edited, saved.layout)
        assertEquals("New", saved.label)
        assertEquals(Instant.fromEpochMilliseconds(5), saved.createdAt)
    }

    @Test
    fun `completing a draft updates it and keeps createdAt`() = runTest {
        val repository = FakeCardRepository(testCard("d", layout = standardLayout().with(0, Cell.Empty), createdAt = 5))

        val result = useCase(repository).save(standardLayout(), existing = CardId("d"))

        assertEquals(SaveCardResult.Saved(CardId("d")), result)
        val saved = repository.cards.value.single()
        assertFalse(saved.isDraft)
        assertEquals(Instant.fromEpochMilliseconds(5), saved.createdAt)
    }

    @Test
    fun `a valid card saved invalid as draft keeps its place`() = runTest {
        val repository = FakeCardRepository(testCard("first", createdAt = 1), testCard("second", layout = standardLayout().with(1, Cell.Number(30)), createdAt = 2))

        useCase(repository).save(CardLayout.blank(), existing = CardId("first"), asDraft = true)

        val first = repository.cards.value.single { it.id == CardId("first") }
        assertTrue(first.isDraft)
        assertEquals(Instant.fromEpochMilliseconds(1), first.createdAt)
    }

    @Test
    fun `a valid layout saved as draft is still checked for duplicates`() = runTest {
        val repository = FakeCardRepository(testCard("a"))

        assertEquals(SaveCardResult.DuplicateCard, useCase(repository).save(standardLayout(), asDraft = true))
        assertEquals(1, repository.cards.value.size)
    }

    @Test
    fun `editing a card that was deleted saves nothing`() = runTest {
        val repository = FakeCardRepository()

        assertEquals(SaveCardResult.CardNotFound, useCase(repository).save(standardLayout(), existing = CardId("gone")))
        assertTrue(repository.cards.value.isEmpty())
    }

    @Test
    fun `editing never moves a card to another game`() = runTest {
        val repository = FakeCardRepository(testCard("a", game = "g2"))

        assertEquals(SaveCardResult.CardNotFound, useCase(repository).save(standardLayout(), existing = CardId("a")))
        assertEquals("g2", repository.cards.value.single().gameId.value)
    }

    @Test
    fun `a failure reading the game's cards saves nothing`() = runTest {
        val repository = FakeCardRepository().apply { failReads = true }

        assertEquals(SaveCardResult.Failed(AppError.Storage), useCase(repository).save(standardLayout()))
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun `a failure reading the edited card saves nothing`() = runTest {
        val repository = FakeCardRepository(testCard("d", layout = CardLayout.blank())).apply { failReads = true }

        assertEquals(SaveCardResult.Failed(AppError.Storage), useCase(repository).save(CardLayout.blank(), existing = CardId("d"), asDraft = true))
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun `a storage failure is reported`() = runTest {
        val repository = FakeCardRepository().apply { failWrites = true }

        assertEquals(SaveCardResult.Failed(AppError.Storage), useCase(repository).save(standardLayout()))
    }
}
