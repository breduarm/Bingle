package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** Spec 008 AC-3, AC-6: the nickname rules of spec 001 apply, and any date can be chosen. */
class UpdateGameUseCaseTest {
    private val repository = FakeGameRepository()
    private val updateGame = UpdateGameUseCase(repository)
    private val original = Game(GameId("g1"), "Bingo night", LocalDate(2026, 12, 12), Instant.fromEpochMilliseconds(5))

    @Test
    fun `saves the trimmed nickname and the date and keeps the rest`() = runTest {
        repository.add(original)

        val result = updateGame(GameId("g1"), "  Friday at St. Mary's ", LocalDate(1990, 1, 1))

        assertEquals(UpdateGameResult.Updated, result)
        assertEquals(listOf(original.copy(nickname = "Friday at St. Mary's", date = LocalDate(1990, 1, 1))), repository.saved)
    }

    @Test
    fun `a blank or too long nickname is not saved`() = runTest {
        repository.add(original)

        assertEquals(UpdateGameResult.InvalidNickname(NicknameError.Blank), updateGame(GameId("g1"), "   ", original.date))
        assertEquals(UpdateGameResult.InvalidNickname(NicknameError.TooLong), updateGame(GameId("g1"), "x".repeat(41), original.date))
        assertEquals(0, repository.updateCalls)
        assertEquals(listOf(original), repository.saved)
    }

    @Test
    fun `a missing game is reported`() = runTest {
        assertEquals(UpdateGameResult.NotFound, updateGame(GameId("missing"), "Name", original.date))
    }

    @Test
    fun `a storage failure is reported`() = runTest {
        repository.add(original)
        repository.failOnUpdate = true

        assertEquals(UpdateGameResult.Failed(AppError.Storage), updateGame(GameId("g1"), "Name", original.date))
        assertEquals(listOf(original), repository.saved)
    }
}
