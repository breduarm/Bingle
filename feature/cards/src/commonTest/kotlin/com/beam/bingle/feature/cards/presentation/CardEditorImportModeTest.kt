package com.beam.bingle.feature.cards.presentation

import app.cash.turbine.test
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.cards.domain.DeleteCardUseCase
import com.beam.bingle.feature.cards.domain.FakeCardRepository
import com.beam.bingle.feature.cards.domain.LoadCardUseCase
import com.beam.bingle.feature.cards.domain.LuckyPatternNaming
import com.beam.bingle.feature.cards.domain.ObserveLuckyPatternsUseCase
import com.beam.bingle.feature.cards.domain.SaveCardUseCase
import com.beam.bingle.feature.cards.importing.domain.EQUALS
import com.beam.bingle.feature.cards.importing.domain.FULL
import com.beam.bingle.feature.cards.importing.domain.ImportKind
import com.beam.bingle.feature.cards.importing.domain.ReadFlag
import com.beam.bingle.feature.cards.importing.domain.parsed
import com.beam.bingle.feature.cards.importing.presentation.ImportFlag
import com.beam.bingle.feature.cards.importing.presentation.ImportSession
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The Card editor opened from an import's review (spec 006 AC-28 to AC-30). */
class CardEditorImportModeTest : MainDispatcherTest() {
    private val repository = FakeCardRepository()
    private val session = ImportSession()
    private val library = LuckyPatternNaming.luckyLibrary(emptyList())

    /** FULL with its B1 (5) a number to check, and EQUALS: the built-in lucky "=". */
    private fun start() = session.start(
        listOf(
            ImportKind.classify(parsed(*FULL.copyOf().also { it[0] = "c5 27 32 58 73" }, serial = "0125765"), key = 1, library),
            ImportKind.classify(parsed(*EQUALS), key = 2, library),
        ),
        emptyList(),
    )

    private fun editor(key: Int) = CardEditorViewModel(
        gameId = GameId("g1"),
        cardId = null,
        kind = CardKind.REGULAR,
        regularNames = RegularPatternNames(listOf("Single line", "Four corners", "X", "Blackout")),
        loadCard = LoadCardUseCase(repository),
        saveCard = SaveCardUseCase(repository, FakeIdGenerator(), FakeClock(Instant.fromEpochMilliseconds(1_000))),
        deleteCard = DeleteCardUseCase(repository),
        observeLuckyPatterns = ObserveLuckyPatternsUseCase(repository),
        importing = ImportEditing(session, key, repository, FakeIdGenerator("p-")),
    )

    private fun CardEditorViewModel.type(digits: String) = digits.forEach { onEvent(CardEditorEvent.Digit(it.digitToInt())) }

    // AC-28: pre-filled, every flag shown
    @Test
    fun `it opens the imported card with its label and read flags`() = runTest {
        start()
        val vm = editor(key = 1)

        val state = vm.uiState.value
        assertTrue(state.isImport)
        assertFalse(state.isNew)
        assertTrue(state.canDelete)
        assertEquals("0125765", state.label)
        assertEquals("5", state.cells[0].text)
        assertEquals(ImportFlag.CHECK, state.cells[0].readFlag)
        assertNull(state.cells[1].readFlag)
    }

