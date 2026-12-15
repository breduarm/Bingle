package com.beam.bingle.feature.games.presentation

import app.cash.turbine.test
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.games.domain.FakeGameRepository
import com.beam.bingle.feature.games.domain.ObserveGameUseCase
import com.beam.bingle.feature.games.domain.TodayProvider
import com.beam.bingle.feature.games.domain.UpdateGameUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Spec 008 AC-1 to AC-6: "Edit game" is Create game's form, filled in, that saves over the Game. */
class EditGameViewModelTest : MainDispatcherTest() {
    private val repository = FakeGameRepository()
    private val today = TodayProvider(FakeClock(Instant.parse("2026-12-14T12:00:00Z"))) { TimeZone.UTC }
    private val game = testGame("g1", nickname = "Bingo night", date = LocalDate(2026, 12, 12))

    private fun viewModel(id: String = "g1") =
        EditGameViewModel(GameId(id), ObserveGameUseCase(repository), UpdateGameUseCase(repository), today)

    @Test
    fun `opens with the current nickname and date`() {
        repository.add(game)

        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals("Bingo night", state.nickname)
        assertEquals(11, state.nicknameLength)
        assertEquals(LocalDate(2026, 12, 12), state.date)
        assertNull(state.error)
    }

    @Test
    fun `saves the new nickname and date and reports confirmed`() = runTest {
        repository.add(game)
        val vm = viewModel()

        vm.effects.test {
            vm.onEvent(CreateGameEvent.NicknameChanged("  Friday at St. Mary's "))
            vm.onEvent(CreateGameEvent.DateChanged(LocalDate(2027, 1, 2)))
            vm.onEvent(CreateGameEvent.Confirm)
            assertEquals(CreateGameEffect.Confirmed, awaitItem())
        }
        assertEquals(game.copy(nickname = "Friday at St. Mary's", date = LocalDate(2027, 1, 2)), repository.saved.single())
    }

    // AC-4
    @Test
    fun `confirming the same nickname and date reports confirmed without saving`() = runTest {
        repository.add(game)
        val vm = viewModel()

        vm.effects.test {
            vm.onEvent(CreateGameEvent.NicknameChanged(" Bingo night "))
            vm.onEvent(CreateGameEvent.Confirm)
            assertEquals(CreateGameEffect.Confirmed, awaitItem())
        }
        assertEquals(0, repository.updateCalls)
    }

    // AC-4; spec 012 AC-9: a cancel is told apart from a confirm, so setup step 1 only goes on after a confirm.
    @Test
    fun `cancel closes without saving`() = runTest {
        repository.add(game)
        val vm = viewModel()
        vm.onEvent(CreateGameEvent.NicknameChanged("Other"))

        vm.effects.test {
            vm.onEvent(CreateGameEvent.Cancel)
            assertEquals(CreateGameEffect.Close, awaitItem())
        }
        assertEquals(0, repository.updateCalls)
        assertEquals(game, repository.saved.single())
    }

    @Test
    fun `invalid nicknames show the create game errors and save nothing`() {
        repository.add(game)
        val vm = viewModel()

        vm.onEvent(CreateGameEvent.NicknameChanged("   "))
        vm.onEvent(CreateGameEvent.Confirm)
        assertEquals(CreateGameError.NicknameRequired, vm.uiState.value.error)

        vm.onEvent(CreateGameEvent.NicknameChanged("a".repeat(41)))
        assertTrue(vm.uiState.value.isNicknameOverLimit)
        vm.onEvent(CreateGameEvent.Confirm)
        assertEquals(CreateGameError.NicknameTooLong, vm.uiState.value.error)
        assertFalse(vm.uiState.value.isSaving)
        assertEquals(0, repository.updateCalls)
    }

    // AC-5
    @Test
    fun `double confirm saves once`() = runTest {
        repository.add(game)
        val gate = CompletableDeferred<Unit>()
        repository.updateGate = gate
        val vm = viewModel()
        vm.onEvent(CreateGameEvent.NicknameChanged("Renamed"))

        vm.effects.test {
            vm.onEvent(CreateGameEvent.Confirm)
            vm.onEvent(CreateGameEvent.Confirm)
            vm.onEvent(CreateGameEvent.Cancel) // ignored while saving
            assertTrue(vm.uiState.value.isSaving)
            gate.complete(Unit)
            assertEquals(CreateGameEffect.Confirmed, awaitItem())
            expectNoEvents()
        }
        assertEquals(1, repository.updateCalls)
    }

    // AC-6
    @Test
    fun `a save failure keeps the input and shows an error`() {
        repository.add(game)
        repository.failOnUpdate = true
        val vm = viewModel()
        vm.onEvent(CreateGameEvent.NicknameChanged("Renamed"))
        vm.onEvent(CreateGameEvent.DateChanged(LocalDate(2027, 1, 2)))

        vm.onEvent(CreateGameEvent.Confirm)

        val state = vm.uiState.value
        assertEquals(CreateGameError.SaveFailed, state.error)
        assertFalse(state.isSaving)
        assertEquals("Renamed", state.nickname)
        assertEquals(LocalDate(2027, 1, 2), state.date)
        assertEquals(game, repository.saved.single())
    }

    @Test
    fun `a game deleted meanwhile is a save failure`() {
        repository.add(game)
        val vm = viewModel()
        repository.remove(game.id)
        vm.onEvent(CreateGameEvent.NicknameChanged("Renamed"))

        vm.onEvent(CreateGameEvent.Confirm)

        assertEquals(CreateGameError.SaveFailed, vm.uiState.value.error)
    }

    @Test
    fun `a game that can't be opened closes the editor`() = runTest {
        val vm = viewModel("missing")

        vm.effects.test { assertEquals(CreateGameEffect.Close, awaitItem()) }
    }

    @Test
    fun `a read failure closes the editor and ignores confirm`() = runTest {
        repository.readFailure = IllegalStateException("broken")
        val vm = viewModel()

        vm.effects.test {
            assertEquals(CreateGameEffect.Close, awaitItem())
            vm.onEvent(CreateGameEvent.Confirm)
            expectNoEvents()
        }
        assertEquals(0, repository.updateCalls)
    }

    @Test
    fun `nothing is saved while loading and the loaded values win`() = runTest {
        repository.add(game)
        val gate = CompletableDeferred<Unit>()
        repository.observeGate = gate
        val vm = viewModel()
        assertTrue(vm.uiState.value.isLoading)

        vm.effects.test {
            vm.onEvent(CreateGameEvent.NicknameChanged("Too early"))
            vm.onEvent(CreateGameEvent.Confirm)
            expectNoEvents()
            gate.complete(Unit)
        }

        assertEquals(0, repository.updateCalls)
        assertFalse(vm.uiState.value.isLoading)
        assertEquals("Bingo night", vm.uiState.value.nickname)
    }
}
