package com.beam.bingle.feature.play.presentation

import app.cash.turbine.test
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.BuiltInPattern.BLACKOUT
import com.beam.bingle.core.model.BuiltInPattern.FOUR_CORNERS
import com.beam.bingle.core.model.BuiltInPattern.SINGLE_LINE
import com.beam.bingle.core.model.BuiltInPattern.X
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.play.GAME
import com.beam.bingle.feature.play.domain.FakePatternCatalog
import com.beam.bingle.feature.play.domain.FakePlayRepository
import com.beam.bingle.feature.play.domain.ObservePlayUseCase
import com.beam.bingle.feature.play.domain.PatternCatalog
import com.beam.bingle.feature.play.domain.SetActivePatternsUseCase
import com.beam.bingle.feature.play.testCard
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Spec 012: step 3 (AC-10 to AC-12) and Game detail's Patterns section and "Change" (AC-18, AC-20; plan R1). */
class GamePatternsViewModelTest : MainDispatcherTest() {
    /** Standard: B 14 3 11 1 7 · I 16–20 · N 31 32 F 33 34 · G 46–50 · O 61–65. */
    private val a = testCard("a", createdAt = 1)
    private val repository = FakePlayRepository(a)
    private val catalog = FakePatternCatalog()
    private val custom = WinPattern(PatternId("custom-1"), PatternName.Custom("Kite"), listOf(setOf(0, 6, 12)))

    /** Both diagonals of [a], ending with 7: card a completes X on 7. */
    private val xCalls = listOf(14, 17, 49, 65, 61, 47, 19, 7)

    private fun viewModel(openPickerAtStart: Boolean = false) = GamePatternsViewModel(
        GameId(GAME),
        openPickerAtStart,
        ObservePlayUseCase(repository, catalog),
        SetActivePatternsUseCase(repository),
    )

    private fun playing(vararg patterns: BuiltInPattern, calls: List<Int> = emptyList(), wins: List<Win> = emptyList()) {
        repository.state.value = repository.state.value.copy(activePatterns = patterns.map { it.id }.toSet(), calls = calls, wins = wins)
    }

    private val GamePatternsViewModel.state get() = uiState.value

    private fun GamePatternsViewModel.select(vararg patterns: BuiltInPattern) =
        patterns.forEach { onEvent(GamePatternsEvent.TogglePattern(it.id.value)) }

    // AC-10, spec 003 Q2
    @Test
    fun `step 3 opens the picker at once with built-ins then custom and nothing selected`() {
        catalog.custom.value = listOf(custom)
        val vm = viewModel(openPickerAtStart = true)

        val picker = assertNotNull(vm.state.picker)
        assertEquals(BuiltInPattern.entries.map { it.id.value } + custom.id.value, picker.options.map { it.id })
        assertTrue(picker.options.none { it.isSelected })
        assertFalse(picker.canConfirm)
    }

    @Test
    fun `game detail starts with the picker closed`() {
        playing(X)
        assertNull(viewModel().state.picker)
    }

    // AC-11
    @Test
    fun `confirm saves the selection and sends Confirmed`() = runTest {
        val vm = viewModel(openPickerAtStart = true)

        vm.effects.test {
            vm.select(SINGLE_LINE, FOUR_CORNERS)
            assertTrue(assertNotNull(vm.state.picker).canConfirm)
            vm.onEvent(GamePatternsEvent.ConfirmPicker)

            assertEquals(GamePatternsEffect.Confirmed, awaitItem())
        }
        assertEquals(setOf(SINGLE_LINE.id, FOUR_CORNERS.id), repository.state.value.activePatterns)
        assertNull(vm.state.picker)
    }

    // AC-11
    @Test
    fun `cannot confirm with nothing selected`() {
        val vm = viewModel(openPickerAtStart = true)

        vm.onEvent(GamePatternsEvent.ConfirmPicker)

        assertEquals(0, repository.writeCount)
        assertNotNull(vm.state.picker)
    }

    // AC-12
    @Test
    fun `dismiss saves nothing`() {
        val vm = viewModel(openPickerAtStart = true)
        vm.select(X)

        vm.onEvent(GamePatternsEvent.DismissPicker)

        assertNull(vm.state.picker)
        assertEquals(0, repository.writeCount)
        assertEquals(emptySet(), repository.state.value.activePatterns)
    }

    // AC-18
    @Test
    fun `lists the active patterns in catalog order with preview and won state`() {
        catalog.custom.value = listOf(custom)
        repository.state.value = repository.state.value.copy(
            activePatterns = setOf(custom.id, X.id, FOUR_CORNERS.id),
            wins = listOf(Win(CardId("a"), X.id, callNumber = 7)),
        )

        val active = viewModel().state.active

        assertEquals(listOf(FOUR_CORNERS.id.value, X.id.value, custom.id.value), active.map { it.id })
        assertEquals(listOf(false, true, false), active.map { it.isWon })
        assertEquals(custom.preview.sorted(), active.last().preview)
    }

    // Edge case: a deleted custom Pattern
    @Test
    fun `ignores an active pattern the catalog no longer has`() {
        repository.state.value = repository.state.value.copy(activePatterns = setOf(X.id, PatternId("gone")))

        assertEquals(listOf(X.id.value), viewModel().state.active.map { it.id })
    }

