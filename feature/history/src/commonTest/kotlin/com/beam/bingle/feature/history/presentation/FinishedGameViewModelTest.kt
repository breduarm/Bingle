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
import com.beam.bingle.feature.history.domain.DeleteFinishedGameUseCase
import com.beam.bingle.feature.history.domain.FinishedGame
import com.beam.bingle.feature.history.domain.FinishedGameSummary
import com.beam.bingle.feature.history.domain.HistoryRepository
import com.beam.bingle.feature.history.domain.ObserveFinishedGameUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

class FinishedGameViewModelTest : MainDispatcherTest() {
    private val gameDao = FakeGameDao()
    private val playDao = FakePlayDao()

    private fun viewModel(id: String = "g1"): FinishedGameViewModel {
        val repository = DefaultHistoryRepository(gameDao, playDao)
        return FinishedGameViewModel(GameId(id), ObserveFinishedGameUseCase(repository), DeleteFinishedGameUseCase(repository)) { TimeZone.UTC }
    }

    private fun seedFinished() {
        gameDao.rows.value = listOf(
            FinishedGameRow(GameEntity("g1", "Bingo night", "2026-12-05", 1, 100), 0),
            FinishedGameRow(GameEntity("g2", "Other", "2026-12-06", 2, 200), 0),
        )
        playDao.rows = PlayRows(
            cards = listOf(CardEntity("a", "g1", null, "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65", 1)),
            calls = listOf(CallEntity("g1", 7, 1), CallEntity("g1", 52, 2)),
            activePatternIds = emptyList(),
            wins = emptyList(),
            isFinished = true,
        )
    }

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
        val unfinished = Game(GameId("g1"), "Tonight", LocalDate(2026, 12, 14), Instant.fromEpochMilliseconds(1))
        val broken = object : HistoryRepository {
            override fun observeFinishedGames(): Flow<List<FinishedGameSummary>> = emptyFlow()
            override fun observeGame(id: GameId): Flow<Game?> = flowOf(unfinished)
            override suspend fun loadFinishedGame(id: GameId): AppResult<FinishedGame?> = AppResult.Success(
                FinishedGame(unfinished, emptyList(), emptyList(), emptySet(), emptyList()),
            )
            override suspend fun delete(id: GameId): AppResult<Boolean> = AppResult.Success(false)
        }
        val vm = FinishedGameViewModel(GameId("g1"), ObserveFinishedGameUseCase(broken), DeleteFinishedGameUseCase(broken)) { TimeZone.UTC }

