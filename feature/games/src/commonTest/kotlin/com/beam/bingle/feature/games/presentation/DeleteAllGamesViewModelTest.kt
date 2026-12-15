package com.beam.bingle.feature.games.presentation

import app.cash.turbine.test
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.games.domain.DeleteAllGamesUseCase
import com.beam.bingle.feature.games.domain.FakeGameRepository
import com.beam.bingle.feature.games.domain.ObserveGameCountsUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Spec 009 AC-11 to AC-17: "Delete all games" in Settings. */
class DeleteAllGamesViewModelTest : MainDispatcherTest() {
    private val repository = FakeGameRepository()

    private fun viewModel() = DeleteAllGamesViewModel(ObserveGameCountsUseCase(repository), DeleteAllGamesUseCase(repository))

    private fun seed() = repository.add(testGame("a"), testGame("b"), testGame("f", finishedAtMs = 5))

    @Test
    fun `hidden with no game or one game`() = runTest {
        val vm = viewModel()
        vm.uiState.test {
            assertEquals(DeleteAllGamesUiState(), expectMostRecentItem())

            repository.add(testGame("a"))
            assertEquals(DeleteAllGamesUiState(isVisible = false, activeCount = 1), awaitItem())
        }
    }

    @Test
    fun `shown from two games and follows the count`() = runTest {
        repository.add(testGame("a"), testGame("f", finishedAtMs = 5))
        val vm = viewModel()
        vm.uiState.test {
            assertEquals(DeleteAllGamesUiState(isVisible = true, activeCount = 1, finishedCount = 1), expectMostRecentItem())

            // AC-12: deleted elsewhere.
            repository.remove(GameId("a"))
            assertFalse(awaitItem().isVisible)
        }
    }

    @Test
    fun `a read error hides it`() = runTest {
        repository.readFailure = IllegalStateException("disk")
        viewModel().uiState.test {
            assertEquals(DeleteAllGamesUiState(), expectMostRecentItem())
        }
    }

    @Test
    fun `tapping shows the warning with the counts`() = runTest {
        seed()
        val vm = viewModel()
        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(DeleteAllGamesEvent.DeleteAllTapped)
            assertEquals(
                DeleteAllGamesUiState(isVisible = true, activeCount = 2, finishedCount = 1, isWarningShown = true),
                awaitItem(),
            )
        }
    }

    @Test
    fun `dismissing changes nothing`() = runTest {
        seed()
        val vm = viewModel()
        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(DeleteAllGamesEvent.DeleteAllTapped)
            awaitItem()
            vm.onEvent(DeleteAllGamesEvent.DeleteAllDismissed)
            assertFalse(awaitItem().isWarningShown)
        }
        assertEquals(3, repository.saved.size)
        assertEquals(0, repository.deleteCalls)
    }

    @Test
    fun `confirming deletes every game and reports it once`() = runTest {
        seed()
        val vm = viewModel()
        vm.uiState.test {
            expectMostRecentItem()
            vm.effects.test {
                vm.onEvent(DeleteAllGamesEvent.DeleteAllTapped)
                vm.onEvent(DeleteAllGamesEvent.DeleteAllConfirmed)
                assertEquals(DeleteAllGamesEffect.AllDeleted, awaitItem())
                expectNoEvents()
            }
            assertEquals(DeleteAllGamesUiState(), expectMostRecentItem())
        }
        assertEquals(emptyList(), repository.saved)
    }

    @Test
    fun `confirm without the warning does nothing`() = runTest {
        seed()
        val vm = viewModel()
        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(DeleteAllGamesEvent.DeleteAllConfirmed)
            expectNoEvents()
        }
        assertEquals(0, repository.deleteCalls)
    }

    @Test
    fun `tapping while hidden does nothing`() = runTest {
        repository.add(testGame("a"))
        val vm = viewModel()
        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(DeleteAllGamesEvent.DeleteAllTapped)
            expectNoEvents()
        }
    }

    @Test
    fun `confirming twice deletes once`() = runTest {
        seed()
        val gate = CompletableDeferred<Unit>()
        repository.deleteGate = gate
        val vm = viewModel()
        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(DeleteAllGamesEvent.DeleteAllTapped)
            vm.onEvent(DeleteAllGamesEvent.DeleteAllConfirmed)
            val deleting = expectMostRecentItem()
            assertTrue(deleting.isDeleting)
            assertFalse(deleting.isWarningShown)

            // AC-16: the button again while the delete runs.
            vm.onEvent(DeleteAllGamesEvent.DeleteAllTapped)
            vm.onEvent(DeleteAllGamesEvent.DeleteAllConfirmed)
            gate.complete(Unit)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, repository.deleteCalls)
    }

    @Test
    fun `a failure deletes nothing and is reported`() = runTest {
        seed()
        repository.failOnDelete = true
        val vm = viewModel()
        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(DeleteAllGamesEvent.DeleteAllTapped)
            vm.onEvent(DeleteAllGamesEvent.DeleteAllConfirmed)
            assertEquals(
                DeleteAllGamesUiState(isVisible = true, activeCount = 2, finishedCount = 1, deleteFailed = true),
                expectMostRecentItem(),
            )

            vm.onEvent(DeleteAllGamesEvent.DeleteErrorShown)
            assertFalse(awaitItem().deleteFailed)
        }
        assertEquals(3, repository.saved.size)
    }

    @Test
    fun `a warning hidden by the count can't confirm`() = runTest {
        repository.add(testGame("a"), testGame("b"))
        val vm = viewModel()
        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(DeleteAllGamesEvent.DeleteAllTapped)
            assertTrue(awaitItem().isWarningShown)

            repository.remove(GameId("b")) // one Game left: no longer offered (AC-11)
            assertFalse(expectMostRecentItem().isWarningShown)

            // It doesn't come back when the count rises again, and a late confirm does nothing.
            repository.add(testGame("c"))
            assertEquals(DeleteAllGamesUiState(isVisible = true, activeCount = 2), expectMostRecentItem())
            vm.onEvent(DeleteAllGamesEvent.DeleteAllConfirmed)
        }
        assertEquals(0, repository.deleteCalls)
    }
}
