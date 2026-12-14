package com.beam.bingle.feature.history.presentation

import app.cash.turbine.test
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.CallEntity
import com.beam.bingle.core.database.CardEntity
import com.beam.bingle.core.database.FinishedGameRow
import com.beam.bingle.core.database.GameEntity
import com.beam.bingle.core.database.PlayRows
import com.beam.bingle.core.database.testing.FakePlayDao
import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.history.data.DefaultHistoryRepository
import com.beam.bingle.feature.history.data.FakeGameDao
import com.beam.bingle.feature.history.domain.FinishedGame
import com.beam.bingle.feature.history.domain.FinishedGameSummary
import com.beam.bingle.feature.history.domain.HistoryRepository
import com.beam.bingle.feature.history.domain.LoadFinishedGameUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class FinishedGameViewModelTest : MainDispatcherTest() {
    private val gameDao = FakeGameDao()
    private val playDao = FakePlayDao()

    private fun viewModel(id: String = "g1") =
        FinishedGameViewModel(GameId(id), LoadFinishedGameUseCase(DefaultHistoryRepository(gameDao, playDao))) { TimeZone.UTC }

    @Test
    fun `shows the finished game`() = runTest {
        gameDao.rows.value = listOf(FinishedGameRow(GameEntity("g1", "Bingo night", "2026-12-05", 1, 100), 0))
        playDao.rows = PlayRows(
            cards = listOf(CardEntity("a", "g1", null, "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65", 1)),
            calls = listOf(CallEntity("g1", 7, 1)),
            activePatternIds = emptyList(),
            wins = emptyList(),
            isFinished = true,
        )

        viewModel().uiState.test {
            val content = assertIs<FinishedGameUiState.Content>(expectMostRecentItem())
            assertEquals("Bingo night", content.nickname)
            assertEquals(listOf(FinishedCallUi(1, 7, "B")), content.calls)
            assertEquals(listOf("a"), content.cards.map { it.id })
        }
    }

    @Test
    fun `an unknown or active game is not found`() = runTest {
        gameDao.rows.value = listOf(FinishedGameRow(GameEntity("active", "Tonight", "2026-12-14", 1, null), 0))

        viewModel("active").uiState.test { assertEquals(FinishedGameUiState.NotFound, expectMostRecentItem()) }
        viewModel("missing").uiState.test { assertEquals(FinishedGameUiState.NotFound, expectMostRecentItem()) }
    }

    @Test
    fun `a game the view cannot build is error not a crash`() = runTest {
        // The repository never returns an unfinished Game; if it did, the view must say so instead of crashing.
        val broken = object : HistoryRepository {
            override fun observeFinishedGames(): Flow<List<FinishedGameSummary>> = emptyFlow()
            override suspend fun loadFinishedGame(id: GameId): AppResult<FinishedGame?> = AppResult.Success(
                FinishedGame(Game(id, "Tonight", LocalDate(2026, 12, 14), Instant.fromEpochMilliseconds(1)), emptyList(), emptyList(), emptySet(), emptyList()),
            )
        }
        val vm = FinishedGameViewModel(GameId("g1"), LoadFinishedGameUseCase(broken)) { TimeZone.UTC }

        vm.uiState.test { assertEquals(FinishedGameUiState.Error, expectMostRecentItem()) }
    }

    @Test
    fun `a read failure is error`() = runTest {
        gameDao.failure = IllegalStateException("disk")

        viewModel().uiState.test { assertEquals(FinishedGameUiState.Error, expectMostRecentItem()) }
    }
}
