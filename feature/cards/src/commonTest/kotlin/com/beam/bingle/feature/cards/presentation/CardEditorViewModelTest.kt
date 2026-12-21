package com.beam.bingle.feature.cards.presentation

import app.cash.turbine.test
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.CardRules
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.CellFlag
import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.cards.domain.DeleteCardUseCase
import com.beam.bingle.feature.cards.domain.FakeCardRepository
import com.beam.bingle.feature.cards.domain.LoadCardUseCase
import com.beam.bingle.feature.cards.domain.ObserveLuckyPatternsUseCase
import com.beam.bingle.feature.cards.domain.SaveCardUseCase
import com.beam.bingle.feature.cards.standardLayout
import com.beam.bingle.feature.cards.testCard
import com.beam.bingle.feature.cards.with
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class CardEditorViewModelTest : MainDispatcherTest() {
    private val repository = FakeCardRepository()
    private val clock = FakeClock(Instant.fromEpochMilliseconds(1_000))

    private fun viewModel(cardId: String? = null, game: String = "g1", kind: CardKind = CardKind.REGULAR) = CardEditorViewModel(
        gameId = GameId(game),
        cardId = cardId?.let(::CardId),
        kind = kind,
        regularNames = RegularPatternNames(listOf("Single line", "Four corners", "X", "Blackout")),
        loadCard = LoadCardUseCase(repository),
        saveCard = SaveCardUseCase(repository, FakeIdGenerator(), clock),
        deleteCard = DeleteCardUseCase(repository),
        observeLuckyPatterns = ObserveLuckyPatternsUseCase(repository),
    )

    private val CardEditorViewModel.state get() = uiState.value

    private fun CardEditorViewModel.type(digits: String) = digits.forEach { onEvent(CardEditorEvent.Digit(it.digitToInt())) }

    /** Types [layout] into a blank editor in entry order, using Make FREE for FREE Cells. Leaves no Cell empty. */
    private fun CardEditorViewModel.typeLayout(layout: CardLayout) {
        for (column in 0 until 5) {
            for (row in 0 until 5) {
                val index = row * 5 + column
                onEvent(CardEditorEvent.CellTapped(index))
                when (val cell = layout.cells[index]) {
                    is Cell.Number -> { type(cell.value.toString()); onEvent(CardEditorEvent.Next) }
                    Cell.Free -> onEvent(CardEditorEvent.MakeFree(index))
                    Cell.Empty, Cell.Missing -> Unit
                }
            }
        }
    }

    private fun stored(id: String): BingoCard = repository.cards.value.single { it.id.value == id }

    private val draftLayout = standardLayout().with(0, Cell.Empty).with(1, Cell.Number(99))

    /** A Draft that can be typed: "5" in I completes at once (AC-18) and is out of range. */
    private val typedDraftLayout = standardLayout().with(0, Cell.Empty).with(1, Cell.Number(5))

    // AC-9, AC-16
    @Test
    fun `opens blank for a new card`() {
        val state = viewModel().state

        assertTrue(state.isNew)
        assertFalse(state.canDelete)
        assertEquals(25, state.cells.size)
        assertTrue(state.cells[CardLayout.CENTER].isFree)
        assertEquals(24, state.cells.count { it.isEmpty })
        assertEquals("", state.label)
        assertEquals(0, state.focusedIndex)
        assertEquals(KeypadMode.NUMBER, state.keypad)
        assertTrue(state.cells.none { it.flags.isNotEmpty() })
        assertEquals(24, state.emptyCount)
    }

    @Test
    fun `each cell carries its column row and allowed range`() {
        val cells = viewModel().state.cells

        assertEquals(Column.B, cells[5].column)
        assertEquals(2, cells[5].row)
        assertEquals(1, cells[5].rangeStart)
        assertEquals(15, cells[5].rangeEnd)
        assertEquals(Column.O, cells[24].column)
        assertEquals(5, cells[24].row)
        assertEquals(61, cells[24].rangeStart)
        assertEquals(75, cells[24].rangeEnd)
    }

    // AC-14, AC-39
    @Test
    fun `opens an existing card`() = runTest {
        repository.cards.value = listOf(testCard("c1", label = "Blue"))

        val state = viewModel("c1").state

        assertFalse(state.isNew)
        assertTrue(state.canDelete)
        assertFalse(state.isLoading)
        assertEquals("Blue", state.label)
        assertEquals("14", state.cells[0].text)
        assertTrue(state.cells[CardLayout.CENTER].isFree)
    }

    // AC-14, AC-37
    @Test
    fun `opens pre-filled with numbers free empty and flags unchanged`() = runTest {
        repository.cards.value = listOf(testCard("d1", layout = draftLayout))

        val cells = viewModel("d1").state.cells

        assertTrue(cells[0].isEmpty)
        assertEquals("99", cells[1].text)
        assertEquals(setOf(CellFlag.OUT_OF_RANGE), cells[1].flags)
        assertTrue(cells[CardLayout.CENTER].isFree)
        assertTrue(cells.filterIndexed { i, _ -> i != 1 }.all { it.flags.isEmpty() })
    }

    @Test
    fun `a draft reopens exactly with the same flags`() = runTest {
        val first = viewModel()
        first.typeLayout(typedDraftLayout)
        val flagsWhenSaved = first.state.cells.map { it.flags }
        first.onEvent(CardEditorEvent.Leave)
        first.onEvent(CardEditorEvent.SaveAsDraft)

        val reopened = viewModel("id-1").state

        assertEquals(typedDraftLayout, stored("id-1").layout)
        assertEquals(flagsWhenSaved, reopened.cells.map { it.flags })
        assertTrue(reopened.cells[0].isEmpty)
    }

    @Test
    fun `a card that can't be opened shows an error and leaves at once`() = runTest {
        val vm = viewModel("missing")

        assertEquals(EditorError.LoadFailed, vm.state.error)
        assertFalse(vm.state.canDelete)
        vm.effects.test {
            vm.onEvent(CardEditorEvent.Leave)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
    }

    @Test
    fun `a card from another game is not opened`() = runTest {
        repository.cards.value = listOf(testCard("c1", game = "g2"))

        assertEquals(EditorError.LoadFailed, viewModel("c1", game = "g1").state.error)
    }

    @Test
    fun `a read failure shows an error`() = runTest {
        repository.failReads = true

        assertEquals(EditorError.LoadFailed, viewModel("c1").state.error)
    }

    // AC-21
    @Test
    fun `a cell still typing is not flagged and is once complete`() {
        val vm = viewModel()
        vm.onEvent(CardEditorEvent.CellTapped(1)) // I row 1

        vm.type("1")
        assertTrue(vm.state.cells[1].flags.isEmpty())
        assertTrue(vm.state.cells[1].isFocused)

        vm.onEvent(CardEditorEvent.Next)
        assertEquals(setOf(CellFlag.OUT_OF_RANGE), vm.state.cells[1].flags)
        assertEquals(6, vm.state.focusedIndex)
    }

    // AC-22
    @Test
    fun `duplicate flag clears on all copies when one changes`() {
        val vm = viewModel()
        vm.type("12")
        vm.type("12")
        assertEquals(setOf(CellFlag.DUPLICATE), vm.state.cells[0].flags)
        assertEquals(setOf(CellFlag.DUPLICATE), vm.state.cells[5].flags)

        vm.onEvent(CardEditorEvent.CellTapped(5))
        vm.type("13")

        assertTrue(vm.state.cells[0].flags.isEmpty())
        assertTrue(vm.state.cells[5].flags.isEmpty())
    }

    // AC-23
    @Test
    fun `flag clears when fixed or made free`() {
        val vm = viewModel()
        vm.type("16")
        vm.type("17")
        assertEquals(setOf(CellFlag.OUT_OF_RANGE), vm.state.cells[0].flags)

        vm.onEvent(CardEditorEvent.CellTapped(0))
        vm.type("9")
        assertTrue(vm.state.cells[0].flags.isEmpty())

        vm.onEvent(CardEditorEvent.MakeFree(5))
        assertTrue(vm.state.cells[5].flags.isEmpty())
        assertTrue(vm.state.cells[5].isFree)
    }

    // AC-10, AC-11, keypad
    @Test
    fun `the keypad follows the focused cell`() {
        val vm = viewModel()
        vm.onEvent(CardEditorEvent.CellTapped(CardLayout.CENTER))
        assertEquals(KeypadMode.FREE, vm.state.keypad)

        vm.onEvent(CardEditorEvent.MakeNumber(CardLayout.CENTER))

        assertTrue(vm.state.cells[CardLayout.CENTER].isEmpty)
        assertEquals(KeypadMode.NUMBER, vm.state.keypad)
        assertEquals(CardLayout.CENTER, vm.state.focusedIndex)
    }

    @Test
    fun `no keypad after the last cell`() {
        val vm = viewModel()
        vm.onEvent(CardEditorEvent.CellTapped(24))

        vm.type("75")

        assertNull(vm.state.focusedIndex)
        assertNull(vm.state.keypad)
    }

    // AC-26, replaced by spec 014 AC-8: the kind comes from where the Card is added, so the layout never makes it lucky.
    @Test
    fun `a regular card never shows the lucky tag whatever its layout`() {
        val vm = viewModel()
        vm.type("4")
        assertFalse(vm.state.isLuckyNumbers)

        val full = viewModel()
        full.typeLayout(standardLayout())
        full.onEvent(CardEditorEvent.MakeFree(0))
        assertFalse(full.state.isLuckyNumbers)
    }

    // Spec 008 AC-14; spec 014: the empty count stays the safeguard, with no lucky tag.
    @Test
    fun `a forgotten cell on a standard card shows the empty count`() {
        val vm = viewModel()
        vm.typeLayout(standardLayout().with(7, Cell.Empty))

        assertFalse(vm.state.isLuckyNumbers)
        assertEquals(1, vm.state.emptyCount)

        vm.onEvent(CardEditorEvent.CellTapped(7))
        vm.type("35")
        assertEquals(0, vm.state.emptyCount)
    }

    // AC-15
    @Test
    fun `a label over 20 characters can't be entered`() {
        val vm = viewModel()
        vm.onEvent(CardEditorEvent.LabelChanged("a".repeat(20)))

        vm.onEvent(CardEditorEvent.LabelChanged("a".repeat(21)))

        assertEquals("a".repeat(20), vm.state.label)
        assertEquals(20, vm.state.labelLength)
        assertEquals(20, vm.state.maxLabelLength)
    }

    @Test
    fun `label length counts user visible characters after trimming`() {
        val vm = viewModel()

        vm.onEvent(CardEditorEvent.LabelChanged(" 🇪🇨 é "))

        assertEquals(3, vm.state.labelLength)
    }

    // AC-24, AC-30
    @Test
    fun `valid save closes`() = runTest {
        val vm = viewModel()
        vm.typeLayout(standardLayout())
        vm.onEvent(CardEditorEvent.LabelChanged("  Blue "))

        vm.effects.test {
            vm.onEvent(CardEditorEvent.Save)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        val saved = stored("id-1")
        assertEquals(standardLayout(), saved.layout)
        assertEquals("Blue", saved.label)
        assertFalse(saved.isDraft)
    }

    @Test
    fun `save completes the cell being typed`() = runTest {
        val vm = viewModel()
        vm.typeLayout(standardLayout().with(24, Cell.Empty))
        vm.onEvent(CardEditorEvent.CellTapped(24))
        vm.type("6") // O row 5 could still become 61 to 69: not complete yet

        vm.onEvent(CardEditorEvent.Save)

        // 6 is out of range in O: the Save is refused and the now-complete Cell is flagged.
        assertEquals(EditorError.FlaggedCells, vm.state.error)
        assertEquals(setOf(CellFlag.OUT_OF_RANGE), vm.state.cells[24].flags)
        assertEquals(0, repository.saveCount)
    }

    // AC-27
    @Test
    fun `all free shows needs a number and saves nothing`() {
        val vm = viewModel()
        repeat(CardLayout.CELL_COUNT) { vm.onEvent(CardEditorEvent.MakeFree(it)) }

        vm.onEvent(CardEditorEvent.Save)

        assertEquals(EditorError.NeedsANumber, vm.state.error)
        assertFalse(vm.state.isSaving)
        assertEquals(0, repository.saveCount)
    }

    // AC-28, replaced by spec 008 AC-15: a flagged Cell blocks Save; empty Cells around it don't matter.
    @Test
    fun `save with a flagged cell saves nothing and points it out`() {
        val vm = viewModel()
        vm.type("16")
        vm.onEvent(CardEditorEvent.LabelChanged("Blue"))

        vm.onEvent(CardEditorEvent.Save)

        val state = vm.state
        assertEquals(EditorError.FlaggedCells, state.error)
        assertFalse(state.isSaving)
        assertNull(state.dialog)
        assertEquals(0, repository.saveCount)
        assertEquals(setOf(CellFlag.OUT_OF_RANGE), state.cells[0].flags)
        assertEquals("16", state.cells[0].text)
        assertEquals("Blue", state.label)
    }

    // Spec 008 AC-15: the blank Card has no number.
    @Test
    fun `an empty card needs a number and typing clears the error`() {
        val vm = viewModel()
        vm.onEvent(CardEditorEvent.Save)
        assertEquals(EditorError.NeedsANumber, vm.state.error)
        assertEquals(0, repository.saveCount)

        vm.type("4")

        assertNull(vm.state.error)
    }

    // Spec 008 AC-11, AC-13
    @Test
    fun `save with empty cells saves them as free and closes`() = runTest {
        val vm = viewModel()
        vm.type("4")

        vm.effects.test {
            vm.onEvent(CardEditorEvent.Save)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        val saved = stored("id-1")
        assertFalse(saved.isDraft)
        assertEquals(CardKind.REGULAR, saved.kind) // spec 014 AC-8: from the regular editor
        assertEquals(CardLayout.CELL_COUNT - 1, saved.layout.cells.count { it == Cell.Free })
    }

    // AC-29
    @Test
    fun `an identical card in the game warns before saving`() = runTest {
        repository.cards.value = listOf(testCard("c1"))
        val vm = viewModel()
        vm.typeLayout(standardLayout())

        vm.onEvent(CardEditorEvent.Save)

        assertEquals(EditorDialog.DuplicateCard, vm.state.dialog)
        assertFalse(vm.state.isSaving)
        assertEquals(1, repository.cards.value.size)
    }

    @Test
    fun `save anyway saves the duplicate and closes`() = runTest {
        repository.cards.value = listOf(testCard("c1"))
        val vm = viewModel()
        vm.typeLayout(standardLayout())
        vm.onEvent(CardEditorEvent.Save)

        vm.effects.test {
            vm.onEvent(CardEditorEvent.SaveAnyway)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        assertEquals(2, repository.cards.value.size)
    }

    @Test
    fun `keep editing after the duplicate warning saves nothing and keeps input`() = runTest {
        repository.cards.value = listOf(testCard("c1"))
        val vm = viewModel()
        vm.typeLayout(standardLayout())
        vm.onEvent(CardEditorEvent.LabelChanged("Blue"))
        vm.onEvent(CardEditorEvent.Save)
        val cells = vm.state.cells

        vm.onEvent(CardEditorEvent.KeepEditing)

        assertNull(vm.state.dialog)
        assertEquals(cells, vm.state.cells)
        assertEquals("Blue", vm.state.label)
        assertEquals(1, repository.cards.value.size)
    }

    // AC-31
    @Test
    fun `double save saves exactly one card`() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate
        val vm = viewModel()
        vm.typeLayout(standardLayout())

        vm.onEvent(CardEditorEvent.Save)
        assertTrue(vm.state.isSaving)
        vm.onEvent(CardEditorEvent.Save)
        gate.complete(Unit)

        assertEquals(1, repository.saveCount)
        assertEquals(1, repository.cards.value.size)
    }

    @Test
    fun `input is ignored after a successful save`() = runTest {
        val vm = viewModel()
        vm.typeLayout(standardLayout())
        vm.onEvent(CardEditorEvent.Save)

        vm.onEvent(CardEditorEvent.CellTapped(0))
        vm.type("9")
        vm.onEvent(CardEditorEvent.Save)

        assertEquals(1, repository.saveCount)
        assertEquals("14", vm.state.cells[0].text)
    }

    // AC-32, AC-33, rewritten for spec 008 AC-16: a flagged Cell, not an empty one, makes the Card invalid.
    @Test
    fun `leaving an invalid changed card prompts`() = runTest {
        val vm = viewModel()
        vm.type("16")

        vm.onEvent(CardEditorEvent.Leave)

        assertEquals(EditorDialog.LeaveInvalid, vm.state.dialog)
    }

    @Test
    fun `save as draft saves and closes`() = runTest {
        val vm = viewModel()
        vm.type("16")
        vm.onEvent(CardEditorEvent.LabelChanged("Half done"))
        vm.onEvent(CardEditorEvent.Leave)

        vm.effects.test {
            vm.onEvent(CardEditorEvent.SaveAsDraft)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        val saved = stored("id-1")
        assertTrue(saved.isDraft)
        assertEquals(Cell.Number(16), saved.layout.cells[0])
        assertEquals(Cell.Empty, saved.layout.cells[1]) // a Draft keeps its Cells as typed (spec 008 AC-17)
        assertEquals("Half done", saved.label)
    }

    @Test
    fun `back while a dialog is open closes the dialog`() {
        val vm = viewModel()
        vm.type("4")
        vm.onEvent(CardEditorEvent.Leave)

        vm.onEvent(CardEditorEvent.Leave)

        assertNull(vm.state.dialog)
    }

    @Test
    fun `the grid ignores input while a dialog is open`() {
        val vm = viewModel()
        vm.type("4")
        vm.onEvent(CardEditorEvent.Leave)

        vm.type("5")

        assertTrue(vm.state.cells[5].isEmpty)
    }

    // AC-34
    @Test
    fun `leaving a valid changed card prompts save discard keep`() = runTest {
        val vm = viewModel()
        vm.typeLayout(standardLayout())

        vm.onEvent(CardEditorEvent.Leave)
        assertEquals(EditorDialog.LeaveValid, vm.state.dialog)

        vm.effects.test {
            vm.onEvent(CardEditorEvent.Save)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        assertFalse(stored("id-1").isDraft)
    }

    // AC-35
    @Test
    fun `discard saves nothing`() = runTest {
        repository.cards.value = listOf(testCard("c1", label = "Blue"))
        val vm = viewModel("c1")
        vm.type("9")
        vm.onEvent(CardEditorEvent.LabelChanged("Red"))
        vm.onEvent(CardEditorEvent.Leave)

        vm.effects.test {
            vm.onEvent(CardEditorEvent.Discard)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        assertEquals(0, repository.saveCount)
        assertEquals(testCard("c1", label = "Blue"), stored("c1"))
    }

    @Test
    fun `keep editing keeps cells flags and label`() {
        val vm = viewModel()
        vm.type("16")
        vm.onEvent(CardEditorEvent.LabelChanged("Blue"))
        vm.onEvent(CardEditorEvent.Leave)
        val before = vm.state

        vm.onEvent(CardEditorEvent.KeepEditing)

        assertNull(vm.state.dialog)
        assertEquals(before.cells, vm.state.cells)
        assertEquals(setOf(CellFlag.OUT_OF_RANGE), vm.state.cells[0].flags)
        assertEquals("Blue", vm.state.label)
    }

    @Test
    fun `keep editing keeps a cell still being typed`() {
        val vm = viewModel()
        vm.onEvent(CardEditorEvent.CellTapped(1)) // I row 1
        vm.type("1") // could still become 16 to 19: not judged
        val before = vm.state

        vm.onEvent(CardEditorEvent.Leave)
        vm.onEvent(CardEditorEvent.KeepEditing)

        assertEquals(before.cells, vm.state.cells)
        assertTrue(vm.state.cells[1].flags.isEmpty())
        vm.type("6")
        assertEquals("16", vm.state.cells[1].text)
        assertTrue(vm.state.cells[1].flags.isEmpty())
    }

    @Test
    fun `back while a dialog is open keeps a cell still being typed`() {
        val vm = viewModel()
        vm.onEvent(CardEditorEvent.CellTapped(1))
        vm.type("1")
        vm.onEvent(CardEditorEvent.Leave)

        vm.onEvent(CardEditorEvent.Leave)
        vm.type("6")

        assertEquals("16", vm.state.cells[1].text)
    }

    @Test
    fun `discard without a leave prompt does nothing`() = runTest {
        val vm = viewModel()
        vm.type("4")

        vm.effects.test {
            vm.onEvent(CardEditorEvent.Discard)
            expectNoEvents()
        }
        assertEquals("4", vm.state.cells[0].text)
    }

    @Test
    fun `close is sent once`() = runTest {
        val vm = viewModel()

        vm.effects.test {
            vm.onEvent(CardEditorEvent.Leave)
            vm.onEvent(CardEditorEvent.Leave)
            assertEquals(CardEditorEffect.Close, awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `a cell index outside the grid is ignored`() {
        val vm = viewModel()
        val before = vm.state

        vm.onEvent(CardEditorEvent.CellTapped(25))
        vm.onEvent(CardEditorEvent.CellTapped(-1))
        vm.onEvent(CardEditorEvent.MakeFree(25))
        vm.onEvent(CardEditorEvent.MakeNumber(-1))

        assertEquals(before, vm.state)
    }

    // AC-36
    @Test
    fun `leaving unchanged closes without prompt`() = runTest {
        repository.cards.value = listOf(testCard("c1", label = "Blue"))

        for (vm in listOf(viewModel(), viewModel("c1"))) {
            vm.effects.test {
                vm.onEvent(CardEditorEvent.CellTapped(3)) // moving focus is not a change
                vm.onEvent(CardEditorEvent.Leave)
                assertEquals(CardEditorEffect.Close, awaitItem())
            }
            assertNull(vm.state.dialog)
        }
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun `a label changed back to the original or only whitespace is no change`() = runTest {
        val vm = viewModel()
        vm.onEvent(CardEditorEvent.LabelChanged("Blue"))
        vm.onEvent(CardEditorEvent.LabelChanged("   "))

        vm.effects.test {
            vm.onEvent(CardEditorEvent.Leave)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
    }

    // AC-38, AC-40
    @Test
    fun `completing a draft updates the same card`() = runTest {
        // Still a Draft under spec 008: a flagged Cell, not an empty one.
        repository.cards.value = listOf(testCard("d1", layout = standardLayout().with(0, Cell.Number(99)), createdAt = 5))
        assertTrue(stored("d1").isDraft)
        val vm = viewModel("d1")
        vm.onEvent(CardEditorEvent.CellTapped(0))
        vm.onEvent(CardEditorEvent.Backspace)
        vm.type("14")

        vm.onEvent(CardEditorEvent.Save)

        val saved = stored("d1")
        assertEquals(1, repository.cards.value.size)
        assertFalse(saved.isDraft)
        assertEquals(standardLayout(), saved.layout)
        assertEquals(Instant.fromEpochMilliseconds(5), saved.createdAt)
    }

    // AC-41 (spec 008 AC-16: an out-of-range number, not an emptied Cell, makes it invalid)
    @Test
    fun `an edited card saved invalid as draft keeps its id`() = runTest {
        repository.cards.value = listOf(testCard("c1"))
        val vm = viewModel("c1")
        vm.type("16")
        vm.onEvent(CardEditorEvent.Leave)
        assertEquals(EditorDialog.LeaveInvalid, vm.state.dialog)

        vm.onEvent(CardEditorEvent.SaveAsDraft)

        assertTrue(stored("c1").isDraft)
        assertEquals(1, repository.cards.value.size)
    }

    // AC-42
    @Test
    fun `no delete for a new card`() {
        val vm = viewModel()

        vm.onEvent(CardEditorEvent.Delete)

        assertNull(vm.state.dialog)
    }

    @Test
    fun `delete asks to confirm`() = runTest {
        repository.cards.value = listOf(testCard("c1"))
        val vm = viewModel("c1")

        vm.onEvent(CardEditorEvent.Delete)

        assertEquals(EditorDialog.ConfirmDelete, vm.state.dialog)
        assertEquals(0, repository.deleteCount)
    }

    @Test
    fun `confirm deletes and closes`() = runTest {
        repository.cards.value = listOf(testCard("c1"))
        val vm = viewModel("c1")
        vm.onEvent(CardEditorEvent.Delete)

        vm.effects.test {
            vm.onEvent(CardEditorEvent.ConfirmDelete)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        assertTrue(repository.cards.value.isEmpty())
    }

    @Test
    fun `cancel changes nothing`() = runTest {
        repository.cards.value = listOf(testCard("c1"))
        val vm = viewModel("c1")
        vm.onEvent(CardEditorEvent.Delete)

        vm.onEvent(CardEditorEvent.KeepEditing)

        assertNull(vm.state.dialog)
        assertEquals(1, repository.cards.value.size)
        assertEquals("14", vm.state.cells[0].text)
    }

    @Test
    fun `delete does not replace an open leave prompt`() = runTest {
        repository.cards.value = listOf(testCard("c1"))
        val vm = viewModel("c1")
        vm.type("9")
        vm.onEvent(CardEditorEvent.Leave)

        vm.onEvent(CardEditorEvent.Delete)

        assertEquals(EditorDialog.LeaveValid, vm.state.dialog)
    }

    @Test
    fun `confirm without the dialog deletes nothing`() = runTest {
        repository.cards.value = listOf(testCard("c1"))
        val vm = viewModel("c1")

        vm.onEvent(CardEditorEvent.ConfirmDelete)

        assertEquals(0, repository.deleteCount)
    }

    // Edge: save/delete failure
    @Test
    fun `keeps input and shows error when save fails`() = runTest {
        repository.failWrites = true
        val vm = viewModel()
        vm.typeLayout(standardLayout())
        vm.onEvent(CardEditorEvent.LabelChanged("Blue"))

        vm.onEvent(CardEditorEvent.Save)

        assertEquals(EditorError.SaveFailed, vm.state.error)
        assertFalse(vm.state.isSaving)
        assertEquals("Blue", vm.state.label)
        assertEquals("14", vm.state.cells[0].text)
        assertTrue(repository.cards.value.isEmpty())
    }

    @Test
    fun `an edited card deleted meanwhile is not saved`() = runTest {
        repository.cards.value = listOf(testCard("c1"))
        val vm = viewModel("c1")
        repository.cards.value = emptyList()
        vm.type("9")

        vm.onEvent(CardEditorEvent.Save)

        assertEquals(EditorError.SaveFailed, vm.state.error)
        assertTrue(repository.cards.value.isEmpty())
    }

    @Test
    fun `keeps the card and shows error when delete fails`() = runTest {
        repository.cards.value = listOf(testCard("c1"))
        val vm = viewModel("c1")
        repository.failWrites = true
        vm.onEvent(CardEditorEvent.Delete)

        vm.onEvent(CardEditorEvent.ConfirmDelete)

        assertEquals(EditorError.DeleteFailed, vm.state.error)
        assertFalse(vm.state.isSaving)
        assertNull(vm.state.dialog)
        assertEquals(1, repository.cards.value.size)
    }

    // Spec 008 AC-16
    @Test
    fun `leaving a card with only empty cells missing offers save`() = runTest {
        val vm = viewModel()
        vm.type("4")

        vm.onEvent(CardEditorEvent.Leave)

        assertEquals(EditorDialog.LeaveValid, vm.state.dialog)
    }

    // Spec 008 AC-17
    @Test
    fun `an old draft with only empty cells becomes a card when saved`() = runTest {
        val old = standardLayout().with(0, Cell.Empty).with(6, Cell.Empty)
        repository.cards.value = listOf(testCard("d1", layout = old))
        assertTrue(stored("d1").isDraft)
        val vm = viewModel("d1")
        assertEquals(2, vm.state.emptyCount)

        vm.effects.test {
            vm.onEvent(CardEditorEvent.Save)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }

        assertFalse(stored("d1").isDraft)
        assertEquals(Cell.Free, stored("d1").layout.cells[0])
    }

    // Spec 006 AC-29, AC-37: an imported Draft's Missing Cells are never made FREE on their own.
    @Test
    fun `a draft with missing cells shows them and save explains them`() = runTest {
        val draft = standardLayout().with(0, Cell.Missing).with(6, Cell.Missing).with(1, Cell.Empty)
        repository.cards.value = listOf(testCard("d1", layout = draft))
        val vm = viewModel("d1")

        assertEquals(2, vm.state.missingCount)
        assertEquals(1, vm.state.emptyCount)
        assertTrue(vm.state.cells[0].isMissing)
        assertFalse(vm.state.cells[0].isEmpty)

        vm.onEvent(CardEditorEvent.Save)

        assertEquals(EditorError.MissingCells, vm.state.error)
        assertEquals(draft, stored("d1").layout)
    }

    @Test
    fun `a draft with missing cells saved as draft keeps them missing`() = runTest {
        val draft = standardLayout().with(0, Cell.Missing)
        repository.cards.value = listOf(testCard("d1", layout = draft))
        val vm = viewModel("d1")
        vm.onEvent(CardEditorEvent.LabelChanged("Blue"))

        vm.onEvent(CardEditorEvent.Leave)
        assertEquals(EditorDialog.LeaveInvalid, vm.state.dialog)
        vm.onEvent(CardEditorEvent.SaveAsDraft)

        assertEquals(Cell.Missing, stored("d1").layout.cells[0])
        assertTrue(stored("d1").isDraft)
    }

    @Test
    fun `filling every missing cell makes the draft a card`() = runTest {
        repository.cards.value = listOf(testCard("d1", layout = standardLayout().with(0, Cell.Missing)))
        val vm = viewModel("d1")
        vm.onEvent(CardEditorEvent.CellTapped(0))
        vm.type("14")

        vm.effects.test {
            vm.onEvent(CardEditorEvent.Save)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }

        assertEquals(standardLayout(), stored("d1").layout)
        assertFalse(stored("d1").isDraft)
    }

    // Spec 008 AC-16: no number at all is still a Draft, kept as typed.
    @Test
    fun `leaving a changed card with no number prompts save as draft`() = runTest {
        val vm = viewModel()
        vm.onEvent(CardEditorEvent.MakeFree(0))
        vm.onEvent(CardEditorEvent.LabelChanged("Blue"))

        vm.onEvent(CardEditorEvent.Leave)
        assertEquals(EditorDialog.LeaveInvalid, vm.state.dialog)

        vm.onEvent(CardEditorEvent.SaveAsDraft)
        val saved = stored("id-1")
        assertTrue(saved.isDraft)
        assertEquals(Cell.Free, saved.layout.cells[0])
        assertEquals(Cell.Empty, saved.layout.cells[1])
    }

    // Spec 008 AC-11: a change that Save would store the same is no change (a FREE toggle alone on a blank Card too).
    @Test
    fun `making a free cell empty again is not a change`() = runTest {
        repository.cards.value = listOf(testCard("c1", layout = standardLayout().with(0, Cell.Free)))
        val vm = viewModel("c1")
        vm.onEvent(CardEditorEvent.MakeNumber(0))

        vm.effects.test {
            vm.onEvent(CardEditorEvent.Leave)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        assertNull(vm.state.dialog)
    }

    // Spec 014: the lucky Card editor.

    private fun lucky(cardId: String? = null) = viewModel(cardId, kind = CardKind.LUCKY_NUMBERS)

    /** Types a number into each Cell of [shape], in entry order, by tapping it. */
    private fun CardEditorViewModel.typeShape(shape: Set<Int>) {
        for (index in shape.sortedBy { (it % 5) * 5 + it / 5 }) {
            onEvent(CardEditorEvent.CellTapped(index))
            type((Column.of(index).range.first + index / 5).toString())
            onEvent(CardEditorEvent.Next)
        }
    }

    private val plus = LuckyBuiltInPattern.PLUS.pattern
    private val pair = setOf(0, 1)

    // AC-6
    @Test
    fun `a new lucky card starts with every cell empty and says it is lucky`() {
        val state = lucky().state

        assertTrue(state.isLuckyNumbers)
        assertTrue(state.cells.all { it.isEmpty })
        assertEquals(0, state.focusedIndex)
    }

    // AC-7a
    @Test
    fun `offers the lucky patterns with none chosen`() {
        repository.customPatterns.value = listOf(
            WinPattern(PatternId("p"), PatternName.Custom("Pair"), listOf(pair), PatternKind.LUCKY),
            WinPattern(PatternId("r"), PatternName.Custom("Regular"), listOf(setOf(3))),
        )
        val state = lucky().state

        assertEquals(listOf("1", "4", "7", "=", "+", "Pair"), state.luckyPatterns.map { it.name })
        assertEquals(listOf(true, true, true, true, true, false), state.luckyPatterns.map { it.isBuiltIn })
        assertEquals(plus.preview, state.luckyPatterns[4].shape)
        assertNull(state.chosenPatternId)
    }

    @Test
    fun `a regular editor offers no lucky patterns`() {
        assertEquals(emptyList(), viewModel().state.luckyPatterns)
    }

    // AC-7b, AC-7c
    @Test
    fun `choosing a pattern outlines its cells and routes typing until another cell is tapped`() {
        val vm = lucky()

        vm.onEvent(CardEditorEvent.ChoosePattern(plus.id.value))

        assertEquals(plus.id.value, vm.state.chosenPatternId)
        assertEquals(plus.id.value, vm.state.chosenPattern?.id)
        assertEquals(plus.preview, vm.state.cells.indices.filter { vm.state.cells[it].isInRoute }.toSet())
        assertEquals(10, vm.state.focusedIndex) // B3

        vm.onEvent(CardEditorEvent.CellTapped(0))
        assertNull(vm.state.chosenPatternId)
        assertNull(vm.state.chosenPattern)
        assertTrue(vm.state.cells.none { it.isInRoute })

        vm.onEvent(CardEditorEvent.ChoosePattern(plus.id.value))
        vm.onEvent(CardEditorEvent.ChoosePattern(null))
        assertNull(vm.state.chosenPatternId)
    }

    // AC-7
    @Test
    fun `shows the live shape and the name of its lucky pattern or that one will be made`() {
        val vm = lucky()
        assertEquals(emptySet(), vm.state.luckyShape)

        vm.typeShape(pair)
        assertEquals(pair, vm.state.luckyShape)
        assertNull(vm.state.luckyShapeName) // a new lucky Pattern will be made

        val fresh = lucky()
        fresh.typeShape(plus.preview)
        assertEquals("+", fresh.state.luckyShapeName)
    }

    // AC-7d, AC-8
    @Test
    fun `saves a lucky card of a built-in shape as lucky`() = runTest {
        val vm = lucky()
        vm.typeShape(plus.preview)

        vm.effects.test {
            vm.onEvent(CardEditorEvent.Save)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        val card = repository.cards.value.single()
        assertEquals(CardKind.LUCKY_NUMBERS, card.kind)
        assertEquals(Cell.Free, card.layout.cells[CardLayout.CENTER])
    }

    // AC-12
    @Test
    fun `a new unnamed shape asks for a name then saves the card and its pattern`() = runTest {
        val vm = lucky()
        vm.typeShape(pair)

        vm.onEvent(CardEditorEvent.Save)
        assertEquals(EditorDialog.NameLuckyPattern(name = "", problem = null), vm.state.dialog)
        assertTrue(repository.cards.value.isEmpty())

        vm.onEvent(CardEditorEvent.PatternNameChanged("+"))
        vm.onEvent(CardEditorEvent.ConfirmPatternName)
        assertEquals(EditorDialog.NameLuckyPattern(name = "+", problem = PatternNameProblem.TAKEN), vm.state.dialog)

        vm.effects.test {
            vm.onEvent(CardEditorEvent.PatternNameChanged("Pair"))
            vm.onEvent(CardEditorEvent.ConfirmPatternName)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        assertEquals(PatternName.Custom("Pair"), repository.customPatterns.value.single().name)
        assertEquals(CardKind.LUCKY_NUMBERS, repository.cards.value.single().kind)
    }

    @Test
    fun `keep editing closes the name prompt and saves nothing`() {
        val vm = lucky()
        vm.typeShape(pair)
        vm.onEvent(CardEditorEvent.Save)

        vm.onEvent(CardEditorEvent.KeepEditing)

        assertNull(vm.state.dialog)
        assertTrue(repository.cards.value.isEmpty())
        assertFalse(vm.state.isSaving)
    }

    // AC-8
    @Test
    fun `editing a lucky card keeps it lucky and opens with no pattern chosen`() {
        repository.cards.value = listOf(
            testCard("c", layout = CardRules.withEmptyAsFree(CardLayout(List(25) { if (it in pair) Cell.Number(it + 1) else Cell.Empty })), kind = CardKind.LUCKY_NUMBERS),
        )
        val vm = viewModel("c") // opened without saying its kind, as from Card detail

        assertTrue(vm.state.isLuckyNumbers)
        assertNull(vm.state.chosenPatternId)
        assertEquals(LuckyBuiltInPattern.entries.size, vm.state.luckyPatterns.size)
        assertEquals(pair, vm.state.luckyShape)
    }
}
