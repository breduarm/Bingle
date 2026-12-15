package com.beam.bingle.feature.history.data

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.CallEntity
import com.beam.bingle.core.database.CardEntity
import com.beam.bingle.core.database.FinishedGamePatternEntity
import com.beam.bingle.core.database.FinishedGameRow
import com.beam.bingle.core.database.GameEntity
import com.beam.bingle.core.database.PlayRows
import com.beam.bingle.core.database.WinEntity
import com.beam.bingle.core.database.testing.FakeGameDao
import com.beam.bingle.core.database.testing.FakePlayDao
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Instant

class DefaultHistoryRepositoryTest {
    private val gameDao = FakeGameDao()
    private val playDao = FakePlayDao()
    private val repository = DefaultHistoryRepository(gameDao, playDao)
    private val cells = "14,16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65"
    private val draftCells = ",16,31,46,61,3,17,32,47,62,11,18,F,48,63,1,19,33,49,64,7,20,34,50,65"

    private fun game(id: String, finishedAt: Long?) = GameEntity(id, "Game $id", "2026-12-12", 1, finishedAt)

    // AC-11
    @Test
    fun `finished games keep the dao order and their win counts`() = runTest {
        gameDao.setRows(FinishedGameRow(game("late", 300), 2), FinishedGameRow(game("early", 100), 0))

        val summaries = repository.observeFinishedGames().first()

        assertEquals(listOf("late", "early"), summaries.map { it.game.id.value })
        assertEquals(listOf(2, 0), summaries.map { it.winCount })
        assertEquals(LocalDate(2026, 12, 12), summaries.first().game.date)
    }

    // AC-6, AC-17
    @Test
    fun `loads a finished game unchanged with drafts`() = runTest {
        gameDao.setRows(FinishedGameRow(game("g1", 900), 1))
        playDao.rows = PlayRows(
            cards = listOf(
                CardEntity("a", "g1", null, cells, 1),
                CardEntity("d", "g1", "draft", draftCells, 2),
            ),
            calls = listOf(CallEntity("g1", 52, 1), CallEntity("g1", 7, 2)),
            activePatternIds = listOf("x"),
            wins = listOf(WinEntity("g1", "a", "x", 7)),
            isFinished = true,
        )

        val finished = assertNotNullSuccess(repository.loadFinishedGame(GameId("g1")))

        assertEquals(Instant.fromEpochMilliseconds(900), finished.game.finishedAt)
        assertEquals(listOf("a", "d"), finished.cards.map { it.id.value })
        assertEquals(listOf(false, true), finished.cards.map { it.isDraft })
        assertEquals(listOf(52, 7), finished.calls)
        assertEquals(setOf(PatternId("x")), finished.activePatterns)
        assertEquals(listOf(Win(CardId("a"), PatternId("x"), 7)), finished.wins)
    }

    @Test
    fun `loads the custom patterns copied at the finish`() = runTest {
        gameDao.setRows(FinishedGameRow(game("g1", 900), 1))
        playDao.rows = PlayRows(emptyList(), listOf(CallEntity("g1", 7, 1)), listOf("p1"), emptyList(), isFinished = true)
        playDao.finishedPatterns = listOf(
            FinishedGamePatternEntity("g1", "p1", "Stamp", "0,1,5,6"),
            FinishedGamePatternEntity("g1", "bad", "Bad", "0,x"),
        )

        val finished = assertNotNullSuccess(repository.loadFinishedGame(GameId("g1")))

        assertEquals(listOf(WinPattern(PatternId("p1"), PatternName.Custom("Stamp"), listOf(setOf(0, 1, 5, 6)))), finished.customPatterns)
    }

    @Test
    fun `an unknown or active game is not loaded`() = runTest {
        gameDao.setRows(FinishedGameRow(game("active", null), 0))

        assertNull(success(repository.loadFinishedGame(GameId("active"))))
        assertNull(success(repository.loadFinishedGame(GameId("missing"))))
    }

    @Test
    fun `a storage exception becomes a storage error`() = runTest {
        gameDao.readFailure = IllegalStateException("disk")

        assertEquals(AppResult.Failure(AppError.Storage), repository.loadFinishedGame(GameId("g1")))
    }

    @Test
    fun `cancellation is not turned into an error`() = runTest {
        gameDao.readFailure = CancellationException("left the screen")

        assertFailsWith<CancellationException> { repository.loadFinishedGame(GameId("g1")) }
    }

    private fun <T> success(result: AppResult<T>): T = (result as AppResult.Success).value

    private fun <T : Any> assertNotNullSuccess(result: AppResult<T?>): T = kotlin.test.assertNotNull(success(result))

    // Spec 009 AC-8, AC-17
    @Test
    fun `deletes a game and reports a missing one or a failure`() = runTest {
        gameDao.setRows(FinishedGameRow(GameEntity("g1", "Bingo night", "2026-12-05", 1, 100), 0))

        assertEquals(AppResult.Success(true), repository.delete(GameId("g1")))
        assertEquals(AppResult.Success(false), repository.delete(GameId("g1")))
        gameDao.deleteFailure = IllegalStateException("disk")
        assertEquals(AppResult.Failure(AppError.Storage), repository.delete(GameId("g1")))
    }
}
