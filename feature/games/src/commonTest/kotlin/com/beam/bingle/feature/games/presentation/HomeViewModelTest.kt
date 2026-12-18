package com.beam.bingle.feature.games.presentation

import app.cash.turbine.test
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.games.domain.DeleteGameUseCase
import com.beam.bingle.feature.games.domain.FakeGameRepository
import com.beam.bingle.feature.games.domain.GameContents
import com.beam.bingle.feature.games.domain.ObserveActiveGamesUseCase
import com.beam.bingle.feature.games.domain.SetupStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class HomeViewModelTest : MainDispatcherTest() {
    private val repository = FakeGameRepository()
    private fun viewModel() = HomeViewModel(ObserveActiveGamesUseCase(repository), DeleteGameUseCase(repository))

    @Test
    fun `emits Empty when there are no games`() = runTest {
        viewModel().uiState.test {
            assertEquals(HomeUiState.Empty, expectMostRecentItem())
        }
    }

    @Test
    fun `emits one row per game with nickname and date`() = runTest {
        val game = testGame("a", nickname = "Friday at St. Mary's", date = LocalDate(2026, 12, 12))
        repository.add(game)

        viewModel().uiState.test {
            assertEquals(HomeUiState.Content(listOf(game.toRow(SetupStep.Cards))), expectMostRecentItem())
        }
    }

    @Test
    fun `keeps repository order`() = runTest {
        // Deliberately not date-sorted: the ViewModel must pass the repository's order through.
        repository.sortLikeDao = false
        val older = testGame("older", date = LocalDate(2026, 12, 1))
        val newer = testGame("newer", date = LocalDate(2026, 12, 12))
        repository.add(older, newer)

        viewModel().uiState.test {
            assertEquals(HomeUiState.Content(listOf(older.toRow(SetupStep.Cards), newer.toRow(SetupStep.Cards))), expectMostRecentItem())
        }
    }

    // Spec 012 AC-15, AC-16: the row says where a tap opens the Game, so the app layer navigates at once.
    @Test
    fun `rows carry the setup step`() = runTest {
        val fresh = testGame("fresh", date = LocalDate(2026, 12, 3))
        val carded = testGame("carded", date = LocalDate(2026, 12, 2))
        val ready = testGame("ready", date = LocalDate(2026, 12, 1))
        repository.add(fresh, carded, ready)
        repository.contents.value = mapOf(carded.id to GameContents(cardCount = 1, callCount = 0), ready.id to GameContents(cardCount = 2, callCount = 0))
        repository.activePatternCounts.value = mapOf(ready.id to 1)

        viewModel().uiState.test {
            val rows = assertIs<HomeUiState.Content>(expectMostRecentItem()).games
            // Spec 014 AC-33: regular Cards only resume at the Lucky numbers step.
            assertEquals(listOf(SetupStep.Cards, SetupStep.LuckyCards, SetupStep.Done), rows.map { it.setupStep })
        }
    }

    @Test
    fun `shows error when games cannot be read`() = runTest {
        repository.readFailure = IllegalStateException("database unreadable")

        viewModel().uiState.test {
            assertEquals(HomeUiState.Error, expectMostRecentItem())
        }
    }

    @Test
    fun `updates when a game is created`() = runTest {
        viewModel().uiState.test {
            assertEquals(HomeUiState.Empty, expectMostRecentItem())

            val game = testGame("new")
            repository.add(game)

            assertEquals(HomeUiState.Content(listOf(game.toRow(SetupStep.Cards))), awaitItem())
        }
    }

    // Spec 008 AC-7, AC-10: open on Create game only when the first look finds no active Games.

    @Test
    fun `opens create game once when there are no active games`() = runTest {
        val vm = viewModel()

        vm.effects.test {
            assertEquals(HomeEffect.OpenCreateGame, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `stays on home when there are active games`() = runTest {
        repository.add(testGame("a"))
        val vm = viewModel()

        vm.effects.test { expectNoEvents() }
    }

    // Spec 008 AC-8
    @Test
    fun `games created and removed after an empty start never open it again`() = runTest {
        val vm = viewModel()

        vm.effects.test {
            assertEquals(HomeEffect.OpenCreateGame, awaitItem())
            repository.add(testGame("a"))
            repository.remove(GameId("a"))
            expectNoEvents()
        }
    }

    // Spec 008 AC-7: only active Games count; finished ones may exist.
    @Test
    fun `only finished games still opens create game`() = runTest {
        repository.add(testGame("done").copy(finishedAt = Instant.fromEpochMilliseconds(9)))
        val vm = viewModel()

        vm.effects.test { assertEquals(HomeEffect.OpenCreateGame, awaitItem()) }
    }

    // Spec 008 AC-8: Cancel lands on the empty Home, and Create game doesn't open again until the next launch.
    @Test
    fun `games that come and go later never open create game`() = runTest {
        repository.add(testGame("a"))
        val vm = viewModel()

        vm.uiState.test {
            assertIs<HomeUiState.Content>(expectMostRecentItem())
            repository.remove(GameId("a"))
            assertEquals(HomeUiState.Empty, awaitItem())
        }
        vm.effects.test { expectNoEvents() }
    }

    @Test
    fun `a read failure does not open create game`() = runTest {
        repository.readFailure = IllegalStateException("database unreadable")
        val vm = viewModel()

        vm.effects.test { expectNoEvents() }
    }

    // Spec 009 AC-5b: the swipe's "Delete" deletes at once, with no prompt, whatever the Game holds.
    @Test
    fun `delete game deletes at once`() = runTest {
        repository.add(testGame("a"), testGame("b"))
        repository.contents.value = mapOf(GameId("a") to GameContents(cardCount = 3, callCount = 20))
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(HomeEvent.DeleteGame("a"))
            assertEquals(listOf("b"), assertIs<HomeUiState.Content>(expectMostRecentItem()).games.map { it.id })
        }
        assertEquals(1, repository.deleteCalls)
    }

    // AC-16
    @Test
    fun `the same row twice deletes once`() = runTest {
        repository.add(testGame("a"))
        val gate = CompletableDeferred<Unit>()
        repository.deleteGate = gate
        val vm = viewModel()

        vm.onEvent(HomeEvent.DeleteGame("a"))
        vm.onEvent(HomeEvent.DeleteGame("a"))
        gate.complete(Unit)

        assertEquals(1, repository.deleteCalls)
        assertEquals(emptyList(), repository.saved)
    }

    @Test
    fun `two rows can be deleted one after the other`() = runTest {
        repository.add(testGame("a"), testGame("b"))
        val vm = viewModel()

        vm.onEvent(HomeEvent.DeleteGame("a"))
        vm.onEvent(HomeEvent.DeleteGame("b"))

        assertEquals(2, repository.deleteCalls)
        assertEquals(emptyList(), repository.saved)
    }

    // AC-17
    @Test
    fun `a delete failure keeps the game and is reported`() = runTest {
        repository.add(testGame("a"))
        repository.failOnDelete = true
        val vm = viewModel()

        vm.effects.test {
            vm.onEvent(HomeEvent.DeleteGame("a"))
            assertEquals(HomeEffect.DeleteFailed, awaitItem())
        }
        assertEquals(1, repository.saved.size)

        // Not stuck: the row can be tried again.
        repository.failOnDelete = false
        vm.onEvent(HomeEvent.DeleteGame("a"))
        assertEquals(emptyList(), repository.saved)
    }

    @Test
    fun `a game already gone is not a failure`() = runTest {
        repository.add(testGame("a")) // an active Game, so no Create game at launch
        val vm = viewModel()

        vm.effects.test {
            vm.onEvent(HomeEvent.DeleteGame("missing"))
            expectNoEvents()
        }
    }
}
