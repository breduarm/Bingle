package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class CreateGameUseCaseTest {
    private val repository = FakeGameRepository()
    private val clock = FakeClock(Instant.parse("2026-12-12T20:00:00Z"))
    private val createGame = CreateGameUseCase(repository, FakeIdGenerator(), clock)
    private val tonight = LocalDate(2026, 12, 12)

    @Test
    fun `saves trimmed nickname and date`() = runTest {
        val result = createGame("  Friday at St. Mary's ", tonight)

        assertEquals(CreateGameResult.Created(GameId("id-1")), result)
        assertEquals(
            listOf(Game(GameId("id-1"), "Friday at St. Mary's", tonight, clock.current)),
            repository.saved,
        )
    }

    @Test
    fun `accepts past and future dates`() = runTest {
        createGame("Long ago", LocalDate(1990, 1, 1))
        createGame("Far ahead", LocalDate(2099, 12, 31))

        assertEquals(listOf(LocalDate(1990, 1, 1), LocalDate(2099, 12, 31)), repository.saved.map { it.date })
    }

    @Test
    fun `saves duplicate nickname and date as separate games`() = runTest {
        createGame("Bingo night", tonight)
        clock.advanceBy(1.seconds)
        createGame("Bingo night", tonight)

        assertEquals(listOf(GameId("id-1"), GameId("id-2")), repository.saved.map { it.id })
    }

    @Test
    fun `blank nickname saves nothing`() = runTest {
        val result = createGame("   ", tonight)

        assertEquals(CreateGameResult.InvalidNickname(NicknameError.Blank), result)
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `too long nickname saves nothing`() = runTest {
        val result = createGame("a".repeat(41), tonight)

        assertEquals(CreateGameResult.InvalidNickname(NicknameError.TooLong), result)
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `reports storage failure`() = runTest {
        repository.failOnCreate = true

        val result = createGame("Bingo night", tonight)

        assertEquals(CreateGameResult.Failed(AppError.Storage), result)
        assertTrue(repository.saved.isEmpty())
    }
}
