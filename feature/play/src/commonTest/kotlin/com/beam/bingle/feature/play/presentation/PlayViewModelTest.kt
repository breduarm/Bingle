package com.beam.bingle.feature.play.presentation

import app.cash.turbine.test
import com.beam.bingle.core.model.BingoCard
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.BuiltInPattern.BLACKOUT
import com.beam.bingle.core.model.BuiltInPattern.FOUR_CORNERS
import com.beam.bingle.core.model.BuiltInPattern.SINGLE_LINE
import com.beam.bingle.core.model.BuiltInPattern.X
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.play.GAME
import com.beam.bingle.feature.play.domain.DeleteCardUseCase
import com.beam.bingle.feature.play.domain.EnterCallUseCase
import com.beam.bingle.feature.play.domain.FakePatternCatalog
import com.beam.bingle.feature.play.domain.FakePlayRepository
import com.beam.bingle.feature.play.domain.FinishGameUseCase
import com.beam.bingle.feature.play.domain.ObservePlayUseCase
import com.beam.bingle.feature.play.domain.PlayRepository
import com.beam.bingle.feature.play.domain.PlaySnapshot
import com.beam.bingle.feature.play.domain.ReconcileWinsUseCase
import com.beam.bingle.feature.play.domain.SetActivePatternsUseCase
import com.beam.bingle.feature.play.domain.TapNumberUseCase
import com.beam.bingle.feature.play.luckyCard
import com.beam.bingle.feature.play.numbers
import com.beam.bingle.feature.play.row
import com.beam.bingle.feature.play.standardRows
import com.beam.bingle.feature.play.testCard
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class PlayViewModelTest : MainDispatcherTest() {
    /** Standard: B 14 3 11 1 7 · I 16–20 · N 31 32 F 33 34 · G 46–50 · O 61–65. */
    private val a = testCard("a", createdAt = 1)

    /** Standard, sharing I, N and G with [a]; labelled. */
    private val b = testCard(
        "b",
        listOf(2, 16, 31, 46, 66),
        listOf(4, 17, 32, 47, 67),
        listOf(5, 18, "F", 48, 68),
        listOf(6, 19, 33, 49, 69),
        listOf(8, 20, 34, 50, 70),
        label = "Blue 42",
        createdAt = 3,
    )

    private val draft = testCard("d", *standardRows().also { it[0] = listOf(null, 16, 31, 46, 61) }, createdAt = 2)

    private val repository = FakePlayRepository(a, draft, b)
    private val catalog = FakePatternCatalog()
    private val clock = FakeClock(Instant.fromEpochMilliseconds(5_000))

    /** Both diagonals of [a], ending with 7: card a completes X (and Single line) on 7. */
    private val xCalls = listOf(14, 17, 49, 65, 61, 47, 19, 7)

    private fun viewModel(): PlayViewModel {
        val observe = ObservePlayUseCase(repository, catalog)
        return PlayViewModel(
            GameId(GAME), observe,
            SetActivePatternsUseCase(repository), ReconcileWinsUseCase(repository), FinishGameUseCase(repository, clock),
            TapNumberUseCase(EnterCallUseCase(repository), repository), DeleteCardUseCase(repository),
        )
    }

    /** A Game already playing [patterns], with [calls] made. */
    private fun playing(vararg patterns: BuiltInPattern = arrayOf(SINGLE_LINE), calls: List<Int> = emptyList(), wins: List<Win> = emptyList()) {
        repository.state.value = repository.state.value.copy(activePatterns = patterns.map { it.id }.toSet(), calls = calls, wins = wins)
    }

    /** A board tap: calls [number], or removes its Call if it is called (spec 010). */
    private fun PlayViewModel.call(number: Int) = onEvent(PlayEvent.TapNumber(number))

    private val PlayViewModel.state get() = uiState.value

    private fun win(card: BingoCard, pattern: BuiltInPattern, call: Int) = Win(card.id, pattern.id, call)

    // AC-4, AC-5

    @Test
    fun `first open shows the picker and the board disabled`() = runTest {
        val vm = viewModel()

        val picker = assertNotNull(vm.state.picker)
        assertEquals(listOf("single_line", "four_corners", "x", "blackout"), picker.options.map { it.id })
        assertTrue(picker.options.none { it.isSelected })
        assertFalse(vm.state.isBoardEnabled)
    }

    @Test
    fun `the picker shows each pattern's name and preview`() = runTest {
        val option = assertNotNull(viewModel().state.picker).options.first { it.id == "four_corners" }

        assertEquals(PatternName.BuiltIn(FOUR_CORNERS), option.name)
        assertEquals(listOf(0, 4, 20, 24), option.preview)
    }

    // Spec 013 AC-1, AC-2: each tap is saved at once; there is no confirm.
    @Test
    fun `picker saves each tap and the board opens once it is closed`() = runTest {
        val vm = viewModel()
        assertTrue(assertNotNull(vm.state.picker).savesOnTap)
        assertEquals(0, repository.writeCount)

        vm.onEvent(PlayEvent.TogglePattern("x"))
        assertEquals(setOf(X.id), repository.state.value.activePatterns)
        vm.onEvent(PlayEvent.TogglePattern("blackout"))
        assertEquals(setOf(X.id, BLACKOUT.id), repository.state.value.activePatterns)
        vm.onEvent(PlayEvent.DismissPicker)

        assertNull(vm.state.picker)
        assertEquals(setOf(X.id, BLACKOUT.id), repository.state.value.activePatterns)
        assertTrue(vm.state.isBoardEnabled)
    }

    // Spec 013 AC-3 (spec 003 AC-5): at least one Pattern stays selected.
    @Test
    fun `unticking the only pattern keeps it and says one is needed`() = runTest {
        playing(X)
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenPicker)

        vm.onEvent(PlayEvent.TogglePattern("x"))

        val picker = assertNotNull(vm.state.picker)
        assertTrue(picker.needsOneHint)
        assertEquals(listOf("x"), picker.options.filter { it.isSelected }.map { it.id })
        assertEquals(setOf(X.id), repository.state.value.activePatterns)
        assertEquals(0, repository.writeCount)

        vm.onEvent(PlayEvent.TogglePattern("blackout"))
        assertFalse(assertNotNull(vm.state.picker).needsOneHint)
    }

    // Spec 013 AC-2: closing saves nothing more and discards nothing.
    @Test
    fun `closing the picker after a tap keeps the change`() = runTest {
        playing(SINGLE_LINE)
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenPicker)
        vm.onEvent(PlayEvent.TogglePattern("x"))
        val writes = repository.writeCount

        vm.onEvent(PlayEvent.DismissPicker)

        assertEquals(writes, repository.writeCount)
        assertEquals(listOf("single_line", "x"), vm.state.activePatterns.map { it.id })
    }

    // Spec 013 AC-7: fast taps end on the selection shown, and each win is announced once.
    @Test
    fun `fast taps end on the shown selection and announce once`() = runTest {
        playing(BLACKOUT, calls = a.row(0).toList() + 75)
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenPicker)
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate

        vm.onEvent(PlayEvent.TogglePattern("single_line"))
        vm.onEvent(PlayEvent.TogglePattern("single_line"))
        vm.onEvent(PlayEvent.TogglePattern("single_line"))
        vm.onEvent(PlayEvent.TogglePattern("x"))
        gate.complete(Unit)

        val shown = assertNotNull(vm.state.picker).options.filter { it.isSelected }.map { it.id }.toSet()
        assertEquals(setOf("single_line", "blackout", "x"), shown)
        assertEquals(setOf(SINGLE_LINE.id, BLACKOUT.id, X.id), repository.state.value.activePatterns)
        assertEquals(listOf(win(a, SINGLE_LINE, 75)), repository.state.value.wins)
        assertEquals(listOf("a"), vm.state.bingo?.wins?.map { it.card.id })
    }

    @Test
    fun `dismissing the picker without a pattern asks to choose`() = runTest {
        val vm = viewModel()

        vm.onEvent(PlayEvent.DismissPicker)

        assertTrue(vm.state.needsPatterns)
        assertFalse(vm.state.isBoardEnabled)
    }

    // AC-6, AC-7, AC-8, AC-9

    @Test
    fun `picker shows the current selection and won patterns`() = runTest {
        playing(BLACKOUT, X, calls = xCalls, wins = listOf(win(a, X, 7)))
        val vm = viewModel()

        vm.onEvent(PlayEvent.OpenPicker)

        val options = assertNotNull(vm.state.picker).options.associateBy { it.id }
        assertEquals(setOf("blackout", "x"), options.values.filter { it.isSelected }.map { it.id }.toSet())
        assertTrue(options.getValue("x").isWon)
        assertFalse(options.getValue("blackout").isWon)
    }

    @Test
    fun `chips show won or open`() = runTest {
        playing(BLACKOUT, X, calls = xCalls, wins = listOf(win(a, X, 7)))

        val chips = viewModel().state.activePatterns

        assertEquals(listOf("x" to true, "blackout" to false), chips.map { it.id to it.isWon })
    }

    @Test
    fun `re-adding a pattern makes it active`() = runTest {
        playing(SINGLE_LINE, BLACKOUT)
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenPicker)
        vm.onEvent(PlayEvent.TogglePattern("blackout"))
        assertEquals(listOf("single_line"), vm.state.activePatterns.map { it.id })

        vm.onEvent(PlayEvent.TogglePattern("blackout"))

        assertEquals(listOf("single_line", "blackout"), vm.state.activePatterns.map { it.id })
    }

    @Test
    fun `removing a won pattern keeps it won`() = runTest {
        playing(BLACKOUT, X, calls = xCalls, wins = listOf(win(a, X, 7)))
        val vm = viewModel()

        vm.onEvent(PlayEvent.OpenPicker)
        vm.onEvent(PlayEvent.TogglePattern("x"))

        assertEquals(setOf(BLACKOUT.id), repository.state.value.activePatterns)
        assertEquals(listOf(win(a, X, 7)), repository.state.value.wins)
        assertTrue(assertNotNull(vm.state.picker).options.first { it.id == "x" }.isWon)
    }

    // AC-10 to AC-15

    // AC-16 to AC-20

    @Test
    fun `a call marks every card holding it`() = runTest {
        playing()
        val vm = viewModel()

        vm.call(16)

        val marked = vm.state.cards.associate { card -> card.id to card.cells.filter { it.isMarked && !it.isFree }.map { it.number } }
        assertEquals(mapOf("a" to listOf(16), "b" to listOf(16)), marked)
        assertEquals(LatestCallUi(CallUi(16, "I"), markedCards = 2), vm.state.latestCall)
    }

    @Test
    fun `a call on no card is recorded and says so`() = runTest {
        playing()
        val vm = viewModel()

        vm.call(75)

        assertEquals(LatestCallUi(CallUi(75, "O"), markedCards = 0), vm.state.latestCall)
        assertEquals(1, vm.state.callCount)
    }

    @Test
    fun `the free center of a standard card is marked from the start`() = runTest {
        playing()

        val center = viewModel().state.cards.first().cells[12]

        assertTrue(center.isFree && center.isMarked)
        assertEquals("N" to 3, center.column to center.row)
    }

    @Test
    fun `drafts are not shown and are counted`() = runTest {
        playing()

        val state = viewModel().state

        assertEquals(listOf("a", "b"), state.cards.map { it.id })
        assertEquals(1, state.incompleteCards)
    }

    // Spec 014 AC-27, AC-24: regular Cards first, then lucky ones; lucky Patterns and their wins are tagged.
    @Test
    fun `lucky cards follow the regular ones and lucky patterns are tagged`() = runTest {
        val plus = LuckyBuiltInPattern.PLUS.pattern
        val lucky = luckyCard("l", plus.preview, createdAt = 0)
        repository.cards = listOf(lucky, a, b)
        repository.state.value = repository.state.value.copy(
            activePatterns = setOf(BuiltInPattern.X.id, plus.id),
            calls = lucky.numbers().toList(),
            wins = listOf(Win(lucky.id, plus.id, lucky.numbers().last())),
        )
        val vm = viewModel()

        assertEquals(listOf("a", "b", "l"), vm.state.cards.map { it.id })
        assertEquals(listOf(false, true), vm.state.activePatterns.map { it.isLucky })
        vm.onEvent(PlayEvent.OpenCard("l"))
        assertEquals(listOf(true), vm.state.cardDetail?.wins?.map { it.isLucky })
    }

    // AC-21 to AC-23

    @Test
    fun `the latest call and the count`() = runTest {
        playing(calls = listOf(1, 16, 31, 46, 61, 2))

        val state = viewModel().state

        assertEquals(CallUi(2, "B"), state.latestCall?.call)
        assertEquals(6, state.callCount)
    }

    @Test
    fun `all calls in order`() = runTest {
        playing(calls = listOf(1, 16, 31, 46, 61, 2))
        val vm = viewModel()

        vm.onEvent(PlayEvent.ShowAllCalls)
        assertEquals(listOf(2, 61, 46, 31, 16, 1), vm.state.allCalls?.map { it.number })
        vm.onEvent(PlayEvent.HideAllCalls)
        assertNull(vm.state.allCalls)
    }

    @Test
    fun `removing the last call unmarks removes the win and reopens the pattern`() = runTest {
        playing(calls = (a.row(0) - 61).toList())
        val vm = viewModel()
        vm.call(61)
        assertNotNull(vm.state.bingo)
        vm.onEvent(PlayEvent.DismissBingo)

        vm.call(61)

        assertEquals(PlayMessage.Removed(CallUi(61, "O")), vm.state.message)
        assertTrue(repository.state.value.wins.isEmpty())
        assertFalse(vm.state.activePatterns.single().isWon)
        assertFalse(vm.state.cards.first().cells[4].isMarked)
    }

    @Test
    fun `removing every call goes back to no calls`() = runTest {
        playing(calls = listOf(52, 7))
        val vm = viewModel()

        vm.call(7)
        vm.call(52)

        assertTrue(repository.state.value.calls.isEmpty())
        assertNull(vm.state.latestCall)
        assertEquals(2, repository.writeCount)
    }

    // AC-24 to AC-28

    @Test
    fun `bingo lists every win with card name and winning cells`() = runTest {
        playing(calls = listOf(16, 17, 18, 19))
        val vm = viewModel()

        vm.call(20)

        val wins = assertNotNull(vm.state.bingo).wins
        assertEquals(listOf("a" to null, "b" to "Blue 42"), wins.map { it.card.id to it.card.label })
        // "Card N" counts the Draft, as in Game detail: a is 1 and b is 3.
        assertEquals(listOf(1, 3), wins.map { it.card.number })
        assertEquals(listOf(1, 6, 11, 16, 21), wins.first().winningCells)
        assertTrue(wins.all { it.patternName == PatternName.BuiltIn(SINGLE_LINE) })
    }

    @Test
    fun `keep playing closes and keeps the wins`() = runTest {
        playing(calls = listOf(16, 17, 18, 19))
        val vm = viewModel()
        vm.call(20)

        vm.onEvent(PlayEvent.DismissBingo)

        assertNull(vm.state.bingo)
        assertTrue(vm.state.isBoardEnabled)
        assertEquals(2, repository.state.value.wins.size)
    }

    @Test
    fun `all patterns won says so and still takes calls`() = runTest {
        playing(X, calls = xCalls, wins = listOf(win(a, X, 7)))
        val vm = viewModel()

        assertTrue(vm.state.allPatternsWon)
        vm.call(52)

        assertEquals(xCalls + 52, repository.state.value.calls)
    }

    // AC-29 to AC-32

    // Spec 013 AC-4: announced at once; after "Keep playing" the sheet is still open.
    @Test
    fun `ticking a pattern announces a card that already completes and keeps the picker`() = runTest {
        playing(BLACKOUT, calls = a.row(0).toList() + 75)
        val vm = viewModel()

        vm.onEvent(PlayEvent.OpenPicker)
        vm.onEvent(PlayEvent.TogglePattern("single_line"))

        assertEquals(listOf(win(a, SINGLE_LINE, 75)), repository.state.value.wins)
        assertEquals(listOf("a"), vm.state.bingo?.wins?.map { it.card.id })
        vm.onEvent(PlayEvent.DismissBingo)
        assertEquals(setOf("blackout", "single_line"), assertNotNull(vm.state.picker).options.filter { it.isSelected }.map { it.id }.toSet())
    }

    @Test
    fun `opening play announces an edited card that now completes`() = runTest {
        playing(calls = listOf(2, 21, 36, 51, 66, 9))
        repository.cards = listOf(testCard("a", *standardRows().also { it[0] = listOf(2, 21, 36, 51, 66) }))

        val vm = viewModel()

        assertEquals(listOf(win(a, SINGLE_LINE, 9)), repository.state.value.wins)
        assertEquals(listOf("a"), vm.state.bingo?.wins?.map { it.card.id })
    }

    // Spec 006 AC-43: Cards imported during a round are marked from its Calls, like Cards added by hand
    @Test
    fun `a card imported after calls that completes is announced on return`() = runTest {
        playing(calls = listOf(2, 21, 36, 51, 66, 9))
        val imported = testCard("imported", *standardRows().also { it[0] = listOf(2, 21, 36, 51, 66) }, label = "0158077", createdAt = 9)
        repository.cards = listOf(a, imported)

        val vm = viewModel()

        assertEquals(listOf(win(imported, SINGLE_LINE, 9)), repository.state.value.wins)
        assertEquals(listOf("imported"), vm.state.bingo?.wins?.map { it.card.id })
    }

    // Spec 006 AC-37, AC-43: an imported Draft keeps its Missing Cell and is never marked
    @Test
    fun `an imported draft with a missing cell never wins`() = runTest {
        playing(calls = listOf(3, 17, 32, 47, 62, 9))
        val rows = standardRows().also { it[0] = listOf(null, 21, 36, 51, 66) }
        val draft = testCard("imported-draft", *rows, createdAt = 9)
            .let { it.copy(layout = CardLayout(it.layout.cells.mapIndexed { i, cell -> if (i == 0) Cell.Missing else cell })) }
        repository.cards = listOf(draft)

        val vm = viewModel()

        assertTrue(repository.state.value.wins.isEmpty())
        assertNull(vm.state.bingo)
    }

    @Test
    fun `an edited card that no longer completes loses its win silently`() = runTest {
        playing(calls = a.row(0).toList(), wins = listOf(win(a, SINGLE_LINE, 61)))
        repository.cards = listOf(testCard("a", *standardRows().also { it[0] = listOf(9, 16, 31, 46, 61) }))

        val vm = viewModel()

        assertTrue(repository.state.value.wins.isEmpty())
        assertNull(vm.state.bingo)
    }

    @Test
    fun `deleting a card drops only its win from an open dialog`() = runTest {
        playing(calls = listOf(16, 17, 18, 19))
        val vm = viewModel()
        vm.call(20)

        repository.cards = listOf(b)

        assertEquals(listOf("b"), vm.state.bingo?.wins?.map { it.card.id })
    }

    // AC-33, AC-34

    // Spec 012 AC-22: Patterns are chosen in setup, so Play opens straight on the board.
    @Test
    fun `a game set up with patterns opens on the board without the picker`() = runTest {
        playing(SINGLE_LINE, FOUR_CORNERS)

        val state = viewModel().state

        assertNull(state.picker)
        assertFalse(state.needsPatterns)
        assertTrue(state.isBoardEnabled)
    }

    @Test
    fun `reopening restores state without the picker`() = runTest {
        playing(X, calls = xCalls + 52, wins = listOf(win(a, X, 7)))

        val state = viewModel().state

        assertNull(state.picker)
        assertNull(state.bingo)
        assertEquals(CallUi(52, "G"), state.latestCall?.call)
        assertEquals(xCalls.size + 1, state.callCount)
        assertEquals(listOf("x" to true), state.activePatterns.map { it.id to it.isWon })
    }

    // Errors

    @Test
    fun `a failed call shows the error`() = runTest {
        playing()
        val vm = viewModel()
        repository.failWrites = true

        vm.call(52)

        assertTrue(vm.state.saveFailed)
        assertTrue(repository.state.value.calls.isEmpty())
        vm.onEvent(PlayEvent.DismissMessage)
        assertFalse(vm.state.saveFailed)
    }

    // Spec 013 edge case: a failed tap goes back to what is stored, with the picker open.
    @Test
    fun `a failed pattern change reverts the tap and keeps the picker open`() = runTest {
        playing(SINGLE_LINE)
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenPicker)
        repository.failWrites = true

        vm.onEvent(PlayEvent.TogglePattern("x"))

        assertTrue(vm.state.saveFailed)
        assertEquals(listOf("single_line"), vm.state.picker?.options?.filter { it.isSelected }?.map { it.id })
        assertEquals(setOf(SINGLE_LINE.id), repository.state.value.activePatterns)
    }

    @Test
    fun `a read failure shows the load error`() = runTest {
        repository.observeFailure = IllegalStateException("disk")

        val state = viewModel().state

        assertTrue(state.loadFailed)
        assertFalse(state.isLoading)
    }

    // Review fixes

    @Test
    fun `marks follow the card's current cells`() = runTest {
        playing(calls = listOf(14, 9))
        val vm = viewModel()
        assertTrue(vm.state.cards.first().cells[0].isMarked)

        // Card a is edited: 14 becomes 9 (called), and 3 becomes 12 (not called).
        repository.cards = listOf(testCard("a", *standardRows().also {
            it[0] = listOf(9, 16, 31, 46, 61)
            it[1] = listOf(12, 17, 32, 47, 62)
        }))

        val cells = vm.state.cards.single().cells
        assertEquals(9 to true, cells[0].number to cells[0].isMarked)
        assertEquals(12 to false, cells[5].number to cells[5].isMarked)
    }

    @Test
    fun `a failed read during a call shows the error instead of crashing`() = runTest {
        playing()
        val vm = viewModel()
        repository.observeFailure = IllegalStateException("disk")

        vm.call(52)

        assertTrue(vm.state.saveFailed)
        assertTrue(repository.state.value.calls.isEmpty())
    }

    @Test
    fun `a failed read during a pattern change shows the error`() = runTest {
        val vm = viewModel()
        repository.observeFailure = IllegalStateException("disk")

        vm.onEvent(PlayEvent.TogglePattern("x"))

        assertTrue(vm.state.saveFailed)
        // Spec 013 edge case: the tick goes back to what is stored.
        assertTrue(assertNotNull(vm.state.picker).options.none { it.isSelected })
    }

    @Test
    fun `only unknown active patterns ask to choose`() = runTest {
        repository.state.value = repository.state.value.copy(activePatterns = setOf(PatternId("deleted")))

        val vm = viewModel()
        vm.onEvent(PlayEvent.DismissPicker)

        assertTrue(vm.state.needsPatterns)
        assertFalse(vm.state.isBoardEnabled)
        assertTrue(vm.state.activePatterns.isEmpty())
    }

    // Spec 004: finishing a Game

    @Test
    fun `can finish is false with no calls`() = runTest {
        playing()
        val vm = viewModel()

        assertFalse(vm.state.canFinish)
        vm.onEvent(PlayEvent.OpenFinish)
        assertNull(vm.state.finishPrompt)
    }

    @Test
    fun `can finish is true after a call`() = runTest {
        playing(calls = listOf(52))

        assertTrue(viewModel().state.canFinish)
    }

    @Test
    fun `can finish is false while bingo is open`() = runTest {
        playing(X, calls = xCalls.dropLast(1))
        val vm = viewModel()

        vm.call(7)

        assertNotNull(vm.state.bingo)
        assertFalse(vm.state.canFinish)
    }

    @Test
    fun `open finish shows the call and win counts`() = runTest {
        playing(X, SINGLE_LINE, calls = xCalls, wins = listOf(win(a, X, 7), win(a, SINGLE_LINE, 7)))
        val vm = viewModel()

        vm.onEvent(PlayEvent.OpenFinish)

        assertEquals(FinishPromptUi(callCount = 8, winCount = 2), vm.state.finishPrompt)
    }

    @Test
    fun `cancel finish changes nothing`() = runTest {
        playing(calls = listOf(52))
        val vm = viewModel()

        vm.onEvent(PlayEvent.OpenFinish)
        vm.onEvent(PlayEvent.CancelFinish)

        assertNull(vm.state.finishPrompt)
        assertTrue(vm.state.isBoardEnabled)
        assertFalse(repository.state.value.isFinished)
    }

    @Test
    fun `confirm finish emits finished once saved`() = runTest {
        playing(calls = listOf(52))
        val vm = viewModel()

        vm.effects.test {
            vm.onEvent(PlayEvent.OpenFinish)
            vm.onEvent(PlayEvent.ConfirmFinish)

            assertEquals(PlayEffect.Finished, awaitItem())
            expectNoEvents()
        }
        assertTrue(repository.state.value.isFinished)
        assertEquals(listOf(Instant.fromEpochMilliseconds(5_000)), repository.finishedAt)
    }

    @Test
    fun `double confirm finishes once and emits once`() = runTest {
        playing(calls = listOf(52))
        val vm = viewModel()
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate

        vm.effects.test {
            vm.onEvent(PlayEvent.OpenFinish)
            vm.onEvent(PlayEvent.ConfirmFinish)
            vm.onEvent(PlayEvent.ConfirmFinish)
            assertTrue(vm.state.isFinishing)
            gate.complete(Unit)

            assertEquals(PlayEffect.Finished, awaitItem())
            expectNoEvents()
        }
        assertEquals(1, repository.finishedAt.size)
    }

    @Test
    fun `open finish is refused while a call is saving`() = runTest {
        playing(calls = listOf(52))
        val vm = viewModel()
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate

        vm.call(7)
        vm.onEvent(PlayEvent.OpenFinish)

        assertFalse(vm.state.canFinish)
        assertNull(vm.state.finishPrompt)
        gate.complete(Unit)
        assertEquals(listOf(52, 7), repository.state.value.calls)
        assertTrue(vm.state.canFinish)
    }

    @Test
    fun `the board is ignored while the finish prompt is open`() = runTest {
        playing(calls = listOf(52))
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenFinish)
        val writes = repository.writeCount

        vm.call(7)
        vm.call(52)

        assertFalse(vm.state.isBoardEnabled)
        assertEquals(writes, repository.writeCount)
        assertEquals(listOf(52), repository.state.value.calls)
    }

    @Test
    fun `confirm after the game was finished elsewhere emits once`() = runTest {
        playing(calls = listOf(52))
        val vm = viewModel()
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate

        vm.effects.test {
            vm.onEvent(PlayEvent.OpenFinish)
            vm.onEvent(PlayEvent.ConfirmFinish)
            repository.state.value = repository.state.value.copy(isFinished = true)
            gate.complete(Unit)

            assertEquals(PlayEffect.Finished, awaitItem())
            expectNoEvents()
        }
        assertTrue(repository.finishedAt.isEmpty())
        assertFalse(vm.state.saveFailed)
    }

    @Test
    fun `a failed finish keeps the game active and shows the error`() = runTest {
        playing(calls = listOf(52))
        val vm = viewModel()
        repository.failWrites = true

        vm.effects.test {
            vm.onEvent(PlayEvent.OpenFinish)
            vm.onEvent(PlayEvent.ConfirmFinish)
            expectNoEvents()
        }

        assertTrue(vm.state.saveFailed)
        assertNull(vm.state.finishPrompt)
        assertFalse(vm.state.isFinishing)
        assertFalse(repository.state.value.isFinished)
        assertTrue(vm.state.isBoardEnabled)
    }

    @Test
    fun `a finished game blocks calls removals and patterns`() = runTest {
        playing(calls = listOf(52))
        repository.state.value = repository.state.value.copy(isFinished = true)
        val vm = viewModel()
        val writes = repository.writeCount

        vm.call(7)
        vm.call(52)
        vm.onEvent(PlayEvent.OpenPicker)
        vm.onEvent(PlayEvent.OpenFinish)

        assertFalse(vm.state.isBoardEnabled)
        assertFalse(vm.state.canFinish)
        assertNull(vm.state.picker)
        assertNull(vm.state.finishPrompt)
        assertEquals(writes, repository.writeCount)
        assertEquals(listOf(52), repository.state.value.calls)
    }

    @Test
    fun `a game finished elsewhere emits finished`() = runTest {
        playing(calls = listOf(52))
        val vm = viewModel()

        vm.effects.test {
            repository.state.value = repository.state.value.copy(isFinished = true)

            assertEquals(PlayEffect.Finished, awaitItem())
            expectNoEvents()
        }
    }

    // Spec 005: custom Patterns

    private fun custom(id: String, name: String, shape: Set<Int>) = WinPattern(PatternId(id), PatternName.Custom(name), listOf(shape))

    private val topRow = setOf(0, 1, 2, 3, 4)
    private val secondRow = setOf(5, 6, 7, 8, 9)

    /** A Game playing the custom Pattern "p" only, with [calls] made. */
    private fun playingCustom(calls: List<Int>, wins: List<Win> = emptyList()) {
        repository.state.value = repository.state.value.copy(activePatterns = setOf(PatternId("p")), calls = calls, wins = wins)
    }

    @Test
    fun `picker lists custom patterns after built-ins and offers new pattern`() = runTest {
        catalog.custom.value = listOf(custom("p1", "Letter T", setOf(0, 1, 2, 3, 4, 7, 12, 17, 22)))

        val picker = assertNotNull(viewModel().state.picker)

        assertEquals(listOf("single_line", "four_corners", "x", "blackout", "p1"), picker.options.map { it.id })
        assertEquals(PatternName.Custom("Letter T"), picker.options.last().name)
        assertEquals(listOf(0, 1, 2, 3, 4, 7, 12, 17, 22), picker.options.last().preview)
        assertTrue(picker.canCreate)
    }

    @Test
    fun `a custom pattern wins like a built-in`() = runTest {
        catalog.custom.value = listOf(custom("p", "Top row", topRow))
        playingCustom(calls = listOf(14, 16, 31, 46))
        val vm = viewModel()

        vm.call(61)

        assertEquals(listOf(Win(a.id, PatternId("p"), 61)), repository.state.value.wins)
        val bingo = assertNotNull(vm.state.bingo).wins.single()
        assertEquals(PatternName.Custom("Top row"), bingo.patternName)
        assertEquals(topRow.toList(), bingo.winningCells)
    }

    @Test
    fun `a changed shape that now completes is announced at once`() = runTest {
        catalog.custom.value = listOf(custom("p", "Row", secondRow))
        playingCustom(calls = a.row(0).toList())
        val vm = viewModel()
        assertNull(vm.state.bingo)

        catalog.custom.value = listOf(custom("p", "Row", topRow))

        assertEquals(listOf(Win(a.id, PatternId("p"), 61)), repository.state.value.wins)
        assertEquals(listOf("a"), vm.state.bingo?.wins?.map { it.card.id })
    }

    @Test
    fun `a changed shape that no longer completes loses its win silently`() = runTest {
        catalog.custom.value = listOf(custom("p", "Row", topRow))
        playingCustom(calls = a.row(0).toList(), wins = listOf(Win(a.id, PatternId("p"), 61)))
        val vm = viewModel()

        catalog.custom.value = listOf(custom("p", "Row", secondRow))

        assertTrue(repository.state.value.wins.isEmpty())
        assertNull(vm.state.bingo)
        assertEquals(listOf("p" to false), vm.state.activePatterns.map { it.id to it.isWon })
    }

    @Test
    fun `a game left with no active pattern opens the picker first`() = runTest {
        // A deleted custom Pattern leaves the Game's active Patterns; its win stays (AC-25).
        repository.state.value = repository.state.value.copy(calls = listOf(14), wins = listOf(Win(a.id, PatternId("gone"), 14)))

        val vm = viewModel()

        assertNotNull(vm.state.picker)
        assertEquals(listOf(Win(a.id, PatternId("gone"), 14)), repository.state.value.wins)
    }

    // Spec 013 AC-6: the new Pattern is selected and saved at once.
    @Test
    fun `pattern created selects it in the open picker`() = runTest {
        val vm = viewModel()
        vm.onEvent(PlayEvent.TogglePattern("x"))
        catalog.custom.value = listOf(custom("p1", "Letter T", topRow))

        vm.onEvent(PlayEvent.PatternCreated("p1"))

        val selected = assertNotNull(vm.state.picker).options.filter { it.isSelected }.map { it.id }
        assertEquals(listOf("x", "p1"), selected)
        assertEquals(setOf(X.id, PatternId("p1")), repository.state.value.activePatterns)
    }

    @Test
    fun `pattern created before the catalog has it is selected when it arrives`() = runTest {
        val vm = viewModel()

        vm.onEvent(PlayEvent.PatternCreated("p1"))
        assertTrue(assertNotNull(vm.state.picker).options.none { it.isSelected })
        catalog.custom.value = listOf(custom("p1", "Letter T", topRow))

        assertEquals(listOf("p1"), assertNotNull(vm.state.picker).options.filter { it.isSelected }.map { it.id })
        assertEquals(setOf(PatternId("p1")), repository.state.value.activePatterns)
    }

    @Test
    fun `pattern created with the picker closed opens it with the active patterns`() = runTest {
        playing(SINGLE_LINE)
        catalog.custom.value = listOf(custom("p1", "Letter T", topRow))
        val vm = viewModel()
        assertNull(vm.state.picker)

        vm.onEvent(PlayEvent.PatternCreated("p1"))

        assertEquals(listOf("single_line", "p1"), assertNotNull(vm.state.picker).options.filter { it.isSelected }.map { it.id })
        assertEquals(setOf(SINGLE_LINE.id, PatternId("p1")), repository.state.value.activePatterns)
    }

    @Test
    fun `pattern created before play has loaded is selected once it loads`() = runTest {
        playing(SINGLE_LINE)
        catalog.custom.value = listOf(custom("p1", "Letter T", topRow))
        val gate = MutableStateFlow(false)
        val observe = ObservePlayUseCase(GatedPlayRepository(repository, gate), catalog)
        val vm = PlayViewModel(
            GameId(GAME), observe,
            SetActivePatternsUseCase(repository), ReconcileWinsUseCase(repository), FinishGameUseCase(repository, clock),
            TapNumberUseCase(EnterCallUseCase(repository), repository), DeleteCardUseCase(repository),
        )

        vm.onEvent(PlayEvent.PatternCreated("p1"))
        gate.value = true

        assertEquals(listOf("single_line", "p1"), assertNotNull(vm.state.picker).options.filter { it.isSelected }.map { it.id })
    }

    @Test
    fun `pattern created is dropped when the picker is dismissed before it arrives`() = runTest {
        val vm = viewModel()
        vm.onEvent(PlayEvent.PatternCreated("p1"))
        vm.onEvent(PlayEvent.DismissPicker)

        catalog.custom.value = listOf(custom("p1", "Letter T", topRow))

        assertNull(vm.state.picker)
    }

    @Test
    fun `pattern created does not open the picker over the bingo dialog`() = runTest {
        playing(calls = listOf(16, 17, 18, 19))
        catalog.custom.value = listOf(custom("p1", "Letter T", topRow))
        val vm = viewModel()
        vm.call(20)
        assertNotNull(vm.state.bingo)

        vm.onEvent(PlayEvent.PatternCreated("p1"))

        assertNull(vm.state.picker)
    }

    @Test
    fun `pattern created on a finished game is ignored`() = runTest {
        playing(SINGLE_LINE, calls = listOf(14))
        repository.state.value = repository.state.value.copy(isFinished = true)
        catalog.custom.value = listOf(custom("p1", "Letter T", topRow))
        val vm = viewModel()

        vm.onEvent(PlayEvent.PatternCreated("p1"))

        assertNull(vm.state.picker)
    }

    // Spec 013 AC-6, AC-7: writes queue in order, so a Pattern created while a tap saves is saved after it.
    @Test
    fun `pattern created while a tap is saving is saved after it`() = runTest {
        val vm = viewModel()
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate
        vm.onEvent(PlayEvent.TogglePattern("x"))
        catalog.custom.value = listOf(custom("p1", "Letter T", topRow))

        vm.onEvent(PlayEvent.PatternCreated("p1"))
        gate.complete(Unit)

        assertEquals(setOf("x", "p1"), assertNotNull(vm.state.picker).options.filter { it.isSelected }.map { it.id }.toSet())
        assertEquals(setOf(X.id, PatternId("p1")), repository.state.value.activePatterns)
    }

    // Spec 010: the board

    private fun PlayViewModel.tap(number: Int) = call(number)

    @Test
    fun `board has 75 numbers in five letter groups`() = runTest {
        playing()

        val board = viewModel().state.board

        assertEquals(listOf("B", "I", "N", "G", "O"), board.map { it.letter })
        assertEquals((1..75).toList(), board.flatMap { group -> group.numbers.map { it.number } })
        assertEquals((16..30).toList(), board[1].numbers.map { it.number })
    }

    @Test
    fun `board marks called numbers`() = runTest {
        playing(calls = listOf(7, 52))

        val called = viewModel().state.board.flatMap { it.numbers }.filter { it.isCalled }.map { it.number }

        assertEquals(listOf(7, 52), called)
    }

    @Test
    fun `tap calls a number at once with its wins`() = runTest {
        playing(X, calls = xCalls - 7)
        val vm = viewModel()

        vm.tap(7)

        assertEquals(xCalls - 7 + 7, repository.state.value.calls)
        assertTrue(vm.state.board[0].numbers.first { it.number == 7 }.isCalled)
        assertEquals(LatestCallUi(CallUi(7, "B"), markedCards = 1), vm.state.latestCall)
        assertEquals(listOf(win(a, X, 7)), repository.state.value.wins)
        assertNotNull(vm.state.bingo)
    }

    @Test
    fun `tap on a called number removes it from the board the count and every call`() = runTest {
        playing(calls = listOf(16, 52, 7))
        val vm = viewModel()
        vm.onEvent(PlayEvent.ShowAllCalls)

        vm.tap(52)

        assertEquals(listOf(16, 7), repository.state.value.calls)
        assertFalse(vm.state.board[3].numbers.first { it.number == 52 }.isCalled)
        assertEquals(2, vm.state.callCount)
        assertEquals(listOf(7, 16), vm.state.allCalls?.map { it.number })
        assertEquals(PlayMessage.Removed(CallUi(52, "G")), vm.state.message)
        // Its marks are gone: card b holds 16 and nothing else called is on it.
        assertEquals(listOf(16), vm.state.cards.first { it.id == "b" }.cells.filter { it.isMarked && !it.isFree }.map { it.number })
    }

    @Test
    fun `a removed number can be called again as the newest`() = runTest {
        playing(calls = listOf(16, 52, 7))
        val vm = viewModel()

        vm.tap(52)
        vm.tap(52)

        assertEquals(listOf(16, 7, 52), repository.state.value.calls)
        assertEquals(CallUi(52, "G"), vm.state.latestCall?.call)
    }

    @Test
    fun `removing the winning call removes the win`() = runTest {
        playing(X, calls = xCalls, wins = listOf(win(a, X, 7)))
        val vm = viewModel()

        vm.tap(14)

        assertTrue(repository.state.value.wins.isEmpty())
        assertFalse(assertNotNull(vm.state.activePatterns.single()).isWon)
    }

    @Test
    fun `a removal that reopens a pattern shows bingo`() = runTest {
        // a won Single line on 61 with its first row; b then completed its own first row with 66, not announced.
        playing(calls = listOf(14, 16, 31, 46, 61, 2, 66), wins = listOf(win(a, SINGLE_LINE, 61)))
        val vm = viewModel()

        vm.tap(14)

        assertEquals(listOf(win(b, SINGLE_LINE, 66)), repository.state.value.wins)
        assertEquals(listOf("b"), assertNotNull(vm.state.bingo).wins.map { it.card.id })
    }

    @Test
    fun `a card that completes the reopened pattern by another shape shows bingo again`() = runTest {
        // a won Single line on 61 with its first row; its column O (61 to 65) was completed on 65, not announced.
        playing(calls = listOf(14, 16, 31, 46, 61, 62, 63, 64, 65), wins = listOf(win(a, SINGLE_LINE, 61)))
        val vm = viewModel()

        vm.tap(14)

        assertEquals(listOf(win(a, SINGLE_LINE, 65)), repository.state.value.wins)
        assertEquals(listOf("a"), assertNotNull(vm.state.bingo).wins.map { it.card.id })
        assertTrue(assertNotNull(vm.state.activePatterns.single()).isWon)
    }

    @Test
    fun `board is disabled without an active pattern`() = runTest {
        val vm = viewModel()
        assertFalse(vm.state.isBoardEnabled)

        vm.tap(7)

        assertTrue(repository.state.value.calls.isEmpty())
    }

    @Test
    fun `board is enabled while playing`() = runTest {
        playing()
        assertTrue(viewModel().state.isBoardEnabled)
    }

    @Test
    fun `all 75 called still removes on tap`() = runTest {
        playing(BLACKOUT, calls = (1..75).toList())
        val vm = viewModel()
        vm.onEvent(PlayEvent.DismissBingo) // the Blackout wins announced on open
        assertTrue(vm.state.allNumbersCalled)
        assertTrue(vm.state.isBoardEnabled)

        vm.tap(75)

        assertEquals(74, repository.state.value.calls.size)
        assertFalse(vm.state.allNumbersCalled)
    }

    @Test
    fun `taps are ignored while bingo is shown`() = runTest {
        playing(X, calls = xCalls - 7)
        val vm = viewModel()
        vm.tap(7)
        assertNotNull(vm.state.bingo)
        assertFalse(vm.state.isBoardEnabled)

        vm.tap(52)
        vm.tap(7)

        assertEquals(xCalls, repository.state.value.calls)
    }

    @Test
    fun `two fast taps on two numbers record both in order`() = runTest {
        playing()
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate
        val vm = viewModel()

        vm.tap(52)
        vm.tap(7)
        gate.complete(Unit)

        assertEquals(listOf(52, 7), repository.state.value.calls)
    }

    @Test
    fun `a double tap calls then removes`() = runTest {
        playing()
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate
        val vm = viewModel()

        vm.tap(52)
        vm.tap(52)
        gate.complete(Unit)

        assertTrue(repository.state.value.calls.isEmpty())
        assertEquals(PlayMessage.Removed(CallUi(52, "G")), vm.state.message)
    }

    @Test
    fun `a failed removal keeps the call and shows the error`() = runTest {
        playing(calls = listOf(7, 52))
        val vm = viewModel()
        repository.failWrites = true

        vm.tap(7)

        assertEquals(listOf(7, 52), repository.state.value.calls)
        assertTrue(vm.state.saveFailed)
        assertTrue(vm.state.board[0].numbers.first { it.number == 7 }.isCalled)
    }

    @Test
    fun `finish waits for a tap in progress`() = runTest {
        playing(calls = listOf(7))
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate
        val vm = viewModel()

        vm.tap(52)
        assertFalse(vm.state.canFinish)
        gate.complete(Unit)

        assertTrue(vm.state.canFinish)
    }

    @Test
    fun `removing a call with 36 cards updates every card`() = runTest {
        repository.cards = (1..36).map { testCard("c$it", createdAt = it.toLong()) }
        playing(calls = listOf(16, 52))
        val vm = viewModel()

        vm.tap(16)

        assertEquals(36, vm.state.cards.size)
        assertTrue(vm.state.cards.all { card -> card.cells.none { it.isMarked && it.number == 16 } })
    }
    // Spec 013 AC-7: a picker reopened before a queued tap lands shows that tap, so the next one builds on it.
    @Test
    fun `reopening the picker while a tap saves shows the tap`() = runTest {
        playing(SINGLE_LINE)
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenPicker)
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate
        vm.onEvent(PlayEvent.TogglePattern("x"))
        vm.onEvent(PlayEvent.DismissPicker)

        vm.onEvent(PlayEvent.OpenPicker)
        vm.onEvent(PlayEvent.TogglePattern("blackout"))
        gate.complete(Unit)

        val shown = assertNotNull(vm.state.picker).options.filter { it.isSelected }.map { it.id }.toSet()
        assertEquals(setOf("single_line", "x", "blackout"), shown)
        assertEquals(setOf(SINGLE_LINE.id, X.id, BLACKOUT.id), repository.state.value.activePatterns)
    }

    // Spec 013 AC-2, AC-4: closing doesn't cancel a queued tap; its win is still announced.
    @Test
    fun `a tap still saves and announces after the picker is closed`() = runTest {
        playing(BLACKOUT, calls = a.row(0).toList() + 75)
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenPicker)
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate
        vm.onEvent(PlayEvent.TogglePattern("single_line"))
        vm.onEvent(PlayEvent.DismissPicker)

        gate.complete(Unit)

        assertNull(vm.state.picker)
        assertEquals(setOf(BLACKOUT.id, SINGLE_LINE.id), repository.state.value.activePatterns)
        assertEquals(listOf("a"), vm.state.bingo?.wins?.map { it.card.id })
    }

    @Test
    fun `card detail closes when the game is finished elsewhere`() = runTest {
        playing(calls = listOf(14))
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenCard("a"))

        repository.state.value = repository.state.value.copy(isFinished = true)

        assertNull(vm.state.cardDetail)
    }

    @Test
    fun `card detail does not open on a finished game`() = runTest {
        playing(calls = listOf(14))
        repository.state.value = repository.state.value.copy(isFinished = true)
        val vm = viewModel()

        vm.onEvent(PlayEvent.OpenCard("a"))

        assertNull(vm.state.cardDetail)
    }

    // Spec 013: Card detail

    // AC-9, AC-10, AC-11
    @Test
    fun `tapping a card opens card detail with its wins and back closes it`() = runTest {
        playing(SINGLE_LINE, X, calls = xCalls, wins = listOf(win(a, X, 7), win(a, SINGLE_LINE, 7)))
        val vm = viewModel()

        vm.onEvent(PlayEvent.OpenCard("a"))

        val detail = assertNotNull(vm.state.cardDetail)
        assertEquals("a", detail.card.id)
        assertEquals(1, detail.card.number)
        assertEquals(listOf(PatternName.BuiltIn(X), PatternName.BuiltIn(SINGLE_LINE)), detail.wins.map { it.patternName })
        assertEquals(listOf(CallUi(7, "B"), CallUi(7, "B")), detail.wins.map { it.call })
        assertTrue(detail.card.wonCells.isNotEmpty())
        assertFalse(vm.state.isBoardEnabled)
        assertFalse(vm.state.canFinish)

        vm.onEvent(PlayEvent.CloseCard)

        assertNull(vm.state.cardDetail)
        assertTrue(vm.state.isBoardEnabled)
    }

    @Test
    fun `a card with no win has an empty wins list`() = runTest {
        playing()
        val vm = viewModel()

        vm.onEvent(PlayEvent.OpenCard("b"))

        assertEquals("Blue 42", vm.state.cardDetail?.card?.label)
        assertTrue(assertNotNull(vm.state.cardDetail).wins.isEmpty())
    }

    @Test
    fun `a draft or unknown card does not open`() = runTest {
        playing()
        val vm = viewModel()

        vm.onEvent(PlayEvent.OpenCard("d"))
        assertNull(vm.state.cardDetail)
        vm.onEvent(PlayEvent.OpenCard("nope"))
        assertNull(vm.state.cardDetail)
    }

    @Test
    fun `a card does not open under the picker or the bingo dialog`() = runTest {
        playing(calls = listOf(16, 17, 18, 19))
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenPicker)
        vm.onEvent(PlayEvent.OpenCard("a"))
        assertNull(vm.state.cardDetail)

        vm.onEvent(PlayEvent.DismissPicker)
        vm.call(20)
        vm.onEvent(PlayEvent.OpenCard("a"))
        assertNull(vm.state.cardDetail)
    }

    // AC-12, AC-16: Card detail always shows the Card as stored.
    @Test
    fun `card detail follows an edited card`() = runTest {
        playing(calls = listOf(9))
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenCard("a"))

        repository.cards = listOf(testCard("a", *standardRows().also { it[0] = listOf(9, 16, 31, 46, 61) }, createdAt = 1), draft, b)

        val cell = assertNotNull(vm.state.cardDetail).card.cells[0]
        assertEquals(9, cell.number)
        assertTrue(cell.isMarked)
    }

    // AC-13: a win made by the edit is announced over Card detail.
    @Test
    fun `an edit that completes a pattern is announced with card detail open`() = runTest {
        playing(calls = listOf(2, 21, 36, 51, 66, 9))
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenCard("a"))

        repository.cards = listOf(testCard("a", *standardRows().also { it[0] = listOf(2, 21, 36, 51, 66) }, createdAt = 1), draft, b)

        assertEquals(listOf("a"), vm.state.bingo?.wins?.map { it.card.id })
        assertEquals(listOf(PatternName.BuiltIn(SINGLE_LINE)), vm.state.cardDetail?.wins?.map { it.patternName })
    }

    @Test
    fun `an edit that breaks a win removes it from card detail`() = runTest {
        playing(calls = a.row(0).toList(), wins = listOf(win(a, SINGLE_LINE, 61)))
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenCard("a"))

        repository.cards = listOf(testCard("a", *standardRows().also { it[0] = listOf(9, 16, 31, 46, 61) }, createdAt = 1), draft, b)

        assertTrue(assertNotNull(vm.state.cardDetail).wins.isEmpty())
        assertTrue(assertNotNull(vm.state.cardDetail).card.wonCells.isEmpty())
    }

    // AC-14
    @Test
    fun `delete asks then removes the card and closes card detail`() = runTest {
        playing(calls = a.row(0).toList(), wins = listOf(win(a, SINGLE_LINE, 61)))
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenCard("a"))

        vm.onEvent(PlayEvent.OpenDeleteCard)
        assertTrue(assertNotNull(vm.state.cardDetail).deletePromptOpen)
        assertEquals(listOf(a, draft, b), repository.state.value.cards)

        vm.onEvent(PlayEvent.ConfirmDeleteCard)

        assertNull(vm.state.cardDetail)
        assertEquals(listOf("b"), vm.state.cards.map { it.id })
        assertTrue(repository.state.value.wins.isEmpty())
    }

    @Test
    fun `cancelling delete keeps the card and card detail`() = runTest {
        playing()
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenCard("a"))
        vm.onEvent(PlayEvent.OpenDeleteCard)

        vm.onEvent(PlayEvent.CancelDeleteCard)

        assertFalse(assertNotNull(vm.state.cardDetail).deletePromptOpen)
        assertEquals(3, repository.state.value.cards.size)
    }

    @Test
    fun `a double confirm deletes once`() = runTest {
        playing()
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenCard("a"))
        vm.onEvent(PlayEvent.OpenDeleteCard)
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate

        vm.onEvent(PlayEvent.ConfirmDeleteCard)
        assertTrue(assertNotNull(vm.state.cardDetail).isDeleting)
        vm.onEvent(PlayEvent.ConfirmDeleteCard)
        gate.complete(Unit)

        assertEquals(1, repository.writeCount)
        assertNull(vm.state.cardDetail)
    }

    @Test
    fun `a failed delete keeps card detail and shows the error`() = runTest {
        playing()
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenCard("a"))
        vm.onEvent(PlayEvent.OpenDeleteCard)
        repository.failWrites = true

        vm.onEvent(PlayEvent.ConfirmDeleteCard)

        assertTrue(vm.state.saveFailed)
        val detail = assertNotNull(vm.state.cardDetail)
        assertFalse(detail.deletePromptOpen)
        assertFalse(detail.isDeleting)
    }

    // Edge case: deleting the only winner reopens the Pattern; another Card that completes it wins at once.
    @Test
    fun `deleting the only winner re-awards a card that completes the pattern`() = runTest {
        playing(calls = listOf(16, 17, 18, 19, 20), wins = listOf(win(a, SINGLE_LINE, 20)))
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenCard("a"))
        vm.onEvent(PlayEvent.OpenDeleteCard)

        vm.onEvent(PlayEvent.ConfirmDeleteCard)

        assertEquals(listOf(win(b, SINGLE_LINE, 20)), repository.state.value.wins)
        assertEquals(listOf("b"), vm.state.bingo?.wins?.map { it.card.id })
    }

    // AC-15 and edge case: the Card left the playable list elsewhere (deleted in the editor, or now a Draft).
    @Test
    fun `card detail closes when the card is deleted elsewhere`() = runTest {
        playing()
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenCard("a"))

        repository.cards = listOf(draft, b)

        assertNull(vm.state.cardDetail)
        assertTrue(vm.state.isBoardEnabled)
    }

    @Test
    fun `card detail closes when the card becomes a draft`() = runTest {
        playing()
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenCard("a"))

        repository.cards = listOf(testCard("a", *standardRows().also { it[0] = listOf(null, 16, 31, 46, 61) }, createdAt = 1), draft, b)

        assertNull(vm.state.cardDetail)
    }

    // Edge case: the only Card deleted leaves an empty row.
    @Test
    fun `deleting the last card leaves an empty row`() = runTest {
        repository.cards = listOf(a)
        playing()
        val vm = viewModel()
        vm.onEvent(PlayEvent.OpenCard("a"))
        vm.onEvent(PlayEvent.OpenDeleteCard)

        vm.onEvent(PlayEvent.ConfirmDeleteCard)

        assertNull(vm.state.cardDetail)
        assertTrue(vm.state.cards.isEmpty())
    }
}

/** Holds back the snapshot until [open] is true, like a slow first read. */
@OptIn(ExperimentalCoroutinesApi::class)
private class GatedPlayRepository(
    private val inner: FakePlayRepository,
    private val open: MutableStateFlow<Boolean>,
) : PlayRepository by inner {
    override fun observeSnapshot(gameId: GameId): Flow<PlaySnapshot> =
        open.filter { it }.take(1).flatMapLatest { inner.observeSnapshot(gameId) }
}
