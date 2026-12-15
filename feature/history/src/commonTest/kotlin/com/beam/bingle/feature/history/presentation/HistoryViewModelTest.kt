package com.beam.bingle.feature.history.presentation

import app.cash.turbine.test
import com.beam.bingle.core.database.FinishedGameRow
import com.beam.bingle.core.database.GameEntity
import com.beam.bingle.core.database.testing.FakePlayDao
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.history.data.DefaultHistoryRepository
import com.beam.bingle.feature.history.data.FakeGameDao
import com.beam.bingle.feature.history.domain.DeleteFinishedGameUseCase
import com.beam.bingle.feature.history.domain.ObserveFinishedGamesUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class HistoryViewModelTest : MainDispatcherTest() {
    private val gameDao = FakeGameDao()

    private fun viewModel(): HistoryViewModel {
        val repository = DefaultHistoryRepository(gameDao, FakePlayDao())
        return HistoryViewModel(ObserveFinishedGamesUseCase(repository), DeleteFinishedGameUseCase(repository))
    }

    private fun seed(vararg ids: String) {
        gameDao.rows.value = ids.mapIndexed { i, id -> FinishedGameRow(GameEntity(id, "Game $id", "2026-12-05", i.toLong(), 100L + i), 0) }
    }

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

    // Spec 009 AC-5b, AC-8: the swipe's "Delete" deletes at once, with no prompt.
    @Test
    fun `delete game deletes at once`() = runTest {
        seed("g1", "g2")
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(HistoryEvent.DeleteGame("g1"))
            assertEquals(listOf("g2"), (expectMostRecentItem() as HistoryUiState.Content).rows.map { it.gameId })
        }
        assertEquals(1, gameDao.deleteCalls)
    }

    // AC-9
    @Test
    fun `deleting the last game is empty`() = runTest {
        seed("g1")
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(HistoryEvent.DeleteGame("g1"))
            assertEquals(HistoryUiState.Empty, expectMostRecentItem())
        }
    }

    // AC-16
    @Test
    fun `the same row twice deletes once`() = runTest {
        seed("g1")
        val gate = CompletableDeferred<Unit>()
        gameDao.deleteGate = gate
        val vm = viewModel()

        vm.onEvent(HistoryEvent.DeleteGame("g1"))
        vm.onEvent(HistoryEvent.DeleteGame("g1"))
        gate.complete(Unit)

        assertEquals(1, gameDao.deleteCalls)
    }

    // AC-17
    @Test
    fun `a delete failure keeps the game and is reported`() = runTest {
        seed("g1")
        gameDao.deleteFailure = IllegalStateException("disk")
        val vm = viewModel()

        vm.effects.test {
            vm.onEvent(HistoryEvent.DeleteGame("g1"))
            assertEquals(HistoryEffect.DeleteFailed, awaitItem())
        }
        assertEquals(1, gameDao.rows.value.size)

        // Not stuck: the row can be tried again.
        gameDao.deleteFailure = null
        vm.onEvent(HistoryEvent.DeleteGame("g1"))
        assertEquals(emptyList(), gameDao.rows.value)
    }

    @Test
    fun `two rows can be deleted one after the other`() = runTest {
        seed("g1", "g2")
        val vm = viewModel()

        vm.onEvent(HistoryEvent.DeleteGame("g1"))
        vm.onEvent(HistoryEvent.DeleteGame("g2"))

        assertEquals(2, gameDao.deleteCalls)
        assertEquals(emptyList(), gameDao.rows.value)
    }

    @Test
    fun `a game already gone is not a failure`() = runTest {
        val vm = viewModel()

        vm.effects.test {
            vm.onEvent(HistoryEvent.DeleteGame("missing"))
            expectNoEvents()
        }
    }
}
