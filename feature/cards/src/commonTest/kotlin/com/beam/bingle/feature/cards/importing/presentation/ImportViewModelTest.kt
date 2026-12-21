package com.beam.bingle.feature.cards.importing.presentation

import app.cash.turbine.test
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.core.testing.TestDispatcherProvider
import com.beam.bingle.feature.cards.domain.FakeCardRepository
import com.beam.bingle.feature.cards.domain.LuckyPatternNaming
import com.beam.bingle.feature.cards.domain.LuckySaveOutcome
import com.beam.bingle.feature.cards.importing.domain.CARD_A
import com.beam.bingle.feature.cards.importing.domain.CARD_B
import com.beam.bingle.feature.cards.importing.domain.CARD_C
import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.domain.ReadSourceUseCase
import com.beam.bingle.feature.cards.importing.domain.SaveImportUseCase
import com.beam.bingle.feature.cards.importing.domain.Sheet
import com.beam.bingle.feature.cards.importing.domain.TextPiece
import com.beam.bingle.feature.cards.importing.domain.UnreadableSourceException
import com.beam.bingle.feature.cards.importing.domain.fourCards
import com.beam.bingle.feature.cards.importing.platform.ImportSource
import com.beam.bingle.feature.cards.importing.platform.TextRecognizer
import com.beam.bingle.feature.cards.presentation.RegularPatternNames
import com.beam.bingle.feature.cards.testCard
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** Sample pdfs/002 card 0064902: the built-in lucky "=". */
private val EQUALS = arrayOf(". . . . .", "15 19 44 58 72", ". . F . .", "5 28 43 53 63", ". . . . .")

/** Rows 1 and 2 numbered: no lucky or regular Pattern has this shape, so moving it to lucky asks for a name. */
private val TWO_ROWS = arrayOf("1 16 31 46 61", "2 17 32 47 62", ". . F . .", ". . . . .", ". . . . .")

/** Pages of 1200×1800, white; [gate] holds page [gatedPage] (from 0) until completed; page [brokenPage] can't be read. */
private class FakeSource(
    override val pageCount: Int,
    private val gatedPage: Int = -1,
    private val gate: CompletableDeferred<Unit>? = null,
    private val brokenPage: Int = -1,
) : ImportSource {
    var closed = false

    override suspend fun page(index: Int): GrayImage {
        if (index == gatedPage) gate?.await()
        if (index == brokenPage) throw UnreadableSourceException("page ${index + 1} is damaged")
        return GrayImage(1200, 1800, ByteArray(1200 * 1800) { -1 })
    }

    override fun close() {
        closed = true
    }
}

/** Every read of every page gives [sheets] for its page, by page height order of calls: page N gets sheets[N - 1]. */
private class FakeRecognizer(private val sheets: List<List<TextPiece>>) : TextRecognizer {
    private var reads = 0

    override suspend fun read(image: GrayImage): List<TextPiece> = sheets.getOrElse(reads++ / 3) { emptyList() }
}

class ImportViewModelTest : MainDispatcherTest() {
    private val repository = FakeCardRepository(testCard("old-1"), testCard("old-2"), testCard("old-lucky", kind = CardKind.LUCKY_NUMBERS))
    private val dispatchers = TestDispatcherProvider(UnconfinedTestDispatcher())
    private val source = FakeSource(pageCount = 1)

    private fun viewModel(
        sheets: List<List<TextPiece>>,
        pages: ImportPages = ImportPages { source },
        recognizer: TextRecognizer = FakeRecognizer(sheets),
    ) = ImportViewModel(
        gameId = GameId("g1"),
        pages = pages,
        regularNames = RegularPatternNames(listOf("Single line", "Four corners", "X", "Blackout")),
        session = ImportSession(),
        readSource = ReadSourceUseCase(recognizer, dispatchers),
        saveImport = SaveImportUseCase(repository, FakeIdGenerator("c-"), FakeClock(Instant.fromEpochMilliseconds(1_000))),
        repository = repository,
        ids = FakeIdGenerator("p-"),
        dispatchers = dispatchers,
    )

    private fun sheetOf(vararg cards: Pair<Array<String>, String?>) = Sheet().apply {
        val places = listOf(150f to 500f, 800f to 500f, 150f to 1160f, 800f to 1160f)
        cards.forEachIndexed { i, (rows, serial) -> card(places[i].first, places[i].second, *rows, serial = serial) }
    }.pieces

    private val ImportViewModel.review: ImportUiState.Review get() = assertIs(uiState.value)

    // AC-10, AC-12, AC-14, AC-17, AC-25
    @Test
    fun `reading shows progress then reviews every card by kind with names and places`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val twoPages = FakeSource(pageCount = 2, gatedPage = 1, gate = gate)
        val other = CARD_A.copyOf().also { it[0] = "3 22 41 56 75" }
        val vm = viewModel(listOf(fourCards().pieces, sheetOf(other to null, EQUALS to "0064902")), ImportPages { twoPages })

