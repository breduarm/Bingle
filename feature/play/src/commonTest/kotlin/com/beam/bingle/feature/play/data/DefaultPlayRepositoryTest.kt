package com.beam.bingle.feature.play.data

import com.beam.bingle.core.database.toEntity

import com.beam.bingle.feature.play.luckyCard

import com.beam.bingle.core.model.LuckyBuiltInPattern

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.CallEntity
import com.beam.bingle.core.database.CardDao
import com.beam.bingle.core.database.CardEntity
import com.beam.bingle.core.database.PlayRows
import com.beam.bingle.core.database.WinEntity
import com.beam.bingle.core.database.testing.FakePlayDao
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.Win
import com.beam.bingle.feature.play.GAME
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import com.beam.bingle.feature.play.domain.WinChanges
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class) // UnconfinedTestDispatcher
class DefaultPlayRepositoryTest {
    private val dao = FakePlayDao()
    private val noCards = object : CardDao {
        override fun observeByGame(gameId: String): Flow<List<CardEntity>> = flowOf(emptyList())
        override suspend fun getById(id: String): CardEntity? = null
        override suspend fun upsert(card: CardEntity) = Unit
        override suspend fun delete(id: String) = Unit
    }
    private val repository = DefaultPlayRepository(noCards, dao)
    private val game = GameId(GAME)

    @Test
    fun `the snapshot is read again on every change`() = runTest {
        dao.rows = PlayRows(emptyList(), listOf(CallEntity(GAME, 7, 1)), emptyList(), emptyList())
        val seen = mutableListOf<List<Int>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.observeSnapshot(game).collect { seen += it.calls }
        }

        dao.rows = dao.rows.copy(calls = dao.rows.calls + CallEntity(GAME, 52, 2))
        dao.changes.value = 1

        assertEquals(listOf(listOf(7), listOf(7, 52)), seen)
    }

    @Test
    fun `a write stores the wins under the game`() = runTest {
        val result = repository.recordCall(game, 61, listOf(Win(CardId("a"), PatternId("x"), 61)))

        assertEquals(AppResult.Success(Unit), result)
        assertEquals(listOf(61 to listOf(WinEntity(GAME, "a", "x", 61))), dao.recorded)
    }

    // Spec 010 AC-5 to AC-7
    @Test
    fun `removing a call stores its win changes under the game`() = runTest {
        val add = Win(CardId("b"), PatternId("x"), 18)
        val remove = Win(CardId("a"), PatternId("x"), 7)

        val result = repository.removeCall(game, 7, WinChanges(add = listOf(add), remove = listOf(remove)))

        assertEquals(AppResult.Success(true), result)
        assertEquals(listOf(Triple(7, listOf(WinEntity(GAME, "b", "x", 18)), listOf(WinEntity(GAME, "a", "x", 7)))), dao.removed)
    }

    @Test
    fun `removing a number not called reports it`() = runTest {
        dao.removeResult = false

        assertEquals(AppResult.Success(false), repository.removeCall(game, 7, WinChanges.NONE))
    }

    // Spec 004
    @Test
    fun `finishing passes the time and reports whether it finished`() = runTest {
        dao.finishResult = true

        assertEquals(AppResult.Success(true), repository.finishGame(game, Instant.fromEpochMilliseconds(1_000)))
        assertEquals(listOf(GAME to 1_000L), dao.finished)
    }

    @Test
    fun `a valid lucky card counts as a playable card`() = runTest {
        // Spec 014 AC-26: "Start playing" needs one valid Card of either kind.
        val lucky = luckyCard("l", LuckyBuiltInPattern.PLUS.pattern.preview)
        val cards = object : CardDao by noCards {
            override fun observeByGame(gameId: String): Flow<List<CardEntity>> = flowOf(listOf(lucky.toEntity()))
        }

        assertEquals(1, DefaultPlayRepository(cards, dao).observeEntry(game).first().completeCards)
    }

    @Test
    fun `the snapshot and the entry carry the finished state`() = runTest {
        dao.rows = dao.rows.copy(isFinished = true)
        dao.isFinished.value = true

        assertTrue(repository.observeSnapshot(game).first().isFinished)
        assertTrue(repository.observeEntry(game).first().isFinished)
    }

    // Spec 013 AC-14: wins go with the Card through the database's cascade.
    @Test
    fun `deleting a card of the game deletes it`() = runTest {
        val cards = CardsInMemory(CardEntity("a", GAME, null, "", 0))
        val repository = DefaultPlayRepository(cards, dao)

        assertEquals(AppResult.Success(true), repository.deleteCard(game, CardId("a")))
        assertEquals(listOf("a"), cards.deleted)
    }

    @Test
    fun `a card of another game or a missing card is not deleted`() = runTest {
        val cards = CardsInMemory(CardEntity("a", "other-game", null, "", 0))
        val repository = DefaultPlayRepository(cards, dao)

        assertEquals(AppResult.Success(false), repository.deleteCard(game, CardId("a")))
        assertEquals(AppResult.Success(false), repository.deleteCard(game, CardId("missing")))
        assertTrue(cards.deleted.isEmpty())
    }

    @Test
    fun `a failed card delete becomes a storage error`() = runTest {
        val cards = CardsInMemory(CardEntity("a", GAME, null, "", 0)).apply { failure = IllegalStateException("disk full") }

        assertEquals(AppResult.Failure(AppError.Storage), DefaultPlayRepository(cards, dao).deleteCard(game, CardId("a")))
    }

    @Test
    fun `a storage exception becomes a storage error`() = runTest {
        dao.failure = IllegalStateException("disk full")

        assertEquals(AppResult.Failure(AppError.Storage), repository.recordCall(game, 7, emptyList()))
        assertEquals(AppResult.Failure(AppError.Storage), repository.removeCall(game, 7, WinChanges.NONE))
        assertEquals(AppResult.Failure(AppError.Storage), repository.finishGame(game, Instant.fromEpochMilliseconds(1)))
    }

    @Test
    fun `cancellation is not turned into an error`() = runTest {
        dao.failure = CancellationException("left the screen")

        assertFailsWith<CancellationException> { repository.recordCall(game, 7, emptyList()) }
    }
}

private class CardsInMemory(vararg rows: CardEntity) : CardDao {
    private val rows = rows.toMutableList()
    val deleted = mutableListOf<String>()
    var failure: Exception? = null

    override fun observeByGame(gameId: String): Flow<List<CardEntity>> = flowOf(rows.filter { it.gameId == gameId })
    override suspend fun getById(id: String): CardEntity? = rows.firstOrNull { it.id == id }
    override suspend fun upsert(card: CardEntity) = Unit
    override suspend fun delete(id: String) {
        failure?.let { throw it }
        rows.removeAll { it.id == id }
        deleted += id
    }
}
