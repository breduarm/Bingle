package com.beam.bingle.feature.play.presentation

import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.play.GAME
import com.beam.bingle.feature.play.domain.FakePlayRepository
import com.beam.bingle.feature.play.domain.ObservePlayEntryUseCase
import com.beam.bingle.feature.play.standardRows
import com.beam.bingle.feature.play.testCard
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PlayEntryViewModelTest : MainDispatcherTest() {
    private val repository = FakePlayRepository()
    private val draft = testCard("d", *standardRows().also { it[0] = listOf(null, 16, 31, 46, 61) })

    private suspend fun state() = PlayEntryViewModel(GameId(GAME), ObservePlayEntryUseCase(repository))
        .uiState.filterNot { it == PlayEntryUiState.Loading }.first()

    // AC-2
    @Test
    fun `disabled with no cards or only drafts`() = runTest {
        assertEquals(PlayEntryUiState.Disabled, state())

        repository.cards = listOf(draft)

        assertEquals(PlayEntryUiState.Disabled, state())
    }

    // AC-1
    @Test
    fun `enabled with one complete card`() = runTest {
        repository.cards = listOf(draft, testCard("a"))

        assertEquals(PlayEntryUiState.Enabled(callCount = 0), state())
    }

    // AC-3
    @Test
    fun `resume shows the call count`() = runTest {
        repository.cards = listOf(testCard("a"))
        repository.state.value = repository.state.value.copy(calls = listOf(7, 52))

        assertEquals(PlayEntryUiState.Enabled(callCount = 2), state())
    }

    // Spec 004 AC-7
    @Test
    fun `a finished game hides the play entry`() = runTest {
        repository.cards = listOf(testCard("a"))
        repository.state.value = repository.state.value.copy(calls = listOf(7), isFinished = true)

        assertEquals(PlayEntryUiState.Hidden, state())
    }

    @Test
    fun `a read failure hides the entry point`() = runTest {
        repository.observeFailure = IllegalStateException("disk")

        assertEquals(PlayEntryUiState.Error, state())
    }
}
