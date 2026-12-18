package com.beam.bingle.feature.patterns.presentation

import app.cash.turbine.test
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.database.testing.FakePatternDao
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.patterns.BUILT_IN_NAMES
import com.beam.bingle.feature.patterns.LETTER_T
import com.beam.bingle.feature.patterns.data.DefaultPatternRepository
import com.beam.bingle.feature.patterns.domain.CountActiveGamesUseCase
import com.beam.bingle.feature.patterns.domain.DeletePatternUseCase
import com.beam.bingle.feature.patterns.domain.LoadPatternUseCase
import com.beam.bingle.feature.patterns.domain.ObservePatternLibraryUseCase
import com.beam.bingle.feature.patterns.domain.SavePatternUseCase
import com.beam.bingle.feature.patterns.row
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class PatternEditorViewModelTest : MainDispatcherTest() {
    private val dao = FakePatternDao()
    private val clock = FakeClock(Instant.fromEpochMilliseconds(50))

    private fun viewModel(id: String? = null, kind: PatternKind = PatternKind.REGULAR): PatternEditorViewModel {
        val repository = DefaultPatternRepository(dao)
        return PatternEditorViewModel(
            id?.let(::PatternId), BuiltInPatternNames(BUILT_IN_NAMES), kind, ObservePatternLibraryUseCase(repository), LoadPatternUseCase(repository),
            SavePatternUseCase(repository, FakeIdGenerator("p"), clock), CountActiveGamesUseCase(repository), DeletePatternUseCase(repository, clock),
        )
    }

    private val PatternEditorViewModel.state get() = uiState.value

    private val PatternEditorViewModel.shape get() = state.cells.filter { it.isSelected }.map { it.index }.toSet()

    private fun PatternEditorViewModel.draw(vararg cells: Int) = cells.forEach { onEvent(PatternEditorEvent.ToggleCell(it)) }

    private fun PatternEditorViewModel.name(name: String) = onEvent(PatternEditorEvent.NameChanged(name))

    // AC-8 to AC-10

    @Test
    fun `a new pattern starts empty with a free center`() = runTest {
        val state = viewModel().state

        assertTrue(state.isNew)
        assertEquals(25, state.cells.size)
        assertTrue(state.cells.none { it.isSelected })
        assertEquals(listOf(CardLayout.CENTER), state.cells.filter { it.isCenter }.map { it.index })
        assertEquals("", state.name)
        assertEquals(0, state.cellCount)
        assertFalse(state.canDelete)
    }

    @Test
    fun `cells know their column and row`() = runTest {
        val cell = viewModel().state.cells[7]

        assertEquals(Column.N, cell.column)
        assertEquals(2, cell.row)
    }

    @Test
    fun `toggle adds and removes a cell`() = runTest {
        val vm = viewModel()

        vm.draw(0, 4, 0)

        assertEquals(setOf(4), vm.shape)
        assertEquals(1, vm.state.cellCount)
    }

    @Test
    fun `the center toggles`() = runTest {
        val vm = viewModel()

        vm.draw(CardLayout.CENTER)

        assertEquals(setOf(CardLayout.CENTER), vm.shape)
    }

    @Test
    fun `an index outside the grid is ignored`() = runTest {
        val vm = viewModel()

        vm.draw(-1, 25)

        assertTrue(vm.shape.isEmpty())
    }

    @Test
    fun `clear empties the shape`() = runTest {
        val vm = viewModel()
        vm.draw(0, 1, 2)

        vm.onEvent(PatternEditorEvent.Clear)

        assertTrue(vm.shape.isEmpty())
        assertEquals(0, vm.state.cellCount)
    }

    @Test
    fun `the name length counts user-visible characters`() = runTest {
        val vm = viewModel()

        vm.name(" 🎱 T ")

        assertEquals(3, vm.state.nameLength)
    }

    // AC-7

    @Test
    fun `opening an existing pattern shows its name and shape`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))

        val vm = viewModel("t")

        assertFalse(vm.state.isNew)
        assertEquals("Letter T", vm.state.name)
        assertEquals(LETTER_T, vm.shape)
        assertTrue(vm.state.canDelete)
    }

    @Test
    fun `a built-in id is not found`() = runTest {
        val vm = viewModel(BuiltInPattern.X.id.value)

        assertEquals(PatternEditorError.NOT_FOUND, vm.state.error)
        assertTrue(vm.state.cells.isEmpty())
        assertFalse(vm.state.canDelete)
    }

    @Test
    fun `a read failure shows the load error`() = runTest {
        dao.failure = IllegalStateException("disk")

        assertEquals(PatternEditorError.LOAD_FAILED, viewModel("t").state.error)
    }

    // AC-11 to AC-17

    @Test
    fun `save trims the name and emits saved`() = runTest {
        val vm = viewModel()
        vm.effects.test {
            vm.draw(*LETTER_T.toIntArray())
            vm.name("  Letter T ")

            vm.onEvent(PatternEditorEvent.Save)

            assertEquals(PatternEditorEffect.Saved("p1"), awaitItem())
        }
        assertEquals(listOf(row("p1", "Letter T", createdAt = 50)), dao.rows.value)
        assertTrue(vm.state.isSaving)
    }

    @Test
    fun `double save saves once`() = runTest {
        val vm = viewModel()
        vm.draw(1)
        vm.name("Dot")
        vm.effects.test {
            vm.onEvent(PatternEditorEvent.Save)
            vm.onEvent(PatternEditorEvent.Save)

            assertEquals(PatternEditorEffect.Saved("p1"), awaitItem())
            expectNoEvents()
        }
        assertEquals(1, dao.rows.value.size)
    }

    @Test
    fun `center only and no name show both problems`() = runTest {
        val vm = viewModel()
        vm.draw(CardLayout.CENTER)

        vm.onEvent(PatternEditorEvent.Save)

        assertTrue(vm.state.needsCell)
        assertEquals(PatternNameProblem.EMPTY, vm.state.nameProblem)
        assertFalse(vm.state.isSaving)
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `problems clear when the input changes`() = runTest {
        val vm = viewModel()
        vm.onEvent(PatternEditorEvent.Save)

        vm.draw(1)
        vm.name("D")

        assertFalse(vm.state.needsCell)
        assertNull(vm.state.nameProblem)
    }

    @Test
    fun `a taken name is shown`() = runTest {
        val vm = viewModel()
        vm.draw(1)
        vm.name("x")

        vm.onEvent(PatternEditorEvent.Save)

        assertEquals(PatternNameProblem.TAKEN, vm.state.nameProblem)
    }

    @Test
    fun `a name over 30 characters is too long`() = runTest {
        val vm = viewModel()
        vm.draw(1)
        vm.name("a".repeat(31))

        vm.onEvent(PatternEditorEvent.Save)

        assertEquals(PatternNameProblem.TOO_LONG, vm.state.nameProblem)
    }

    @Test
    fun `same shape asks then save anyway saves`() = runTest {
        val vm = viewModel()
        vm.draw(0, 4, 20, 24)
        vm.name("Corners")

        vm.onEvent(PatternEditorEvent.Save)
        assertEquals(PatternEditorDialog.SameShape(PatternName.BuiltIn(BuiltInPattern.FOUR_CORNERS)), vm.state.dialog)
        assertTrue(dao.rows.value.isEmpty())

        vm.effects.test {
            vm.onEvent(PatternEditorEvent.SaveAnyway)
            assertEquals(PatternEditorEffect.Saved("p1"), awaitItem())
        }
    }

    @Test
    fun `keep editing after same shape saves nothing`() = runTest {
        val vm = viewModel()
        vm.draw(0, 4, 20, 24)
        vm.name("Corners")
        vm.onEvent(PatternEditorEvent.Save)

        vm.onEvent(PatternEditorEvent.KeepEditing)

        assertNull(vm.state.dialog)
        assertEquals(setOf(0, 4, 20, 24), vm.shape)
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `save anyway without the notice does nothing`() = runTest {
        val vm = viewModel()
        vm.draw(1)
        vm.name("Dot")

        vm.onEvent(PatternEditorEvent.SaveAnyway)

        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `a failed save keeps the input and shows the error`() = runTest {
        val vm = viewModel()
        vm.draw(1)
        vm.name("Dot")
        dao.failure = IllegalStateException("disk full")

        vm.onEvent(PatternEditorEvent.Save)

        assertEquals(PatternEditorError.SAVE_FAILED, vm.state.error)
        assertEquals(setOf(1), vm.shape)
        assertEquals("Dot", vm.state.name)
        assertFalse(vm.state.isSaving)
    }

    // AC-18 to AC-21

    @Test
    fun `leave unchanged closes without prompt`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel("t")
        vm.effects.test {
            vm.draw(0, 0)
            vm.onEvent(PatternEditorEvent.Leave)

            assertEquals(PatternEditorEffect.Closed, awaitItem())
        }
    }

    @Test
    fun `leave with valid changes asks save discard keep`() = runTest {
        val vm = viewModel()
        vm.draw(1)
        vm.name("Dot")

        vm.onEvent(PatternEditorEvent.Leave)

        assertEquals(PatternEditorDialog.LeaveSavable, vm.state.dialog)
    }

    @Test
    fun `save from the leave prompt saves`() = runTest {
        val vm = viewModel()
        vm.draw(1)
        vm.name("Dot")
        vm.onEvent(PatternEditorEvent.Leave)

        vm.effects.test {
            vm.onEvent(PatternEditorEvent.Save)
            assertEquals(PatternEditorEffect.Saved("p1"), awaitItem())
        }
    }

    @Test
    fun `leave with invalid changes asks discard keep`() = runTest {
        val vm = viewModel()
        vm.draw(CardLayout.CENTER)
        vm.name("Blackout")

        vm.onEvent(PatternEditorEvent.Leave)

        assertEquals(PatternEditorDialog.LeaveUnsavable, vm.state.dialog)
        vm.onEvent(PatternEditorEvent.Save)
        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun `discard saves nothing and closes`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel("t")
        vm.onEvent(PatternEditorEvent.Clear)
        vm.onEvent(PatternEditorEvent.Leave)

        vm.effects.test {
            vm.onEvent(PatternEditorEvent.Discard)
            assertEquals(PatternEditorEffect.Closed, awaitItem())
        }
        assertEquals(listOf(row("t", "Letter T")), dao.rows.value)
    }

    @Test
    fun `keep editing keeps the input`() = runTest {
        val vm = viewModel()
        vm.draw(1, 2)
        vm.name("Pair")
        vm.onEvent(PatternEditorEvent.Leave)

        vm.onEvent(PatternEditorEvent.KeepEditing)

        assertNull(vm.state.dialog)
        assertEquals(setOf(1, 2), vm.shape)
        assertEquals("Pair", vm.state.name)
    }

    @Test
    fun `the grid is locked while a dialog is open`() = runTest {
        val vm = viewModel()
        vm.draw(1)
        vm.name("Dot")
        vm.onEvent(PatternEditorEvent.Leave)

        vm.draw(2)

        assertEquals(setOf(1), vm.shape)
    }

    // AC-24

    @Test
    fun `delete asks with the active game count`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        dao.activeGameCounts = mapOf("t" to 2)
        val vm = viewModel("t")

        vm.onEvent(PatternEditorEvent.Delete)

        assertEquals(PatternEditorDialog.ConfirmDelete(2), vm.state.dialog)
    }

    @Test
    fun `a failed count still asks without a number`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel("t")
        dao.failure = IllegalStateException("disk")

        vm.onEvent(PatternEditorEvent.Delete)

        assertEquals(PatternEditorDialog.ConfirmDelete(null), vm.state.dialog)
    }

    @Test
    fun `confirm delete emits closed`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel("t")
        vm.onEvent(PatternEditorEvent.Delete)

        vm.effects.test {
            vm.onEvent(PatternEditorEvent.ConfirmDelete)
            assertEquals(PatternEditorEffect.Closed, awaitItem())
        }
        assertEquals(50, dao.rows.value.single().deletedAtEpochMs)
    }

    @Test
    fun `cancel delete changes nothing`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel("t")
        vm.onEvent(PatternEditorEvent.Delete)

        vm.onEvent(PatternEditorEvent.KeepEditing)
        vm.onEvent(PatternEditorEvent.ConfirmDelete)

        assertNull(dao.rows.value.single().deletedAtEpochMs)
    }

    @Test
    fun `no delete for a new pattern`() = runTest {
        val vm = viewModel()
        vm.draw(1)

        vm.onEvent(PatternEditorEvent.Delete)

        assertNull(vm.state.dialog)
    }

    @Test
    fun `a failed delete keeps the pattern`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel("t")
        vm.onEvent(PatternEditorEvent.Delete)
        dao.failure = IllegalStateException("disk")

        vm.onEvent(PatternEditorEvent.ConfirmDelete)

        assertEquals(PatternEditorError.DELETE_FAILED, vm.state.error)
        assertFalse(vm.state.isSaving)
    }

    @Test
    fun `an edit of a pattern deleted elsewhere saves nothing and keeps the input`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel("t")
        dao.rows.value = listOf(row("t", "Letter T", deletedAt = 9))
        vm.name("Big T")

        vm.onEvent(PatternEditorEvent.Save)

        assertEquals(PatternEditorError.SAVE_FAILED, vm.state.error)
        assertEquals("Big T", vm.state.name)
        assertEquals(9, dao.rows.value.single().deletedAtEpochMs)
    }

    @Test
    fun `an edit keeps its id`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel("t")
        vm.name("Big T")
        vm.draw(5)

        vm.effects.test {
            vm.onEvent(PatternEditorEvent.Save)
            assertEquals(PatternEditorEffect.Saved("t"), awaitItem())
        }
        assertEquals(listOf(row("t", "Big T", shape = LETTER_T + 5)), dao.rows.value)
    }

    @Test
    fun `the leave prompt follows the input as it is now`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel("t")
        vm.draw(0)
        vm.draw(0)

        vm.effects.test {
            vm.onEvent(PatternEditorEvent.Leave)
            assertEquals(PatternEditorEffect.Closed, awaitItem())
        }
    }

    @Test
    fun `a blank new pattern or a whitespace name leaves without prompt`() = runTest {
        val vm = viewModel()
        vm.name("   ")

        vm.effects.test {
            vm.onEvent(PatternEditorEvent.Leave)
            assertEquals(PatternEditorEffect.Closed, awaitItem())
        }
    }

    @Test
    fun `leave offers save when the custom patterns could not be read`() = runTest {
        dao.failure = IllegalStateException("disk")
        val vm = viewModel()
        vm.draw(1)
        vm.name("Blackout")

        vm.onEvent(PatternEditorEvent.Leave)

        assertEquals(PatternEditorDialog.LeaveSavable, vm.state.dialog)
    }

    @Test
    fun `a pattern that can't be opened leaves at once`() = runTest {
        val vm = viewModel("missing")

        vm.effects.test {
            vm.onEvent(PatternEditorEvent.Leave)
            assertEquals(PatternEditorEffect.Closed, awaitItem())
        }
    }

    @Test
    fun `input is ignored after a successful save`() = runTest {
        val vm = viewModel()
        vm.draw(1)
        vm.name("Dot")
        vm.onEvent(PatternEditorEvent.Save)

        vm.draw(2)
        vm.name("Other")

        assertEquals(setOf(1), vm.shape)
        assertEquals("Dot", vm.state.name)
        assertFalse(vm.state.canEdit)
    }

    @Test
    fun `close is sent once`() = runTest {
        val vm = viewModel()
        vm.effects.test {
            vm.onEvent(PatternEditorEvent.Leave)
            vm.onEvent(PatternEditorEvent.Leave)

            assertEquals(PatternEditorEffect.Closed, awaitItem())
            expectNoEvents()
        }
        assertFalse(vm.state.isSaving)
    }

    @Test
    fun `discard without a leave prompt does nothing`() = runTest {
        val vm = viewModel()
        vm.draw(1)
        vm.effects.test {
            vm.onEvent(PatternEditorEvent.Discard)
            expectNoEvents()
        }
        assertEquals(setOf(1), vm.shape)
    }

    @Test
    fun `confirm without the delete dialog deletes nothing`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel("t")

        vm.onEvent(PatternEditorEvent.ConfirmDelete)

        assertNull(dao.rows.value.single().deletedAtEpochMs)
    }

    @Test
    fun `delete does not replace an open leave prompt`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel("t")
        vm.draw(5)
        vm.onEvent(PatternEditorEvent.Leave)

        vm.onEvent(PatternEditorEvent.Delete)

        assertEquals(PatternEditorDialog.LeaveSavable, vm.state.dialog)
    }

    @Test
    fun `delete is not offered while saving`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel("t")
        vm.name("Big T")

        vm.onEvent(PatternEditorEvent.Save)

        assertFalse(vm.state.canDelete)
    }

    // Spec 014: the lucky Pattern editor.

    // AC-30a
    @Test
    fun `a new lucky pattern is drawn named and saved as lucky`() = runTest {
        val vm = viewModel(kind = PatternKind.LUCKY)
        assertTrue(vm.state.isLucky)
        assertTrue(vm.state.canEditShape)
        // The center is a Cell like any other: never drawn as FREE.
        assertTrue(vm.state.cells.none { it.isCenter })

        vm.draw(CardLayout.CENTER)
        vm.name("Dot")
        vm.effects.test {
            vm.onEvent(PatternEditorEvent.Save)
            assertEquals(PatternEditorEffect.Saved("p1"), awaitItem())
        }
        assertTrue(dao.rows.value.single().isLucky)
    }

    // AC-30a
    @Test
    fun `a taken lucky shape is told with the pattern that has it`() = runTest {
        val vm = viewModel(kind = PatternKind.LUCKY)
        vm.draw(*LuckyBuiltInPattern.PLUS.pattern.preview.toIntArray())
        vm.name("Cross")

        vm.onEvent(PatternEditorEvent.Save)

        assertEquals(PatternEditorDialog.ShapeTaken(PatternName.Custom("+")), vm.state.dialog)
        vm.onEvent(PatternEditorEvent.SaveAnyway) // never offered; ignored
        assertTrue(dao.rows.value.isEmpty())
    }

    // AC-30b
    @Test
    fun `a custom lucky pattern opens with its shape locked`() = runTest {
        dao.rows.value = listOf(row("l", "Pair", shape = setOf(0, 1), isLucky = true))
        val vm = viewModel("l")

        assertTrue(vm.state.isLucky)
        assertFalse(vm.state.canEditShape)
        assertTrue(vm.state.cells.none { it.isCenter }) // the kind comes from the loaded Pattern
        vm.draw(5)
        vm.onEvent(PatternEditorEvent.Clear)
        assertEquals(setOf(0, 1), vm.shape)
        assertTrue(vm.state.canDelete)
    }

    @Test
    fun `a regular pattern is not lucky and its shape can be edited`() = runTest {
        val state = viewModel().state

        assertFalse(state.isLucky)
        assertTrue(state.canEditShape)
    }
}

