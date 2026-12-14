package com.beam.bingle.feature.patterns.data

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.database.testing.FakePatternDao
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.feature.patterns.domain.PatternSaveOutcome
import com.beam.bingle.feature.patterns.row
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DefaultPatternRepositoryTest {
    private val dao = FakePatternDao()
    private val repository = DefaultPatternRepository(dao)

    @Test
    fun `custom patterns are live ones by name ignoring case`() = runTest {
        dao.rows.value = listOf(row("1", "postage stamp"), row("2", "Gone", deletedAt = 3), row("3", "Diamond"), row("4", "bad", deletedAt = null).copy(cells = "x"))

        assertEquals(listOf("Diamond", "postage stamp").map { PatternName.Custom(it) }, repository.observeCustom().first().map { it.name })
    }

    @Test
    fun `get custom is null for a deleted or built-in id`() = runTest {
        dao.rows.value = listOf(row("1", "Gone", deletedAt = 3))

        assertEquals(AppResult.Success(null), repository.getCustom(PatternId("1")))
        assertEquals(AppResult.Success(null), repository.getCustom(PatternId("blackout")))
    }

    @Test
    fun `save maps a taken name and a deleted pattern`() = runTest {
        dao.rows.value = listOf(row("1", "Letter T"), row("2", "Gone", deletedAt = 3))

        assertEquals(PatternSaveOutcome.NAME_TAKEN, repository.save(PatternId("9"), "letter t", setOf(1), Instant.fromEpochMilliseconds(5)))
        assertEquals(PatternSaveOutcome.DELETED, repository.save(PatternId("2"), "Back", setOf(1), Instant.fromEpochMilliseconds(5)))
        assertEquals(PatternSaveOutcome.SAVED, repository.save(PatternId("9"), "New", setOf(1), Instant.fromEpochMilliseconds(5)))
    }

    @Test
    fun `failures are storage errors`() = runTest {
        dao.failure = IllegalStateException("disk")

        assertEquals(AppResult.Failure(AppError.Storage), repository.customPatterns())
        assertEquals(AppResult.Failure(AppError.Storage), repository.activeGameCount(PatternId("1")))
        assertEquals(AppResult.Failure(AppError.Storage), repository.delete(PatternId("1"), Instant.fromEpochMilliseconds(5)))
        assertEquals(PatternSaveOutcome.FAILED, repository.save(PatternId("1"), "A", setOf(1), Instant.fromEpochMilliseconds(5)))
    }

    @Test
    fun `delete is soft and counts active games`() = runTest {
        dao.rows.value = listOf(row("1", "Letter T"))
        dao.activeGameCounts = mapOf("1" to 2)

        assertEquals(AppResult.Success(2), repository.activeGameCount(PatternId("1")))
        assertEquals(AppResult.Success(true), repository.delete(PatternId("1"), Instant.fromEpochMilliseconds(5)))
        assertEquals(5, dao.rows.value.single().deletedAtEpochMs)
        assertEquals(listOf("1"), dao.removedFromGames)
    }
}
