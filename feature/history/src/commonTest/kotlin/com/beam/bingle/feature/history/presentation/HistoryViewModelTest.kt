package com.beam.bingle.feature.history.presentation

import app.cash.turbine.test
import com.beam.bingle.core.database.FinishedGameRow
import com.beam.bingle.core.database.GameEntity
import com.beam.bingle.core.database.testing.FakePlayDao
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.history.data.DefaultHistoryRepository
import com.beam.bingle.feature.history.data.FakeGameDao
import com.beam.bingle.feature.history.domain.ObserveFinishedGamesUseCase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class HistoryViewModelTest : MainDispatcherTest() {
    private val gameDao = FakeGameDao()

    private fun viewModel() = HistoryViewModel(ObserveFinishedGamesUseCase(DefaultHistoryRepository(gameDao, FakePlayDao())))

    // AC-12
    @Test
    fun `no finished games is empty`() = runTest {
        viewModel().uiState.test { assertEquals(HistoryUiState.Empty, expectMostRecentItem()) }
    }

    // AC-11, AC-13
    @Test
    fun `rows show nickname date and win count and carry the game id`() = runTest {
        gameDao.rows.value = listOf(
            FinishedGameRow(GameEntity("g2", "Friday at St. Mary's", "2026-12-12", 2, 300), winCount = 2),
            FinishedGameRow(GameEntity("g1", "Bingo night", "2026-12-05", 1, 100), winCount = 0),
        )

        viewModel().uiState.test {
            assertEquals(
                HistoryUiState.Content(
                    listOf(
                        HistoryRowUi("g2", "Friday at St. Mary's", LocalDate(2026, 12, 12), winCount = 2),
                        HistoryRowUi("g1", "Bingo night", LocalDate(2026, 12, 5), winCount = 0),
                    ),
                ),
                expectMostRecentItem(),
            )
        }
    }

    @Test
    fun `updates when a game is finished`() = runTest {
        viewModel().uiState.test {
            assertEquals(HistoryUiState.Empty, expectMostRecentItem())

            gameDao.rows.value = listOf(FinishedGameRow(GameEntity("g1", "Bingo night", "2026-12-05", 1, 100), 1))

            assertEquals(listOf("g1"), (awaitItem() as HistoryUiState.Content).rows.map { it.gameId })
        }
    }

    @Test
    fun `a read failure is error`() = runTest {
        gameDao.failure = IllegalStateException("disk")
        gameDao.rows.value = listOf(FinishedGameRow(GameEntity("g1", "Bingo night", "2026-12-05", 1, 100), 0))

        viewModel().uiState.test { assertEquals(HistoryUiState.Error, expectMostRecentItem()) }
    }
}
