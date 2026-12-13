package com.beam.bingle.feature.cards.data

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.CardEntity
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.cards.testCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DefaultCardRepositoryTest {
    private val dao = FakeCardDao()
    private val repository = DefaultCardRepository(dao)

    @Test
    fun `saves and observes a game's cards`() = runTest {
        val card = testCard("a", label = "Blue")

        assertEquals(AppResult.Success(Unit), repository.save(card))
        assertEquals(listOf(card), repository.observeCards(GameId("g1")).first())
        assertEquals(AppResult.Success(listOf(card)), repository.getCards(GameId("g1")))
        assertEquals(AppResult.Success(card), repository.getCard(CardId("a")))
    }

    @Test
    fun `deletes a card`() = runTest {
        repository.save(testCard("a"))

        assertEquals(AppResult.Success(Unit), repository.delete(CardId("a")))
        assertEquals(emptyList(), repository.observeCards(GameId("g1")).first())
    }

    @Test
    fun `storage exceptions become a storage error`() = runTest {
        dao.failure = IllegalStateException("disk full")

        assertEquals(AppResult.Failure(AppError.Storage), repository.save(testCard("a")))
        assertEquals(AppResult.Failure(AppError.Storage), repository.delete(CardId("a")))
        assertEquals(AppResult.Failure(AppError.Storage), repository.getCard(CardId("a")))
        assertEquals(AppResult.Failure(AppError.Storage), repository.getCards(GameId("g1")))
    }

    @Test
    fun `an unreadable row is a storage error for reads and fails the observed flow`() = runTest {
        dao.rows.value = listOf(CardEntity(id = "bad", gameId = "g1", label = null, cells = "1,2,3", createdAtEpochMs = 0))

        assertEquals(AppResult.Failure(AppError.Storage), repository.getCards(GameId("g1")))
        assertEquals(AppResult.Failure(AppError.Storage), repository.getCard(CardId("bad")))
        // Collectors catch this and show an error state (see CardRepository.observeCards).
        assertFailsWith<IllegalArgumentException> { repository.observeCards(GameId("g1")).first() }
    }

    @Test
    fun `cancellation is not swallowed`() = runTest {
        dao.failure = CancellationException("cancelled")

        assertFailsWith<CancellationException> { repository.save(testCard("a")) }
    }
}