    // AC-20, spec 003 AC-6
    @Test
    fun `change opens the picker with the current selection and won marks`() {
        playing(X, SINGLE_LINE, wins = listOf(Win(CardId("a"), X.id, callNumber = 7)))
        val vm = viewModel()

        vm.onEvent(GamePatternsEvent.OpenPicker)

        val options = assertNotNull(vm.state.picker).options
        assertEquals(setOf(X.id.value, SINGLE_LINE.id.value), options.filter { it.isSelected }.map { it.id }.toSet())
        assertEquals(listOf(X.id.value), options.filter { it.isWon }.map { it.id })
    }

    // AC-20, spec 003 AC-29, plan R1: Game detail announces a win its own change makes, once.
    @Test
    fun `a change that completes a pattern stores the win and announces it`() {
        playing(BLACKOUT, calls = xCalls)
        val vm = viewModel()

        vm.onEvent(GamePatternsEvent.OpenPicker)
        vm.select(X)
        vm.onEvent(GamePatternsEvent.ConfirmPicker)

        val win = Win(CardId("a"), X.id, callNumber = 7)
        assertEquals(listOf(win), repository.state.value.wins)
        val bingo = assertNotNull(vm.state.bingo)
        assertEquals(listOf("a"), bingo.wins.map { it.card.id })
        assertEquals(PatternName.BuiltIn(X), bingo.wins.single().patternName)

        vm.onEvent(GamePatternsEvent.DismissBingo)
        assertNull(vm.state.bingo)
    }

    @Test
    fun `the picker does not open over the bingo dialog`() {
        playing(BLACKOUT, calls = xCalls)
        val vm = viewModel()
        vm.onEvent(GamePatternsEvent.OpenPicker)
        vm.select(X)
        vm.onEvent(GamePatternsEvent.ConfirmPicker)

        vm.onEvent(GamePatternsEvent.OpenPicker)

        assertNull(vm.state.picker)
    }

    // Edge case: save failure
    @Test
    fun `a failed save keeps the selection and reports the error`() {
        repository.failWrites = true
        val vm = viewModel(openPickerAtStart = true)
        vm.select(X)

        vm.onEvent(GamePatternsEvent.ConfirmPicker)

        assertTrue(vm.state.saveFailed)
        assertEquals(listOf(X.id.value), assertNotNull(vm.state.picker).options.filter { it.isSelected }.map { it.id })
        vm.onEvent(GamePatternsEvent.SaveErrorShown)
        assertFalse(vm.state.saveFailed)
    }

    // AC-11: a double tap saves once.
    @Test
    fun `nothing changes while the selection saves`() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate
        val vm = viewModel(openPickerAtStart = true)
        vm.select(X)

        vm.effects.test {
            vm.onEvent(GamePatternsEvent.ConfirmPicker)
            vm.onEvent(GamePatternsEvent.ConfirmPicker)
            vm.select(SINGLE_LINE)
            vm.onEvent(GamePatternsEvent.DismissPicker)
            assertFalse(assertNotNull(vm.state.picker).canConfirm)

            gate.complete(Unit)
            assertEquals(GamePatternsEffect.Confirmed, awaitItem())
            expectNoEvents()
        }
        assertEquals(1, repository.writeCount)
        assertEquals(setOf(X.id), repository.state.value.activePatterns)
    }

    // Spec 005 AC-28: "New pattern" from step 3 or Game detail comes back selected.
    @Test
    fun `a pattern created from the picker comes back selected with the others kept`() {
        val vm = viewModel(openPickerAtStart = true)
        vm.select(X)

        vm.onEvent(GamePatternsEvent.PatternCreated(custom.id.value))
        assertEquals(listOf(X.id.value), assertNotNull(vm.state.picker).options.filter { it.isSelected }.map { it.id })

        catalog.custom.value = listOf(custom) // the catalog catches up

        assertEquals(setOf(X.id.value, custom.id.value), assertNotNull(vm.state.picker).options.filter { it.isSelected }.map { it.id }.toSet())
    }

    @Test
    fun `loading until the game is read`() {
        val silentCatalog = object : PatternCatalog {
            override fun observePatterns(): Flow<List<WinPattern>> = flow { awaitCancellation() }
        }
        val vm = GamePatternsViewModel(GameId(GAME), true, ObservePlayUseCase(repository, silentCatalog), SetActivePatternsUseCase(repository))

        assertTrue(vm.state.isLoading)
        assertNull(vm.state.picker)
    }

    // Spec 004 AC-6: a finished Game keeps its Patterns.
    @Test
    fun `a finished game's patterns cannot be changed`() {
        playing(X, calls = listOf(7))
        val vm = viewModel()
        repository.state.value = repository.state.value.copy(isFinished = true)

        vm.onEvent(GamePatternsEvent.OpenPicker)

        assertNull(vm.state.picker)
        assertEquals(0, repository.writeCount)
    }

    @Test
    fun `a read failure shows the error state`() {
        repository.observeFailure = IllegalStateException("unreadable")

        assertTrue(viewModel().state.loadFailed)
    }
}
