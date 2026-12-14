package com.beam.bingle.feature.games.data

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.GameEntity
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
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

        assertEquals(listOf(game), repository.observeActiveGames().first())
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
}
