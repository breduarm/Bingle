package com.beam.bingle.feature.games.presentation

import app.cash.turbine.test
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.games.domain.FakeGameRepository
import com.beam.bingle.feature.games.domain.ObserveActiveGamesUseCase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
