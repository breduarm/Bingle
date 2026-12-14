package com.beam.bingle.feature.games.presentation

import app.cash.turbine.test
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.games.domain.CreateGameResult
import com.beam.bingle.feature.games.domain.CreateGameUseCase
import com.beam.bingle.feature.games.domain.FakeGameRepository
import com.beam.bingle.feature.games.domain.ObserveGameUseCase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class GameDetailViewModelTest : MainDispatcherTest() {
    private val repository = FakeGameRepository()

    @Test
    fun `shows nickname and date of the game`() = runTest {
        repository.add(testGame("a", nickname = "Friday at St. Mary's", date = LocalDate(2026, 12, 12)))

        GameDetailViewModel(GameId("a"), ObserveGameUseCase(repository)).uiState.test {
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

        GameDetailViewModel(id, ObserveGameUseCase(repository)).uiState.test {
            assertEquals(GameDetailUiState.Content("Bingo night", LocalDate(2026, 12, 12)), expectMostRecentItem())
        }
    }

    @Test
    fun `shows error when the game cannot be read`() = runTest {
        repository.readFailure = IllegalStateException("database unreadable")

        GameDetailViewModel(GameId("a"), ObserveGameUseCase(repository)).uiState.test {
            assertEquals(GameDetailUiState.Error, expectMostRecentItem())
        }
    }

    // Spec 004 AC-7
    @Test
    fun `a finished game is finished state`() = runTest {
        repository.add(testGame("a").copy(finishedAt = Instant.fromEpochMilliseconds(9)))

        GameDetailViewModel(GameId("a"), ObserveGameUseCase(repository)).uiState.test {
            assertEquals(GameDetailUiState.Finished, expectMostRecentItem())
        }
    }

    @Test
    fun `shows not found for an unknown game`() = runTest {
        GameDetailViewModel(GameId("missing"), ObserveGameUseCase(repository)).uiState.test {
            assertEquals(GameDetailUiState.NotFound, expectMostRecentItem())
        }
    }
}
