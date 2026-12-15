package com.beam.bingle.feature.games.presentation

import app.cash.turbine.test
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.games.domain.CreateGameResult
import com.beam.bingle.feature.games.domain.CreateGameUseCase
import com.beam.bingle.feature.games.domain.DeleteGameUseCase
import com.beam.bingle.feature.games.domain.GameContents
import com.beam.bingle.feature.games.domain.ObserveGameContentsUseCase
import com.beam.bingle.feature.games.domain.FakeGameRepository
import com.beam.bingle.feature.games.domain.ObserveGameUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class GameDetailViewModelTest : MainDispatcherTest() {
    private val repository = FakeGameRepository()

    private fun viewModel(id: String = "a") = GameDetailViewModel(
        GameId(id),
        ObserveGameUseCase(repository),
        ObserveGameContentsUseCase(repository),
        DeleteGameUseCase(repository),
    )

    private fun withContents(cards: Int, calls: Int, id: String = "a") {
        repository.contents.value = mapOf(GameId(id) to GameContents(cards, calls))
    }

    @Test
    fun `shows nickname and date of the game`() = runTest {
        repository.add(testGame("a", nickname = "Friday at St. Mary's", date = LocalDate(2026, 12, 12)))

        viewModel("a").uiState.test {
            assertEquals(
                GameDetailUiState.Content(nickname = "Friday at St. Mary's", date = LocalDate(2026, 12, 12)),
                expectMostRecentItem(),
            )
        }
    }

    @Test
    fun `a newly created game opens with only its header`() = runTest {
        // AC-18: Content carries the header (nickname, date) and nothing else; Cards arrive with spec 002.
        val created = CreateGameUseCase(repository, FakeIdGenerator(), FakeClock())("Bingo night", LocalDate(2026, 12, 12))
        val id = (created as CreateGameResult.Created).id

        viewModel(id.value).uiState.test {
            assertEquals(GameDetailUiState.Content("Bingo night", LocalDate(2026, 12, 12)), expectMostRecentItem())
        }
    }

    @Test
    fun `shows error when the game cannot be read`() = runTest {
        repository.readFailure = IllegalStateException("database unreadable")

        viewModel("a").uiState.test {
            assertEquals(GameDetailUiState.Error, expectMostRecentItem())
        }
    }

    // Spec 004 AC-7
    @Test
    fun `a finished game is finished state`() = runTest {
        repository.add(testGame("a").copy(finishedAt = Instant.fromEpochMilliseconds(9)))

        viewModel("a").uiState.test {
            assertEquals(GameDetailUiState.Finished, expectMostRecentItem())
        }
    }

    @Test
    fun `shows not found for an unknown game`() = runTest {
        viewModel("missing").uiState.test {
            assertEquals(GameDetailUiState.NotFound, expectMostRecentItem())
        }
    }

    // Spec 009 AC-5
    @Test
    fun `shows how many cards and calls the game has`() = runTest {
        repository.add(testGame("a"))
        withContents(cards = 4, calls = 23)

        viewModel().uiState.test {
            val content = expectMostRecentItem() as GameDetailUiState.Content
            assertEquals(4, content.cardCount)
            assertEquals(23, content.callCount)
            assertFalse(content.isDeletePromptShown)
        }
    }

    // AC-5a
    @Test
    fun `an empty game is deleted at once without a prompt`() = runTest {
        repository.add(testGame("a"), testGame("b"))
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.effects.test {
                vm.onEvent(GameDetailEvent.DeleteTapped)
                assertEquals(GameDetailEffect.Deleted, awaitItem())
            }
            // No prompt in between, and no "not found" flash after.
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(listOf(GameId("b")), repository.saved.map { it.id })
    }

    // AC-5, AC-7
    @Test
    fun `a game with cards asks first then deletes on confirm`() = runTest {
        repository.add(testGame("a"))
        withContents(cards = 1, calls = 0)
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(GameDetailEvent.DeleteTapped)
            assertTrue((awaitItem() as GameDetailUiState.Content).isDeletePromptShown)
            assertEquals(0, repository.deleteCalls)

            vm.effects.test {
                vm.onEvent(GameDetailEvent.DeleteConfirmed)
                assertEquals(GameDetailEffect.Deleted, awaitItem())
            }
            val last = expectMostRecentItem()
            assertTrue(last is GameDetailUiState.Content, "keeps the screen while leaving, got $last")
        }
        assertEquals(emptyList(), repository.saved)
    }

    // AC-5: Calls alone are something to lose.
    @Test
    fun `a game with only calls asks first`() = runTest {
        repository.add(testGame("a"))
        withContents(cards = 0, calls = 3)
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(GameDetailEvent.DeleteTapped)
            assertTrue((awaitItem() as GameDetailUiState.Content).isDeletePromptShown)
        }
        assertEquals(0, repository.deleteCalls)
    }

    // AC-6
    @Test
    fun `dismissing the prompt deletes nothing`() = runTest {
        repository.add(testGame("a"))
        withContents(cards = 2, calls = 0)
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(GameDetailEvent.DeleteTapped)
            vm.onEvent(GameDetailEvent.DeleteDismissed)
            assertFalse((expectMostRecentItem() as GameDetailUiState.Content).isDeletePromptShown)
        }
        assertEquals(0, repository.deleteCalls)
        assertEquals(1, repository.saved.size)
    }

    // AC-16
    @Test
    fun `double confirm deletes once`() = runTest {
        repository.add(testGame("a"))
        withContents(cards = 1, calls = 0)
        val gate = CompletableDeferred<Unit>()
        repository.deleteGate = gate
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.effects.test {
                vm.onEvent(GameDetailEvent.DeleteTapped)
                vm.onEvent(GameDetailEvent.DeleteConfirmed)
                vm.onEvent(GameDetailEvent.DeleteConfirmed)
                vm.onEvent(GameDetailEvent.DeleteTapped)
                gate.complete(Unit)
                assertEquals(GameDetailEffect.Deleted, awaitItem())
                expectNoEvents()
            }
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, repository.deleteCalls)
    }

    // AC-17
    @Test
    fun `a delete failure keeps the game and reports it once`() = runTest {
        repository.add(testGame("a"))
        withContents(cards = 1, calls = 0)
        repository.failOnDelete = true
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.effects.test {
                vm.onEvent(GameDetailEvent.DeleteTapped)
                vm.onEvent(GameDetailEvent.DeleteConfirmed)
                expectNoEvents()
            }
            val failed = expectMostRecentItem() as GameDetailUiState.Content
            assertTrue(failed.deleteFailed)
            assertFalse(failed.isDeleting)
            assertFalse(failed.isDeletePromptShown)

            vm.onEvent(GameDetailEvent.DeleteErrorShown)
            assertFalse((awaitItem() as GameDetailUiState.Content).deleteFailed)
        }
        assertEquals(1, repository.saved.size)
    }

    @Test
    fun `delete is ignored before the game is loaded`() = runTest {
        repository.add(testGame("a"))
        repository.observeGate = CompletableDeferred()
        val vm = viewModel()

        vm.uiState.test {
            assertEquals(GameDetailUiState.Loading, awaitItem())
            vm.onEvent(GameDetailEvent.DeleteTapped)
            expectNoEvents()
        }
        assertEquals(0, repository.deleteCalls)
    }

    // AC-7: Room can report the row gone before the delete call returns.
    @Test
    fun `no not found while the delete is still under way`() = runTest {
        repository.add(testGame("a"))
        withContents(cards = 1, calls = 0)
        val gate = CompletableDeferred<Unit>()
        repository.deleteGate = gate
        repository.removeBeforeDeleteGate = true
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(GameDetailEvent.DeleteTapped)
            vm.onEvent(GameDetailEvent.DeleteConfirmed)
            val during = expectMostRecentItem()
            assertTrue(during is GameDetailUiState.Content && during.isDeleting, "got $during")
            vm.effects.test {
                gate.complete(Unit)
                assertEquals(GameDetailEffect.Deleted, awaitItem())
            }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a game already gone still leaves`() = runTest {
        repository.add(testGame("a"))
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            repository.contents.value = emptyMap()
            vm.effects.test {
                // The Game vanishes between the tap and the delete: Success(false), still gone.
                repository.deleteGate = CompletableDeferred<Unit>().also { gate ->
                    vm.onEvent(GameDetailEvent.DeleteTapped)
                    repository.remove(GameId("a"))
                    gate.complete(Unit)
                }
                assertEquals(GameDetailEffect.Deleted, awaitItem())
            }
            cancelAndIgnoreRemainingEvents()
        }
    }

    // AC-5a, AC-17
    @Test
    fun `an immediate delete that fails shows the error`() = runTest {
        repository.add(testGame("a"))
        repository.failOnDelete = true
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(GameDetailEvent.DeleteTapped)
            val failed = expectMostRecentItem() as GameDetailUiState.Content
            assertTrue(failed.deleteFailed)
            assertFalse(failed.isDeletePromptShown)
        }
        assertEquals(1, repository.saved.size)
    }

    @Test
    fun `confirm without an open prompt deletes nothing`() = runTest {
        repository.add(testGame("a"))
        withContents(cards = 1, calls = 0)
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(GameDetailEvent.DeleteConfirmed)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(0, repository.deleteCalls)
    }
}
