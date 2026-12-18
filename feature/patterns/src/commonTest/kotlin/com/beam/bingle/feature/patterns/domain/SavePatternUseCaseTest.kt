package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.database.testing.FakePatternDao
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.feature.patterns.BUILT_IN_NAMES
import com.beam.bingle.feature.patterns.LETTER_T
import com.beam.bingle.feature.patterns.data.DefaultPatternRepository
import com.beam.bingle.feature.patterns.row
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class SavePatternUseCaseTest {
    private val dao = FakePatternDao()
    private val clock = FakeClock(Instant.fromEpochMilliseconds(50))
    private val save = SavePatternUseCase(DefaultPatternRepository(dao), FakeIdGenerator("p"), clock)

    private suspend fun save(name: String, shape: Set<Int> = LETTER_T, existing: PatternId? = null, anyway: Boolean = false) =
        save(existing, name, shape, BUILT_IN_NAMES, allowSameShape = anyway)

    @Test
    fun `a new pattern is saved with a trimmed name and a new id`() = runTest {
        assertEquals(SavePatternResult.Saved(PatternId("p1")), save("  Letter T "))

        assertEquals(listOf(row("p1", "Letter T", createdAt = 50)), dao.rows.value)
    }

    @Test
    fun `center only is not saved`() = runTest {
        val result = save("Dot", shape = setOf(CardLayout.CENTER))

        assertEquals(SavePatternResult.Invalid(PatternCheck(nameProblem = null, needsCell = true)), result)
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `name and shape problems are reported together`() = runTest {
        assertEquals(SavePatternResult.Invalid(PatternCheck(PatternNameProblem.EMPTY, needsCell = true)), save(" ", emptySet()))
    }

    @Test
    fun `a built-in name is taken`() = runTest {
        assertEquals(SavePatternResult.Invalid(PatternCheck(PatternNameProblem.TAKEN, needsCell = false)), save("blackout"))
    }

    @Test
    fun `a custom name is taken ignoring case`() = runTest {
        dao.rows.value = listOf(row("a", "Letter T"))

        assertEquals(SavePatternResult.Invalid(PatternCheck(PatternNameProblem.TAKEN, false)), save("LETTER T", setOf(1)))
    }

    @Test
    fun `an edit may keep its own name`() = runTest {
        dao.rows.value = listOf(row("a", "letter t", shape = setOf(1)))

        assertEquals(SavePatternResult.Saved(PatternId("a")), save("Letter T", setOf(1, 2), existing = PatternId("a")))
        assertEquals(listOf(row("a", "Letter T", shape = setOf(1, 2), createdAt = 1)), dao.rows.value)
    }

    @Test
    fun `a deleted pattern's name is free`() = runTest {
        dao.rows.value = listOf(row("a", "Letter T", deletedAt = 2))

        assertEquals(SavePatternResult.Saved(PatternId("p1")), save("Letter T", setOf(1)))
    }

    @Test
    fun `same shape as a built-in asks first`() = runTest {
        val result = save("Corners", setOf(0, 4, 20, 24))

        assertEquals(SavePatternResult.SameShape(BuiltInPattern.FOUR_CORNERS.pattern), result)
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `same shape as a custom pattern asks first`() = runTest {
        dao.rows.value = listOf(row("a", "Letter T"))

        assertEquals(PatternId("a"), (save("T again") as SavePatternResult.SameShape).pattern.id)
    }

    @Test
    fun `save anyway saves the same shape`() = runTest {
        assertEquals(SavePatternResult.Saved(PatternId("p1")), save("Corners", setOf(0, 4, 20, 24), anyway = true))
    }

    @Test
    fun `an edit is not the same shape as itself`() = runTest {
        dao.rows.value = listOf(row("a", "Letter T"))

        assertEquals(SavePatternResult.Saved(PatternId("a")), save("Big T", existing = PatternId("a")))
    }

    @Test
    fun `an edit of a deleted pattern is not found`() = runTest {
        dao.rows.value = listOf(row("a", "Letter T", deletedAt = 2))

        assertEquals(SavePatternResult.NotFound, save("Letter T", setOf(1), existing = PatternId("a")))
        assertEquals(2, dao.rows.value.single().deletedAtEpochMs)
    }

    @Test
    fun `a storage failure saves nothing`() = runTest {
        dao.failure = IllegalStateException("disk full")

        assertEquals(SavePatternResult.Failed(AppError.Storage), save("Letter T"))
    }

    /** Passes the pre-checks, then storage refuses: another screen took the name or deleted the Pattern meanwhile. */
    private fun racing(outcome: PatternSaveOutcome): SavePatternUseCase {
        val inner = DefaultPatternRepository(dao)
        val repository = object : PatternRepository by inner {
            override suspend fun save(id: PatternId, name: String, shape: Set<Int>, createdAt: Instant) = outcome
        }
        return SavePatternUseCase(repository, FakeIdGenerator("p"), clock)
    }

    @Test
    fun `a name taken while saving is reported as taken`() = runTest {
        val result = racing(PatternSaveOutcome.NAME_TAKEN)(null, "Letter T", LETTER_T, BUILT_IN_NAMES, allowSameShape = false)

        assertEquals(SavePatternResult.Invalid(PatternCheck(PatternNameProblem.TAKEN, needsCell = false)), result)
    }

    @Test
    fun `a pattern deleted while saving is not found`() = runTest {
        dao.rows.value = listOf(row("a", "Letter T"))

        val result = racing(PatternSaveOutcome.DELETED)(PatternId("a"), "Letter T", LETTER_T, BUILT_IN_NAMES, allowSameShape = false)

        assertEquals(SavePatternResult.NotFound, result)
    }
}
