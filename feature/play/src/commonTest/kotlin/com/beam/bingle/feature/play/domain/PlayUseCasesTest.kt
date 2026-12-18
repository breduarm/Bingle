package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.BuiltInPattern.SINGLE_LINE
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.feature.play.GAME
import com.beam.bingle.feature.play.luckyCard
import com.beam.bingle.feature.play.row
import com.beam.bingle.feature.play.testCard
import kotlinx.coroutines.flow.first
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

    // Spec 010: a board tap

    private fun tap() = TapNumberUseCase(EnterCallUseCase(repository), repository)

    @Test
    fun `a tap on a number not called enters it`() = runTest {
        repository.state.value = repository.state.value.copy(calls = (a.row(0) - 61).toList(), activePatterns = setOf(SINGLE_LINE.id))

        val result = tap()(game, data(), 61)

        val win = Win(a.id, SINGLE_LINE.id, 61)
        assertEquals(TapNumberResult.Called(CallOutcome.Recorded(61, markedCards = 1, newWins = listOf(win))), result)
        assertEquals(listOf(win), repository.state.value.wins)
    }

    @Test
    fun `a tap on a called number removes it with its win`() = runTest {
        val win = Win(a.id, SINGLE_LINE.id, 61)
        repository.state.value = repository.state.value.copy(calls = a.row(0).toList() + 52, activePatterns = setOf(SINGLE_LINE.id), wins = listOf(win))

        val result = tap()(game, data(), 14)

        assertEquals(TapNumberResult.Removed(14, newWins = emptyList()), result)
        assertEquals(a.row(0).toList() - 14 + 52, repository.state.value.calls)
        assertTrue(repository.state.value.wins.isEmpty())
    }

    @Test
    fun `a failed removal stores nothing`() = runTest {
        repository.state.value = repository.state.value.copy(calls = listOf(7, 52))
        repository.failWrites = true

        assertEquals(TapNumberResult.Failed, tap()(game, data(), 7))
        assertEquals(listOf(7, 52), repository.state.value.calls)
    }

    // Spec 013 AC-14: the Card goes with its wins.
    @Test
    fun `deleting a card removes it and its wins`() = runTest {
        val b = testCard("b")
        repository.cards = listOf(a, b)
        repository.state.value = repository.state.value.copy(
            calls = a.row(0).toList(),
            activePatterns = setOf(SINGLE_LINE.id),
            wins = listOf(Win(a.id, SINGLE_LINE.id, a.row(0).last())),
        )

        val result = DeleteCardUseCase(repository)(game, a.id)

        assertEquals(AppResult.Success(true), result)
        assertEquals(listOf(b), repository.state.value.cards)
        assertTrue(repository.state.value.wins.isEmpty())
    }

    @Test
    fun `deleting a card that is not in the game changes nothing`() = runTest {
        val result = DeleteCardUseCase(repository)(game, CardId("gone"))

        assertEquals(AppResult.Success(false), result)
        assertEquals(listOf(a), repository.state.value.cards)
    }

    @Test
    fun `a failed delete keeps the card`() = runTest {
        repository.failWrites = true

        assertEquals(AppResult.Failure(AppError.Storage), DeleteCardUseCase(repository)(game, a.id))
        assertEquals(listOf(a), repository.state.value.cards)
    }

    // Spec 014 AC-13, AC-15, AC-32: a Game uses the regular Patterns and only its own lucky ones.
    @Test
    fun `a game sees the regular patterns and the lucky patterns of its own cards`() = runTest {
        val catalog = FakePatternCatalog()
        val pair = WinPattern(PatternId("pair"), PatternName.Custom("Pair"), listOf(setOf(0, 1)), PatternKind.LUCKY)
        val corner = WinPattern(PatternId("corner"), PatternName.Custom("Corner"), listOf(setOf(4)), PatternKind.LUCKY)
        catalog.custom.value = listOf(pair, corner)
        val plus = LuckyBuiltInPattern.PLUS.pattern
        repository.state.value = repository.state.value.copy(
            // "big": a lucky Card whose shape no lucky Pattern has brings none.
            cards = listOf(a, luckyCard("l", plus.preview), testCard("big", kind = CardKind.LUCKY_NUMBERS)),
            wins = listOf(Win(CardId("gone"), corner.id, 5)),
        )

        val ids = ObservePlayUseCase(repository, catalog)(game).first().patterns.map { it.id }

        // "+" from a lucky Card, "Corner" because it is won; "Pair" has no lucky Card of its shape.
        assertEquals(BuiltInPattern.entries.map { it.id } + plus.id + corner.id, ids)
    }
}

