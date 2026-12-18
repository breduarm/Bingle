package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.database.testing.FakePatternDao
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.feature.patterns.BUILT_IN_NAMES
import com.beam.bingle.feature.patterns.LETTER_T
import com.beam.bingle.feature.patterns.data.DefaultPatternRepository
import com.beam.bingle.feature.patterns.row
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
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
            override suspend fun save(id: PatternId, name: String, shape: Set<Int>, createdAt: Instant, kind: PatternKind) = outcome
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

    // Spec 014: lucky Patterns.

    private val pair = setOf(0, 1)

    private suspend fun saveLucky(name: String, shape: Set<Int> = pair, existing: PatternId? = null, anyway: Boolean = false) =
        save(existing, name, shape, BUILT_IN_NAMES, allowSameShape = anyway, kind = PatternKind.LUCKY)

    // AC-30a
    @Test
    fun `a new lucky pattern is saved as lucky and the center alone is a shape`() = runTest {
        assertEquals(SavePatternResult.Saved(PatternId("p1")), saveLucky("Pair"))
        assertEquals(SavePatternResult.Saved(PatternId("p2")), saveLucky("Dot", shape = setOf(CardLayout.CENTER)))
        assertEquals(SavePatternResult.Invalid(PatternCheck(nameProblem = null, needsCell = true)), saveLucky("None", shape = emptySet()))

        assertEquals(listOf(true, true), dao.rows.value.map { it.isLucky })
    }

    // AC-30a: names are unique among lucky Patterns only.
    @Test
    fun `lucky names are checked among lucky patterns only`() = runTest {
        dao.rows.value = listOf(row("r", "Kite", shape = setOf(5)), row("l", "Arc", shape = setOf(6), isLucky = true))

        assertIs<SavePatternResult.Saved>(saveLucky("X"))
        assertIs<SavePatternResult.Saved>(saveLucky("kite", shape = setOf(7)))
        assertEquals(PatternNameProblem.TAKEN, (saveLucky("arc", shape = setOf(8)) as SavePatternResult.Invalid).check.nameProblem)
        assertEquals(PatternNameProblem.TAKEN, (saveLucky("+", shape = setOf(9)) as SavePatternResult.Invalid).check.nameProblem)
        // And a regular Pattern may take a lucky name.
        assertIs<SavePatternResult.Saved>(save("Arc", shape = setOf(1, 2)))
    }

    // AC-30a: a lucky shape is never shared, not even with "Save anyway".
    @Test
    fun `a shape another lucky pattern has is refused and names it`() = runTest {
        val plus = LuckyBuiltInPattern.PLUS.pattern

        assertEquals(SavePatternResult.ShapeTaken(plus), saveLucky("Cross", shape = plus.preview, anyway = true))
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `a lucky shape may match a regular pattern and a regular shape may match a lucky one`() = runTest {
        assertIs<SavePatternResult.Saved>(saveLucky("Big X", shape = BuiltInPattern.X.pattern.preview))
        assertIs<SavePatternResult.Saved>(save("Plus", shape = LuckyBuiltInPattern.PLUS.pattern.preview))
    }

    // AC-30b
    @Test
    fun `editing a lucky pattern renames it and keeps its shape`() = runTest {
        dao.rows.value = listOf(row("l", "Pair", shape = pair, isLucky = true))

        assertEquals(SavePatternResult.Saved(PatternId("l")), save(PatternId("l"), "Twins", setOf(3, 4), BUILT_IN_NAMES, allowSameShape = false))

        val stored = dao.rows.value.single()
        assertEquals("Twins", stored.name)
        assertEquals("0,1", stored.cells)
        assertTrue(stored.isLucky)
    }

    @Test
    fun `a regular pattern's same-shape check ignores lucky patterns`() = runTest {
        dao.rows.value = listOf(row("l", "Lucky T", isLucky = true))

        assertIs<SavePatternResult.Saved>(save("Letter T"))
    }
}

