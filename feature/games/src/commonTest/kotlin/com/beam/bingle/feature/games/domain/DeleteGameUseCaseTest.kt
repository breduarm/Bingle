package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.games.presentation.testGame
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec 009 AC-7, AC-10, AC-17. */
class DeleteGameUseCaseTest {
    private val repository = FakeGameRepository()
    private val deleteGame = DeleteGameUseCase(repository)

    @Test
    fun `deletes the game and leaves the others`() = runTest {
        repository.add(testGame("a"), testGame("b"))

        assertEquals(AppResult.Success(true), deleteGame(GameId("a")))
        assertEquals(listOf(GameId("b")), repository.saved.map { it.id })
    }

    @Test
    fun `a missing game is reported`() = runTest {
        assertEquals(AppResult.Success(false), deleteGame(GameId("missing")))
    }

    @Test
    fun `a storage failure deletes nothing`() = runTest {
        repository.add(testGame("a"))
        repository.failOnDelete = true

        assertEquals(AppResult.Failure(AppError.Storage), deleteGame(GameId("a")))
        assertEquals(listOf(GameId("a")), repository.saved.map { it.id })
    }
}