    // AC-28: Save applies to the review list, never to the Game
    @Test
    fun `done writes the changes into the import and stores nothing`() = runTest {
        start()
        val vm = editor(key = 1)

        vm.effects.test {
            vm.onEvent(CardEditorEvent.CellTapped(0))
            vm.onEvent(CardEditorEvent.Backspace)
            vm.type("4")
            vm.onEvent(CardEditorEvent.LabelChanged(" Lucky sheet "))
            vm.onEvent(CardEditorEvent.Save)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        val card = session.card(1) ?: error("card 1 left the import")
        assertEquals(Cell.Number(4), card.layout.cells[0])
        assertNull(card.flags[0])
        assertEquals("Lucky sheet", card.label)
        assertEquals(0, repository.saveCount)
    }

    // AC-29
    @Test
    fun `a regular card's emptied cell stays missing`() = runTest {
        start()
        val vm = editor(key = 1)

        vm.onEvent(CardEditorEvent.CellTapped(1))
        vm.onEvent(CardEditorEvent.Backspace)
        vm.onEvent(CardEditorEvent.Backspace)
        vm.onEvent(CardEditorEvent.Save)

        val card = session.card(1) ?: error("card 1 left the import")
        assertEquals(Cell.Missing, card.layout.cells[1])
        assertEquals(ReadFlag.MISSING, card.flags[1])
    }

    // AC-30: a new shape needs a lucky Pattern of its own, named by the user
    @Test
    fun `a lucky card whose shape changes asks for its new pattern's name`() = runTest {
        start()
        val vm = editor(key = 2)
        assertTrue(vm.uiState.value.isLuckyNumbers)

        // Outside its shape a lucky Card's Cells are FREE, as when a saved lucky Card is edited.
        vm.onEvent(CardEditorEvent.CellTapped(0))
        vm.onEvent(CardEditorEvent.MakeNumber(0))
        vm.type("3")
        vm.onEvent(CardEditorEvent.Save)
        assertEquals(EditorDialog.NameLuckyPattern(name = "", problem = null), vm.uiState.value.dialog)
        vm.onEvent(CardEditorEvent.PatternNameChanged("Hook"))
        vm.effects.test {
            vm.onEvent(CardEditorEvent.ConfirmPatternName)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }

        val card = session.card(2) ?: error("card 2 left the import")
        assertEquals("Hook", card.luckyPattern?.let { LuckyPatternNaming.textOf(it) })
        assertEquals(listOf(card.luckyPattern), session.contents.value.pending)
        assertEquals(0, repository.saveCount)
    }

    // AC-28: "Keep changes" or "Discard changes"
    @Test
    fun `leaving with changes asks to keep or discard them`() = runTest {
        start()
        val vm = editor(key = 1)
        val before = session.card(1)

        vm.onEvent(CardEditorEvent.LabelChanged("Other"))
        vm.onEvent(CardEditorEvent.Leave)
        assertEquals(EditorDialog.LeaveImport, vm.uiState.value.dialog)
        vm.effects.test {
            vm.onEvent(CardEditorEvent.Discard)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        assertEquals(before, session.card(1))
    }

    // AC-29: judged as the import keeps it, an emptied regular Cell is Missing, as it was
    @Test
    fun `typing into a missing cell and erasing it is no change`() = runTest {
        session.start(listOf(ImportKind.classify(parsed(*FULL.copyOf().also { it[0] = "5 . 32 58 73" }), key = 1, library)), emptyList())
        val vm = editor(key = 1)

        vm.onEvent(CardEditorEvent.CellTapped(1))
        vm.type("27")
        vm.onEvent(CardEditorEvent.CellTapped(1))
        vm.onEvent(CardEditorEvent.Backspace)
        vm.effects.test {
            vm.onEvent(CardEditorEvent.Leave)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        assertNull(vm.uiState.value.dialog)
    }

    // AC-32: "Remove from import", in the editor too
    @Test
    fun `remove from import takes the card out of the import`() = runTest {
        start()
        val vm = editor(key = 1)

        vm.effects.test {
            vm.onEvent(CardEditorEvent.Delete)
            assertEquals(CardEditorEffect.Close, awaitItem())
        }
        assertEquals(listOf(2), session.contents.value.cards.map { it.key })
        assertEquals(0, repository.deleteCount)
    }

    @Test
    fun `a card no longer in the import can't be opened`() = runTest {
        start()
        session.remove(1)

        assertEquals(EditorError.LoadFailed, editor(key = 1).uiState.value.error)
    }
}