        assertEquals(ImportUiState.Processing(page = 1, pageCount = 2, cardsFound = 4), vm.uiState.value)
        gate.complete(Unit)

        val review = vm.review
        assertEquals(ImportSummaryUi(regular = 5, lucky = 1, toCheck = 0, incomplete = 0), review.summary)
        assertEquals(listOf("0158077", "0158078", "0158079", null, null), review.regular.map { it.label })
        // Named after the Game's 2 Cards and 1 lucky Card (spec 014 AC-9).
        assertEquals(listOf(3, 4, 5, 6, 7), review.regular.map { it.number })
        assertEquals(listOf(1 to 1, 1 to 2, 1 to 3, 1 to 4, 2 to 1), review.regular.map { it.page to it.positionOnPage })
        val lucky = review.lucky.single()
        assertEquals(2, lucky.number)
        assertEquals("=", lucky.luckyPatternName)
        assertEquals(2 to 2, lucky.page to lucky.positionOnPage)
        assertTrue(twoPages.closed)
    }

    // AC-9
    @Test
    fun `a file that can't be opened says so and keeps nothing`() = runTest {
        val vm = viewModel(emptyList(), ImportPages { throw UnreadableSourceException("damaged") })

        assertEquals(ImportUiState.CantRead, vm.uiState.value)
        vm.effects.test {
            vm.onEvent(ImportEvent.Leave)
            assertEquals(ImportEffect.Close, awaitItem())
        }
    }

    // AC-9: a page that turns out damaged midway
    @Test
    fun `a page that can't be read midway says so and keeps nothing`() = runTest {
        val broken = FakeSource(pageCount = 2, brokenPage = 1)
        val vm = viewModel(listOf(fourCards().pieces, fourCards().pieces), ImportPages { broken })

        assertEquals(ImportUiState.CantRead, vm.uiState.value)
        assertTrue(broken.closed)
        assertTrue(vm.session.contents.value.cards.isEmpty())
    }

    // AC-9: whatever the platform's recognizer throws, the app doesn't crash
    @Test
    fun `a recognizer failure says it can't read`() = runTest {
        val failing = object : TextRecognizer {
            override suspend fun read(image: GrayImage): List<TextPiece> = throw IllegalStateException("model missing")
        }
        val vm = viewModel(emptyList(), recognizer = failing)

        assertEquals(ImportUiState.CantRead, vm.uiState.value)
        assertTrue(source.closed)
    }

    // Edge cases: the app was ended meanwhile, so the picked pages are gone
    @Test
    fun `pages no longer there say they can't be read`() = runTest {
        val vm = viewModel(emptyList(), ImportPages.Unavailable)

        assertEquals(ImportUiState.CantRead, vm.uiState.value)
    }

    // AC-13
    @Test
    fun `no card found says so`() = runTest {
        val vm = viewModel(listOf(emptyList()))

        assertEquals(ImportUiState.NoCards, vm.uiState.value)
        assertTrue(source.closed)
    }

    // AC-11, AC-41
    @Test
    fun `cancel stops reading closes the source and keeps nothing`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val held = FakeSource(pageCount = 2, gatedPage = 1, gate = gate)
        val vm = viewModel(listOf(fourCards().pieces, fourCards().pieces), ImportPages { held })

        vm.effects.test {
            vm.onEvent(ImportEvent.Cancel)
            assertEquals(ImportEffect.Close, awaitItem())
        }
        assertTrue(held.closed)
        assertTrue(vm.session.contents.value.cards.isEmpty())
        assertEquals(0, repository.saveCount)
    }

    // AC-11: back while reading goes back
    @Test
    fun `leaving while reading stops it and saves nothing`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val held = FakeSource(pageCount = 2, gatedPage = 1, gate = gate)
        val vm = viewModel(listOf(fourCards().pieces, fourCards().pieces), ImportPages { held })

        vm.effects.test {
            vm.onEvent(ImportEvent.Leave)
            assertEquals(ImportEffect.Close, awaitItem())
        }
        assertTrue(held.closed)
        assertEquals(0, repository.saveCount)
    }

    // AC-25a
    @Test
    fun `a card's region of its page is given to show beside it`() = runTest {
        val vm = viewModel(listOf(fourCards().pieces))

        val region = assertNotNull(vm.regionImage(vm.review.regular.first().key))

        assertTrue(region.width in 1..1200 && region.height in 1..1800)
        assertEquals(region.width * region.height, region.pixels.size)
    }

    // AC-32, AC-34
    @Test
    fun `removing cards updates the summary and with none left there is nothing to save`() = runTest {
        val vm = viewModel(listOf(sheetOf(CARD_A to null, EQUALS to null)))

        vm.onEvent(ImportEvent.Remove(vm.review.lucky.single().key))
        assertEquals(ImportSummaryUi(regular = 1, lucky = 0, toCheck = 0, incomplete = 0), vm.review.summary)
        vm.onEvent(ImportEvent.Remove(vm.review.regular.single().key))

        assertFalse(vm.review.canSaveAll)
    }

    // AC-26, AC-31 (Q17)
    @Test
    fun `a card with a cell that couldn't be read is flagged and is not moved to lucky`() = runTest {
        // "2O": print in I that is no number of its range.
        val smudged = CARD_A.copyOf().also { it[0] = "4 2O 41 56 75" }
        val vm = viewModel(listOf(sheetOf(smudged to null)))
        val card = vm.review.regular.single()

        assertEquals(ImportFlag.UNREADABLE, card.cells[1].readFlag)
        assertTrue(card.isIncomplete)
        vm.onEvent(ImportEvent.MoveToLucky(card.key))

        assertEquals(ImportDialog.FixUnreadable(count = 1), vm.review.dialog)
        assertTrue(vm.review.lucky.isEmpty())
    }

    // AC-31: no Pattern of the shape, so the user names the new one
    @Test
    fun `move to lucky asks for a name and the card uses the new pattern`() = runTest {
        val vm = viewModel(listOf(sheetOf(CARD_A to null, TWO_ROWS to null)))
        val key = vm.review.regular.last().key
        assertEquals(ImportFlag.MISSING, vm.review.regular.last().cells[10].readFlag)

        vm.onEvent(ImportEvent.MoveToLucky(key))
        assertEquals(ImportDialog.NameLuckyPattern(name = "", problem = null), vm.review.dialog)
        vm.onEvent(ImportEvent.PatternNameChanged("=")) // a lucky built-in's name
        vm.onEvent(ImportEvent.ConfirmPatternName)
        assertEquals(ImportDialog.NameLuckyPattern(name = "=", problem = PatternNameProblem.TAKEN), vm.review.dialog)
        vm.onEvent(ImportEvent.PatternNameChanged("Top"))
        vm.onEvent(ImportEvent.ConfirmPatternName)

        val lucky = vm.review.lucky.single()
        assertNull(vm.review.dialog)
        assertEquals(key, lucky.key)
        assertEquals("Top", lucky.luckyPatternName)
        assertEquals(listOf("Top"), vm.session.contents.value.pending.map { LuckyPatternNaming.textOf(it) })
    }

    // AC-31: cancelling the name leaves the Card regular
    @Test
    fun `keep reviewing at the name prompt leaves the card regular`() = runTest {
        val vm = viewModel(listOf(sheetOf(CARD_A to null, TWO_ROWS to null)))

        vm.onEvent(ImportEvent.MoveToLucky(vm.review.regular.last().key))
        vm.onEvent(ImportEvent.KeepReviewing)

        assertNull(vm.review.dialog)
        assertEquals(2, vm.review.regular.size)
        assertTrue(vm.session.contents.value.pending.isEmpty())
    }

    // AC-31a
    @Test
    fun `move to regular makes the lucky card regular with its blanks missing`() = runTest {
        val vm = viewModel(listOf(sheetOf(CARD_A to null, EQUALS to null)))

        vm.onEvent(ImportEvent.MoveToRegular(vm.review.lucky.single().key))

        val moved = vm.review.regular.last()
        assertTrue(vm.review.lucky.isEmpty())
        assertEquals(ImportFlag.MISSING, moved.cells[0].readFlag)
        assertTrue(moved.isIncomplete)
    }

    // AC-35, AC-39, AC-41
    @Test
    fun `save all adds every card and reports what was added`() = runTest {
        val vm = viewModel(listOf(sheetOf(CARD_A to null, EQUALS to null, TWO_ROWS to null)))

        vm.effects.test {
            vm.onEvent(ImportEvent.SaveAll)
            assertEquals(ImportEffect.Done(regular = 2, lucky = 1, incomplete = 1), awaitItem())
        }
        assertEquals(3 + 3, repository.cards.value.size)
        assertTrue(vm.session.contents.value.cards.isEmpty())
    }

    // AC-38
    @Test
    fun `duplicates are counted and can be skipped`() = runTest {
        val vm = viewModel(listOf(sheetOf(CARD_A to null, CARD_A to null, CARD_B to null)))

        vm.onEvent(ImportEvent.SaveAll)
        assertEquals(ImportDialog.Duplicates(count = 2), vm.review.dialog)
        assertEquals(0, repository.saveCount)
        vm.effects.test {
            vm.onEvent(ImportEvent.SkipDuplicates)
            assertEquals(ImportEffect.Done(regular = 2, lucky = 0, incomplete = 0), awaitItem())
        }
    }

    // AC-38: "Save anyway", then a new Pattern's name taken meanwhile: renamed, and saved again the same way
    @Test
    fun `save anyway keeps duplicates and a taken pattern name is asked again then saved`() = runTest {
        val vm = viewModel(listOf(sheetOf(CARD_A to null, CARD_A to null, TWO_ROWS to null)))
        vm.onEvent(ImportEvent.MoveToLucky(vm.review.regular.last().key))
        vm.onEvent(ImportEvent.PatternNameChanged("Top"))
        vm.onEvent(ImportEvent.ConfirmPatternName)
        // Another screen saves a lucky "Top", of another shape, while the review is open.
        repository.customPatterns.value = vm.session.contents.value.pending.map { it.copy(id = PatternId("elsewhere"), shapes = listOf(setOf(0))) }
        repository.luckyOutcomes.add(LuckySaveOutcome.NAME_TAKEN)

        vm.onEvent(ImportEvent.SaveAll)
        assertEquals(ImportDialog.Duplicates(count = 2), vm.review.dialog)
        vm.onEvent(ImportEvent.SaveAnyway)
        assertEquals(ImportDialog.NameLuckyPattern(name = "Top", problem = PatternNameProblem.TAKEN), vm.review.dialog)
        vm.effects.test {
            vm.onEvent(ImportEvent.PatternNameChanged("Upper"))
            vm.onEvent(ImportEvent.ConfirmPatternName)
            assertEquals(ImportEffect.Done(regular = 2, lucky = 1, incomplete = 0), awaitItem())
        }
        assertEquals(listOf("Upper"), repository.importedPatterns.map { LuckyPatternNaming.textOf(it) })
        assertEquals(3 + 3, repository.cards.value.size)
    }

    // AC-40
    @Test
    fun `a double tap on save all saves once`() = runTest {
        val vm = viewModel(listOf(sheetOf(CARD_A to null, CARD_C to null)))
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate

        vm.effects.test {
            vm.onEvent(ImportEvent.SaveAll)
            vm.onEvent(ImportEvent.SaveAll)
            gate.complete(Unit)
            assertEquals(ImportEffect.Done(regular = 2, lucky = 0, incomplete = 0), awaitItem())
            expectNoEvents()
        }
        assertEquals(1, repository.saveCount)
        assertEquals(3 + 2, repository.cards.value.size)
    }

    // AC-31, AC-40: nothing else changes while a move looks the library up
    @Test
    fun `while a move to lucky looks up patterns a second tap and save all are ignored`() = runTest {
        val vm = viewModel(listOf(sheetOf(CARD_A to null, TWO_ROWS to null)))
        val key = vm.review.regular.last().key
        val gate = CompletableDeferred<Unit>()
        repository.patternsGate = gate

        vm.onEvent(ImportEvent.MoveToLucky(key))
        vm.onEvent(ImportEvent.MoveToLucky(key))
        vm.onEvent(ImportEvent.SaveAll)
        vm.onEvent(ImportEvent.Remove(key))
        gate.complete(Unit)

        assertEquals(ImportDialog.NameLuckyPattern(name = "", problem = null), vm.review.dialog)
        assertEquals(2, vm.review.regular.size)
        assertEquals(0, repository.saveCount)
    }

    // AC-40
    @Test
    fun `a failed save keeps the review`() = runTest {
        val vm = viewModel(listOf(sheetOf(CARD_A to null, CARD_C to null)))
        val gate = CompletableDeferred<Unit>()
        repository.writeGate = gate
        repository.failWrites = true

        vm.onEvent(ImportEvent.SaveAll)
        vm.onEvent(ImportEvent.SaveAll)
        assertTrue(vm.review.isSaving)
        gate.complete(Unit)

        assertTrue(vm.review.saveFailed)
        assertFalse(vm.review.isSaving)
        assertEquals(2, vm.review.regular.size)
        vm.onEvent(ImportEvent.ErrorShown)
        assertFalse(vm.review.saveFailed)
    }

    // AC-33
    @Test
    fun `leaving the review asks before discarding and discard saves nothing`() = runTest {
        val vm = viewModel(listOf(sheetOf(CARD_A to null, CARD_C to null)))

        vm.onEvent(ImportEvent.Leave)
        assertEquals(ImportDialog.ConfirmDiscard(count = 2), vm.review.dialog)
        vm.effects.test {
            vm.onEvent(ImportEvent.Discard)
            assertEquals(ImportEffect.Close, awaitItem())
        }
        assertEquals(3, repository.cards.value.size)
        assertTrue(vm.session.contents.value.cards.isEmpty())
    }
}
