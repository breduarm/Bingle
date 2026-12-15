package com.beam.bingle.feature.games.presentation

import app.cash.turbine.test
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.games.domain.FakeGameRepository
import com.beam.bingle.feature.games.domain.ObserveActiveGamesUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class HomeViewModelTest : MainDispatcherTest() {
    private val repository = FakeGameRepository()
    private fun viewModel() = HomeViewModel(ObserveActiveGamesUseCase(repository))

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
            assertEquals(HomeUiState.Content(listOf(game.toRow())), expectMostRecentItem())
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
            assertEquals(HomeUiState.Content(listOf(older.toRow(), newer.toRow())), expectMostRecentItem())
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

            assertEquals(HomeUiState.Content(listOf(game.toRow())), awaitItem())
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
}
