package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.BuiltInPattern.SINGLE_LINE
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.feature.play.GAME
import com.beam.bingle.feature.play.row
import com.beam.bingle.feature.play.testCard
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class PlayUseCasesTest {
    private val a = testCard("a")
    private val repository = FakePlayRepository(a)
    private val patterns = BuiltInPattern.entries.map { it.pattern }
    private val game = GameId(GAME)

    private fun data() = PlayData(repository.state.value, patterns)

    @Test
    fun `entering a winning call stores the call and its win together`() = runTest {
        repository.state.value = repository.state.value.copy(calls = (a.row(0) - 61).toList(), activePatterns = setOf(SINGLE_LINE.id))

        val result = EnterCallUseCase(repository)(game, data(), 61)

        val win = Win(a.id, SINGLE_LINE.id, 61)
        assertEquals(EnterCallResult.Done(CallOutcome.Recorded(61, markedCards = 1, newWins = listOf(win))), result)
        assertEquals(listOf(win), repository.state.value.wins)
    }

    @Test
    fun `a rejected number writes nothing`() = runTest {
        assertEquals(EnterCallResult.Done(CallOutcome.OutOfRange), EnterCallUseCase(repository)(game, data(), 0))
        assertEquals(0, repository.writeCount)
    }

    @Test
    fun `a failed call write stores nothing`() = runTest {
        repository.failWrites = true

        assertEquals(EnterCallResult.Failed, EnterCallUseCase(repository)(game, data(), 7))
        assertTrue(repository.state.value.calls.isEmpty())
    }

    @Test
    fun `activating patterns returns the wins to announce`() = runTest {
        repository.state.value = repository.state.value.copy(calls = a.row(0).toList() + 75)

        val result = SetActivePatternsUseCase(repository)(game, data(), setOf(SINGLE_LINE.id))

        assertEquals(AppResult.Success(listOf(Win(a.id, SINGLE_LINE.id, 75))), result)
        assertEquals(setOf(SINGLE_LINE.id), repository.state.value.activePatterns)
    }

    @Test
    fun `reconcile writes nothing when nothing changes`() = runTest {
        assertEquals(AppResult.Success(emptyList()), ReconcileWinsUseCase(repository)(game, data()))
        assertEquals(0, repository.writeCount)
    }

    @Test
    fun `a failed pattern change reports storage`() = runTest {
        repository.failWrites = true

        assertEquals(AppResult.Failure(AppError.Storage), SetActivePatternsUseCase(repository)(game, data(), setOf(SINGLE_LINE.id)))
    }

    // Spec 004

    @Test
    fun `finishing stores the clock time and reports it finished`() = runTest {
        repository.state.value = repository.state.value.copy(calls = listOf(7))
        val clock = FakeClock(Instant.fromEpochMilliseconds(1_000))

        assertEquals(AppResult.Success(true), FinishGameUseCase(repository, clock)(game))
        assertEquals(listOf(Instant.fromEpochMilliseconds(1_000)), repository.finishedAt)
        assertEquals(AppResult.Success(false), FinishGameUseCase(repository, clock)(game))
    }

    @Test
    fun `reconcile writes nothing for a finished game`() = runTest {
        // A win that no longer holds would be removed for an active Game.
        repository.state.value = repository.state.value.copy(
            calls = listOf(7),
            activePatterns = setOf(SINGLE_LINE.id),
            wins = listOf(Win(a.id, SINGLE_LINE.id, 7)),
            isFinished = true,
        )

        assertEquals(AppResult.Success(emptyList()), ReconcileWinsUseCase(repository)(game, data()))
        assertEquals(0, repository.writeCount)
    }
}
