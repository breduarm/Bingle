package com.beam.bingle.feature.games.data

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.GameContentsRow
import com.beam.bingle.core.database.GameEntity
import com.beam.bingle.core.database.testing.FakeGameDao
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.games.domain.GameContents
import com.beam.bingle.feature.games.domain.GameWithSetup
import com.beam.bingle.feature.games.domain.SetupStep
import com.beam.bingle.feature.games.domain.GameCounts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant

class DefaultGameRepositoryTest {
    private val dao = FakeGameDao()
    private val repository = DefaultGameRepository(dao)
    private val game = Game(
        id = GameId("g1"),
        nickname = "Friday at St. Mary's",
        date = LocalDate(2026, 12, 12),
        createdAt = Instant.fromEpochMilliseconds(1_765_000_000_000),
    )

    @Test
    fun `stores a game as an active row with an iso date`() = runTest {
        assertEquals(AppResult.Success(Unit), repository.create(game))

        assertEquals(
            listOf(GameEntity("g1", "Friday at St. Mary's", "2026-12-12", 1_765_000_000_000, finishedAtEpochMs = null)),
            dao.rows.value,
        )
    }

    @Test
    fun `reads back the same game`() = runTest {
        repository.create(game)

        assertEquals(listOf(GameWithSetup(game, SetupStep.Cards)), repository.observeActiveGames().first())
        assertEquals(game, repository.observeGame(GameId("g1")).first())
        assertNull(repository.observeGame(GameId("missing")).first())
    }

    // Spec 004 AC-9, AC-14
    @Test
    fun `a finished game keeps its finish time and is not active`() = runTest {
        dao.rows.value = listOf(GameEntity("g1", "Friday at St. Mary's", "2026-12-12", 1_765_000_000_000, finishedAtEpochMs = 1_765_000_900_000))

        assertEquals(game.copy(finishedAt = Instant.fromEpochMilliseconds(1_765_000_900_000)), repository.observeGame(GameId("g1")).first())
        assertEquals(emptyList(), repository.observeActiveGames().first())
    }

    @Test
    fun `maps a storage exception to a storage error`() = runTest {
        dao.insertFailure = IllegalStateException("disk full")

        assertEquals(AppResult.Failure(AppError.Storage), repository.create(game))
    }

    @Test
    fun `does not swallow cancellation`() = runTest {
        dao.insertFailure = CancellationException("cancelled")

        assertFailsWith<CancellationException> { repository.create(game) }
    }

    // Spec 008 AC-3
    @Test
    fun `update stores the nickname and an iso date`() = runTest {
        repository.create(game)

        assertEquals(AppResult.Success(true), repository.update(GameId("g1"), "Renamed", LocalDate(2026, 11, 30)))

        assertEquals(game.copy(nickname = "Renamed", date = LocalDate(2026, 11, 30)), repository.observeGame(GameId("g1")).first())
    }

    @Test
    fun `update of a missing game reports false`() = runTest {
        assertEquals(AppResult.Success(false), repository.update(GameId("missing"), "X", LocalDate(2026, 12, 12)))
    }

    @Test
    fun `update maps a storage exception and does not swallow cancellation`() = runTest {
        dao.updateFailure = IllegalStateException("disk full")
        assertEquals(AppResult.Failure(AppError.Storage), repository.update(GameId("g1"), "X", LocalDate(2026, 12, 12)))

        dao.updateFailure = CancellationException("cancelled")
        assertFailsWith<CancellationException> { repository.update(GameId("g1"), "X", LocalDate(2026, 12, 12)) }
    }

    // Spec 009
    @Test
    fun `deletes a game and reports a missing one`() = runTest {
        repository.create(game)

        assertEquals(AppResult.Success(true), repository.delete(GameId("g1")))
        assertEquals(emptyList(), dao.rows.value)
        assertEquals(AppResult.Success(false), repository.delete(GameId("g1")))
    }

    @Test
    fun `maps a delete exception to a storage error`() = runTest {
        repository.create(game)
        dao.deleteFailure = IllegalStateException("disk full")

        assertEquals(AppResult.Failure(AppError.Storage), repository.delete(GameId("g1")))
    }

    @Test
    fun `reads what a game holds`() = runTest {
        dao.contents.value = mapOf("g1" to GameContentsRow(cardCount = 3, callCount = 12))

        assertEquals(GameContents(cardCount = 3, callCount = 12), repository.observeContents(GameId("g1")).first())
        assertEquals(GameContents(cardCount = 0, callCount = 0), repository.observeContents(GameId("other")).first())
    }

    // Spec 012 AC-15, AC-16; spec 014 AC-33
    @Test
    fun `active games carry their setup step`() = runTest {
        dao.rows.value = listOf(
            GameEntity("new", "New", "2026-12-12", 1),
            GameEntity("carded", "Carded", "2026-12-12", 2),
            GameEntity("lucky", "Lucky", "2026-12-12", 3),
            GameEntity("ready", "Ready", "2026-12-12", 4),
        )
        dao.contents.value = mapOf(
            "carded" to GameContentsRow(cardCount = 1, callCount = 0),
            "lucky" to GameContentsRow(cardCount = 2, callCount = 0),
            "ready" to GameContentsRow(cardCount = 2, callCount = 0),
        )
        dao.luckyCardCounts.value = mapOf("lucky" to 1)
        dao.activePatternCounts.value = mapOf("ready" to 1)

        val steps = repository.observeActiveGames().first().associate { it.game.id.value to it.setupStep }

        assertEquals(
            mapOf("new" to SetupStep.Cards, "carded" to SetupStep.LuckyCards, "lucky" to SetupStep.Patterns, "ready" to SetupStep.Done),
            steps,
        )
    }

    @Test
    fun `counts active and finished games`() = runTest {
        repository.create(game)
        repository.create(game.copy(id = GameId("g2")))
        dao.rows.value = dao.rows.value + GameEntity("f", "Done", "2026-12-05", 0, finishedAtEpochMs = 9)

        assertEquals(GameCounts(active = 2, finished = 1), repository.observeCounts().first())
    }

    @Test
    fun `deletes every game`() = runTest {
        repository.create(game)
        repository.create(game.copy(id = GameId("g2")))

        assertEquals(AppResult.Success(2), repository.deleteAll())
        assertEquals(emptyList(), dao.rows.value)
    }

    @Test
    fun `maps a delete all exception to a storage error`() = runTest {
        repository.create(game)
        dao.deleteFailure = IllegalStateException("disk full")

        assertEquals(AppResult.Failure(AppError.Storage), repository.deleteAll())
        assertEquals(1, dao.rows.value.size)
    }
}
