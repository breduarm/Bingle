package com.beam.bingle.feature.games.presentation

import app.cash.turbine.test
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.games.domain.CreateGameUseCase
import com.beam.bingle.feature.games.domain.FakeGameRepository
import com.beam.bingle.feature.games.domain.Nickname
import com.beam.bingle.feature.games.domain.TodayProvider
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

class CreateGameViewModelTest : MainDispatcherTest() {
    private val repository = FakeGameRepository()
    private val clock = FakeClock(Instant.parse("2026-12-13T03:00:00Z")) // Dec 12, 22:00 in Guayaquil
    private val today = TodayProvider(clock) { TimeZone.of("America/Guayaquil") }
    private val viewModel = CreateGameViewModel(CreateGameUseCase(repository, FakeIdGenerator(), clock), today)

    @Test
    fun `starts with today in the device time zone and empty nickname`() {
        val state = viewModel.uiState.value

        assertEquals(LocalDate(2026, 12, 12), state.date)
        assertEquals("", state.nickname)
        assertEquals(0, state.nicknameLength)
        assertEquals(Nickname.MAX_LENGTH, state.maxNicknameLength)
        assertNull(state.error)
        assertFalse(state.isSaving)
    }

    @Test
    fun `navigates to detail of the new game on success`() = runTest {
        viewModel.effects.test {
            viewModel.onEvent(CreateGameEvent.NicknameChanged("  Friday at St. Mary's "))
            viewModel.onEvent(CreateGameEvent.DateChanged(LocalDate(2026, 12, 19)))
            viewModel.onEvent(CreateGameEvent.Confirm)

            assertEquals(CreateGameEffect.NavigateToDetail("id-1"), awaitItem())
        }
        assertEquals("Friday at St. Mary's", repository.saved.single().nickname)
        assertEquals(LocalDate(2026, 12, 19), repository.saved.single().date)
    }

    @Test
    fun `shows required error and saves nothing`() = runTest {
        viewModel.onEvent(CreateGameEvent.NicknameChanged("   "))
        viewModel.onEvent(CreateGameEvent.Confirm)

        assertEquals(CreateGameError.NicknameRequired, viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isSaving)
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `shows too long error and saves nothing`() = runTest {
        viewModel.onEvent(CreateGameEvent.NicknameChanged("a".repeat(41)))
        viewModel.onEvent(CreateGameEvent.Confirm)

        assertEquals(CreateGameError.NicknameTooLong, viewModel.uiState.value.error)
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `counts nickname length in user visible characters`() {
        viewModel.onEvent(CreateGameEvent.NicknameChanged(" 🇪🇨 é "))

        assertEquals(3, viewModel.uiState.value.nicknameLength)
    }

    @Test
    fun `flags the nickname as over the limit only past 40 characters`() {
        viewModel.onEvent(CreateGameEvent.NicknameChanged("a".repeat(40)))
        assertFalse(viewModel.uiState.value.isNicknameOverLimit)

        viewModel.onEvent(CreateGameEvent.NicknameChanged("a".repeat(41)))
        assertTrue(viewModel.uiState.value.isNicknameOverLimit)
    }

    @Test
    fun `editing the nickname clears the error`() = runTest {
        viewModel.onEvent(CreateGameEvent.Confirm)
        viewModel.onEvent(CreateGameEvent.NicknameChanged("B"))

        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `cancel saves nothing and closes`() = runTest {
        viewModel.effects.test {
            viewModel.onEvent(CreateGameEvent.NicknameChanged("Unsaved"))
            viewModel.onEvent(CreateGameEvent.Cancel)

            assertEquals(CreateGameEffect.Close, awaitItem())
        }
        assertEquals(0, repository.createCalls)
    }

    @Test
    fun `double confirm saves exactly one game`() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.createGate = gate
        viewModel.onEvent(CreateGameEvent.NicknameChanged("Bingo night"))

        viewModel.onEvent(CreateGameEvent.Confirm)
        assertTrue(viewModel.uiState.value.isSaving)
        viewModel.onEvent(CreateGameEvent.Confirm)
        gate.complete(Unit)

        assertEquals(1, repository.createCalls)
        assertEquals(1, repository.saved.size)
    }

    @Test
    fun `confirm after a successful save creates nothing more`() = runTest {
        viewModel.onEvent(CreateGameEvent.NicknameChanged("Bingo night"))
        viewModel.onEvent(CreateGameEvent.Confirm)

        viewModel.onEvent(CreateGameEvent.Confirm)

        assertEquals(1, repository.createCalls)
    }

    @Test
    fun `cancel while saving is ignored and the save still navigates`() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.createGate = gate
        viewModel.onEvent(CreateGameEvent.NicknameChanged("Bingo night"))

        viewModel.effects.test {
            viewModel.onEvent(CreateGameEvent.Confirm)
            viewModel.onEvent(CreateGameEvent.Cancel)
            gate.complete(Unit)

            assertEquals(CreateGameEffect.NavigateToDetail("id-1"), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `keeps input and shows error when save fails`() = runTest {
        repository.failOnCreate = true
        viewModel.onEvent(CreateGameEvent.NicknameChanged("Bingo night"))
        viewModel.onEvent(CreateGameEvent.DateChanged(LocalDate(2026, 12, 19)))

        viewModel.onEvent(CreateGameEvent.Confirm)

        val state = viewModel.uiState.value
        assertEquals(CreateGameError.SaveFailed, state.error)
        assertEquals("Bingo night", state.nickname)
        assertEquals(LocalDate(2026, 12, 19), state.date)
        assertFalse(state.isSaving)
        assertTrue(repository.saved.isEmpty())
    }

    // Same as "Edit game" (spec 008): any change to the form clears the error.
    @Test
    fun `changing the date clears the error`() = runTest {
        viewModel.onEvent(CreateGameEvent.Confirm)
        viewModel.onEvent(CreateGameEvent.DateChanged(LocalDate(2026, 12, 19)))

        assertNull(viewModel.uiState.value.error)
    }
}
