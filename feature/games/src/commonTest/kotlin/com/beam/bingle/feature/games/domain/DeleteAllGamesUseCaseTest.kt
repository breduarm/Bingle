package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.feature.games.presentation.testGame
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec 009 AC-15, AC-17. */
class DeleteAllGamesUseCaseTest {
    private val repository = FakeGameRepository()
    private val deleteAll = DeleteAllGamesUseCase(repository)

    @Test
    fun `deletes active and finished games`() = runTest {
        repository.add(testGame("a"), testGame("b"), testGame("f", finishedAtMs = 5))

        assertEquals(AppResult.Success(3), deleteAll())
        assertEquals(emptyList(), repository.saved)
    }

    @Test
    fun `a storage failure deletes nothing`() = runTest {
        repository.add(testGame("a"), testGame("b"))
        repository.failOnDelete = true

        assertEquals(AppResult.Failure(AppError.Storage), deleteAll())
        assertEquals(2, repository.saved.size)
    }
}
