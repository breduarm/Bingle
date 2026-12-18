package com.beam.bingle.feature.cards.data

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.CardEntity
import com.beam.bingle.core.database.customPatternEntity
import com.beam.bingle.core.database.testing.FakePatternDao
import com.beam.bingle.core.database.testing.FakePlayDao
import com.beam.bingle.core.database.toEntity
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.feature.cards.domain.LuckySaveOutcome
import com.beam.bingle.feature.cards.testCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class DefaultCardRepositoryTest {
    private val dao = FakeCardDao()
    private val patternDao = FakePatternDao()
    private val playDao = FakePlayDao()
    private val clock = FakeClock(Instant.fromEpochMilliseconds(7_000))
    private val repository = DefaultCardRepository(dao, patternDao, playDao, clock)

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

    // Spec 014: lucky Patterns.

    private val pair = WinPattern(PatternId("p"), PatternName.Custom("Pair"), listOf(setOf(0, 1)), PatternKind.LUCKY)

    @Test
    fun `lucky patterns are the built-ins then the custom lucky ones by name`() = runTest {
        patternDao.rows.value = listOf(
            customPatternEntity(PatternId("z"), "zig", setOf(2, 3), 0, PatternKind.LUCKY),
            customPatternEntity(PatternId("r"), "Regular", setOf(4), 0),
            customPatternEntity(PatternId("a"), "Arc", setOf(5, 6), 0, PatternKind.LUCKY),
        )

        val names = repository.observeLuckyPatterns().first().map { it.id.value }

        assertEquals(LuckyBuiltInPattern.entries.map { it.pattern.id.value } + listOf("a", "z"), names)
    }

    @Test
    fun `reads custom patterns and a game's active ones`() = runTest {
        patternDao.rows.value = listOf(customPatternEntity(PatternId("p"), "Pair", setOf(0, 1), 0, PatternKind.LUCKY))
        playDao.activeIds = mapOf("g1" to listOf("x", "lucky_plus"))

        assertEquals(AppResult.Success(listOf(pair)), repository.customPatterns())
        assertEquals(AppResult.Success(setOf(PatternId("x"), PatternId("lucky_plus"))), repository.activePatternIds(GameId("g1")))
    }

    @Test
    fun `saves a lucky card with its new pattern and activation`() = runTest {
        val card = testCard("c", kind = CardKind.LUCKY_NUMBERS)

        assertEquals(AppResult.Success(LuckySaveOutcome.SAVED), repository.saveLucky(card, pair, PatternId("p")))

        assertEquals(listOf(card.toEntity()), patternDao.luckyCards)
        assertEquals(customPatternEntity(PatternId("p"), "Pair", setOf(0, 1), 7_000, PatternKind.LUCKY), patternDao.rows.value.single())
        assertEquals(listOf("g1" to "p"), patternDao.activated)
    }

    @Test
    fun `a name or shape taken meanwhile is an outcome and stores nothing`() = runTest {
        val card = testCard("c", kind = CardKind.LUCKY_NUMBERS)
        patternDao.rows.value = listOf(customPatternEntity(PatternId("q"), "Pair", setOf(7), 0, PatternKind.LUCKY))

        assertEquals(AppResult.Success(LuckySaveOutcome.NAME_TAKEN), repository.saveLucky(card, pair, null))

        patternDao.rows.value = listOf(customPatternEntity(PatternId("q"), "Other", setOf(0, 1), 0, PatternKind.LUCKY))
        assertEquals(AppResult.Success(LuckySaveOutcome.SHAPE_TAKEN), repository.saveLucky(card, pair, null))
        assertEquals(emptyList(), patternDao.luckyCards)
    }

    @Test
    fun `lucky storage failures become a storage error`() = runTest {
        patternDao.failure = IllegalStateException("disk full")

        assertEquals(AppResult.Failure(AppError.Storage), repository.customPatterns())
        assertEquals(AppResult.Failure(AppError.Storage), repository.saveLucky(testCard("c", kind = CardKind.LUCKY_NUMBERS), null, null))
    }
}