        vm.uiState.test { assertEquals(FinishedGameUiState.Error, expectMostRecentItem()) }
    }

    @Test
    fun `a read failure is error`() = runTest {
        gameDao.failure = IllegalStateException("disk")

        viewModel().uiState.test { assertEquals(FinishedGameUiState.Error, expectMostRecentItem()) }
    }

    // Spec 008 AC-2, AC-3: only the nickname and date of a finished Game can change, and the view follows them.
    @Test
    fun `the header follows an edit`() = runTest {
        gameDao.rows.value = listOf(FinishedGameRow(GameEntity("g1", "Bingo night", "2026-12-05", 1, 100), 0))
        playDao.rows = PlayRows(cards = emptyList(), calls = listOf(CallEntity("g1", 7, 1)), activePatternIds = emptyList(), wins = emptyList(), isFinished = true)

        viewModel().uiState.test {
            assertEquals("Bingo night", assertIs<FinishedGameUiState.Content>(expectMostRecentItem()).nickname)

            // Cards, Calls and wins never change once finished: they are read once, not again on an edit.
            playDao.rows = playDao.rows.copy(calls = listOf(CallEntity("g1", 9, 1)))
            gameDao.update("g1", nickname = "Friday at St. Mary's", date = "2026-11-30")

            val edited = assertIs<FinishedGameUiState.Content>(awaitItem())
            assertEquals("Friday at St. Mary's", edited.nickname)
            assertEquals(LocalDate(2026, 11, 30), edited.date)
            assertEquals(listOf(FinishedCallUi(1, 7, "B")), edited.calls)
        }
    }

    @Test
    fun `a game deleted while shown is not found`() = runTest {
        gameDao.rows.value = listOf(FinishedGameRow(GameEntity("g1", "Bingo night", "2026-12-05", 1, 100), 0))
        playDao.rows = PlayRows(cards = emptyList(), calls = emptyList(), activePatternIds = emptyList(), wins = emptyList(), isFinished = true)

        viewModel().uiState.test {
            assertIs<FinishedGameUiState.Content>(expectMostRecentItem())

            gameDao.rows.value = emptyList()

            assertEquals(FinishedGameUiState.NotFound, awaitItem())
        }
    }

    @Test
    fun `a failure while following the game is error`() = runTest {
        val finished = Game(GameId("g1"), "Bingo night", LocalDate(2026, 12, 5), Instant.fromEpochMilliseconds(1), Instant.fromEpochMilliseconds(100))
        val failing = object : HistoryRepository {
            override fun observeFinishedGames(): Flow<List<FinishedGameSummary>> = emptyFlow()
            override fun observeGame(id: GameId): Flow<Game?> = flow { throw IllegalStateException("disk") }
            override suspend fun loadFinishedGame(id: GameId): AppResult<FinishedGame?> =
                AppResult.Success(FinishedGame(finished, emptyList(), emptyList(), emptySet(), emptyList()))
            override suspend fun delete(id: GameId): AppResult<Boolean> = AppResult.Success(false)
        }
        val vm = FinishedGameViewModel(GameId("g1"), ObserveFinishedGameUseCase(failing), DeleteFinishedGameUseCase(failing)) { TimeZone.UTC }

        vm.uiState.test { assertEquals(FinishedGameUiState.Error, expectMostRecentItem()) }
    }

    // Spec 009 AC-5: a finished Game always asks; the prompt counts its Cards and Calls.
    @Test
    fun `delete asks first then deletes on confirm and leaves`() = runTest {
        seedFinished()
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(FinishedGameEvent.DeleteTapped)
            val prompt = assertIs<FinishedGameUiState.Content>(awaitItem())
            assertTrue(prompt.isDeletePromptShown)
            assertEquals(1, prompt.cards.size)
            assertEquals(2, prompt.calls.size)
            assertEquals(0, gameDao.deleteCalls)

            vm.effects.test {
                vm.onEvent(FinishedGameEvent.DeleteConfirmed)
                assertEquals(FinishedGameEffect.Deleted, awaitItem())
            }
            // AC-8: no "not found" flash while leaving.
            assertIs<FinishedGameUiState.Content>(expectMostRecentItem())
        }
        assertEquals(listOf("g2"), gameDao.rows.value.map { it.game.id })
    }

    // AC-6
    @Test
    fun `dismissing the prompt deletes nothing`() = runTest {
        seedFinished()
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(FinishedGameEvent.DeleteTapped)
            vm.onEvent(FinishedGameEvent.DeleteDismissed)
            assertFalse(assertIs<FinishedGameUiState.Content>(expectMostRecentItem()).isDeletePromptShown)
        }
        assertEquals(0, gameDao.deleteCalls)
    }

    // AC-16
    @Test
    fun `double confirm deletes once`() = runTest {
        seedFinished()
        val gate = CompletableDeferred<Unit>()
        gameDao.deleteGate = gate
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.effects.test {
                vm.onEvent(FinishedGameEvent.DeleteTapped)
                vm.onEvent(FinishedGameEvent.DeleteConfirmed)
                vm.onEvent(FinishedGameEvent.DeleteConfirmed)
                gate.complete(Unit)
                assertEquals(FinishedGameEffect.Deleted, awaitItem())
                expectNoEvents()
            }
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals(1, gameDao.deleteCalls)
    }

    // AC-17
    @Test
    fun `a delete failure keeps the game and reports it once`() = runTest {
        seedFinished()
        gameDao.deleteFailure = IllegalStateException("disk")
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.effects.test {
                vm.onEvent(FinishedGameEvent.DeleteTapped)
                vm.onEvent(FinishedGameEvent.DeleteConfirmed)
                expectNoEvents()
            }
            val failed = assertIs<FinishedGameUiState.Content>(expectMostRecentItem())
            assertTrue(failed.deleteFailed)
            assertFalse(failed.isDeleting)

            vm.onEvent(FinishedGameEvent.DeleteErrorShown)
            assertFalse(assertIs<FinishedGameUiState.Content>(awaitItem()).deleteFailed)
        }
        assertEquals(2, gameDao.rows.value.size)
    }

    // AC-8: Room can report the row gone before the delete call returns.
    @Test
    fun `no not found while the delete is still under way`() = runTest {
        seedFinished()
        val gate = CompletableDeferred<Unit>()
        gameDao.deleteGate = gate
        gameDao.removeBeforeDeleteGate = true
        val vm = viewModel()

        vm.uiState.test {
            expectMostRecentItem()
            vm.onEvent(FinishedGameEvent.DeleteTapped)
            vm.onEvent(FinishedGameEvent.DeleteConfirmed)
            assertTrue(assertIs<FinishedGameUiState.Content>(expectMostRecentItem()).isDeleting)
            vm.effects.test {
                gate.complete(Unit)
                assertEquals(FinishedGameEffect.Deleted, awaitItem())
            }
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `delete is ignored before the game is loaded`() = runTest {
        seedFinished()
        val vm = viewModel()

        // Not collected yet, so still Loading.
        vm.onEvent(FinishedGameEvent.DeleteTapped)
        vm.onEvent(FinishedGameEvent.DeleteConfirmed)
        vm.uiState.test {
            assertFalse(assertIs<FinishedGameUiState.Content>(expectMostRecentItem()).isDeletePromptShown)
        }
        assertEquals(0, gameDao.deleteCalls)
    }
}
