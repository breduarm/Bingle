package com.beam.bingle.feature.cards.domain

import com.beam.bingle.core.common.AppError
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.CardRules
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.feature.cards.standardLayout
import com.beam.bingle.feature.cards.testCard
import com.beam.bingle.feature.cards.with
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

class SaveCardUseCaseTest {
    private val game = GameId("g1")
    private val clock = FakeClock(Instant.fromEpochMilliseconds(1_000))

    private fun useCase(repository: FakeCardRepository) = SaveCardUseCase(repository, FakeIdGenerator(), clock)

    private suspend fun SaveCardUseCase.save(
        layout: CardLayout,
        existing: CardId? = null,
        label: String = "",
        asDraft: Boolean = false,
        allowDuplicate: Boolean = false,
    ) = this(game, existing, layout, label, asDraft, allowDuplicate)

    @Test
    fun `saves a new valid card with a new id and trimmed label and now as createdAt`() = runTest {
        val repository = FakeCardRepository()

        val result = useCase(repository).save(standardLayout(), label = "  Blue ")

        assertEquals(SaveCardResult.Saved(CardId("id-1")), result)
        val saved = repository.cards.value.single()
        assertEquals("Blue", saved.label)
        assertEquals(clock.current, saved.createdAt)
        assertEquals(standardLayout(), saved.layout)
    }

    @Test
    fun `an invalid card is not saved unless as a draft`() = runTest {
        val repository = FakeCardRepository()

        val result = useCase(repository).save(CardLayout.blank())

        assertIs<SaveCardResult.Invalid>(result)
        assertTrue(repository.cards.value.isEmpty())
    }

    @Test
    fun `an invalid card is saved as a draft when asked`() = runTest {
        val repository = FakeCardRepository()

        val result = useCase(repository).save(CardLayout.blank(), asDraft = true)

        assertIs<SaveCardResult.Saved>(result)
        assertTrue(repository.cards.value.single().isDraft)
    }

    @Test
    fun `a label over 20 characters is not saved`() = runTest {
        val repository = FakeCardRepository()

        assertEquals(SaveCardResult.InvalidLabel, useCase(repository).save(standardLayout(), label = "a".repeat(21)))
        assertEquals(SaveCardResult.InvalidLabel, useCase(repository).save(CardLayout.blank(), label = "a".repeat(21), asDraft = true))
        assertTrue(repository.cards.value.isEmpty())
    }

    @Test
    fun `identical card in the same game is a duplicate`() = runTest {
        val repository = FakeCardRepository(testCard("a"))

        val result = useCase(repository).save(standardLayout())

        assertEquals(SaveCardResult.DuplicateCard, result)
        assertEquals(1, repository.cards.value.size)
    }

    @Test
    fun `save anyway saves a duplicate`() = runTest {
        val repository = FakeCardRepository(testCard("a"))

        assertIs<SaveCardResult.Saved>(useCase(repository).save(standardLayout(), allowDuplicate = true))
        assertEquals(2, repository.cards.value.size)
    }

    @Test
    fun `same numbers in other cells is not a duplicate`() = runTest {
        val swapped = standardLayout().with(0, Cell.Number(3)).with(5, Cell.Number(14))
        val repository = FakeCardRepository(testCard("a"))

        assertIs<SaveCardResult.Saved>(useCase(repository).save(swapped))
    }

    @Test
    fun `another game's card is not a duplicate`() = runTest {
        val repository = FakeCardRepository(testCard("a", game = "g2"))

        assertIs<SaveCardResult.Saved>(useCase(repository).save(standardLayout()))
    }

    @Test
    fun `the card itself is not a duplicate`() = runTest {
        val repository = FakeCardRepository(testCard("a"))

        assertEquals(SaveCardResult.Saved(CardId("a")), useCase(repository).save(standardLayout(), existing = CardId("a")))
    }

    @Test
    fun `a draft is never checked for duplicates`() = runTest {
        // Spec 008: a Draft is a Card with a flagged Cell or no number; an empty Cell alone no longer makes one.
        val draft = standardLayout().with(0, Cell.Number(99))
        val repository = FakeCardRepository(testCard("a", layout = draft))

        assertIs<SaveCardResult.Saved>(useCase(repository).save(draft, asDraft = true))
    }

    @Test
    fun `editing updates the same card and keeps createdAt`() = runTest {
        val repository = FakeCardRepository(testCard("a", createdAt = 5, label = "Old"))
        val edited = standardLayout().with(0, Cell.Number(15))

        val result = useCase(repository).save(edited, existing = CardId("a"), label = "New")

        assertEquals(SaveCardResult.Saved(CardId("a")), result)
        val saved = repository.cards.value.single()
        assertEquals(edited, saved.layout)
        assertEquals("New", saved.label)
        assertEquals(Instant.fromEpochMilliseconds(5), saved.createdAt)
    }

    // Spec 014 AC-8: the kind never changes once saved.
    @Test
    fun `editing keeps the card's kind`() = runTest {
        val repository = FakeCardRepository(testCard("a", kind = CardKind.LUCKY_NUMBERS))

        useCase(repository).save(standardLayout().with(0, Cell.Number(15)), existing = CardId("a"))

        assertEquals(CardKind.LUCKY_NUMBERS, repository.cards.value.single().kind)
    }

    @Test
    fun `completing a draft updates it and keeps createdAt`() = runTest {
        val repository = FakeCardRepository(testCard("d", layout = standardLayout().with(0, Cell.Empty), createdAt = 5))

        val result = useCase(repository).save(standardLayout(), existing = CardId("d"))

        assertEquals(SaveCardResult.Saved(CardId("d")), result)
        val saved = repository.cards.value.single()
        assertFalse(saved.isDraft)
        assertEquals(Instant.fromEpochMilliseconds(5), saved.createdAt)
    }

    @Test
    fun `a valid card saved invalid as draft keeps its place`() = runTest {
        val repository = FakeCardRepository(testCard("first", createdAt = 1), testCard("second", layout = standardLayout().with(1, Cell.Number(30)), createdAt = 2))

        useCase(repository).save(CardLayout.blank(), existing = CardId("first"), asDraft = true)

        val first = repository.cards.value.single { it.id == CardId("first") }
        assertTrue(first.isDraft)
        assertEquals(Instant.fromEpochMilliseconds(1), first.createdAt)
    }

    @Test
    fun `a valid layout saved as draft is still checked for duplicates`() = runTest {
        val repository = FakeCardRepository(testCard("a"))

        assertEquals(SaveCardResult.DuplicateCard, useCase(repository).save(standardLayout(), asDraft = true))
        assertEquals(1, repository.cards.value.size)
    }

    @Test
    fun `editing a card that was deleted saves nothing`() = runTest {
        val repository = FakeCardRepository()

        assertEquals(SaveCardResult.CardNotFound, useCase(repository).save(standardLayout(), existing = CardId("gone")))
        assertTrue(repository.cards.value.isEmpty())
    }

    @Test
    fun `editing never moves a card to another game`() = runTest {
        val repository = FakeCardRepository(testCard("a", game = "g2"))

        assertEquals(SaveCardResult.CardNotFound, useCase(repository).save(standardLayout(), existing = CardId("a")))
        assertEquals("g2", repository.cards.value.single().gameId.value)
    }

    @Test
    fun `a failure reading the game's cards saves nothing`() = runTest {
        val repository = FakeCardRepository().apply { failReads = true }

        assertEquals(SaveCardResult.Failed(AppError.Storage), useCase(repository).save(standardLayout()))
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun `a failure reading the edited card saves nothing`() = runTest {
        val repository = FakeCardRepository(testCard("d", layout = CardLayout.blank())).apply { failReads = true }

        assertEquals(SaveCardResult.Failed(AppError.Storage), useCase(repository).save(CardLayout.blank(), existing = CardId("d"), asDraft = true))
        assertEquals(0, repository.saveCount)
    }

    @Test
    fun `a storage failure is reported`() = runTest {
        val repository = FakeCardRepository().apply { failWrites = true }

        assertEquals(SaveCardResult.Failed(AppError.Storage), useCase(repository).save(standardLayout()))
    }

    // Spec 008 AC-11 to AC-17: empty Cells are saved as FREE.

    @Test
    fun `empty cells are saved as free`() = runTest {
        val repository = FakeCardRepository()
        val typed = CardLayout.blank().with(0, Cell.Number(7)).with(24, Cell.Number(70))

        val result = useCase(repository).save(typed)

        assertIs<SaveCardResult.Saved>(result)
        val saved = repository.cards.value.single()
        assertEquals(CardRules.withEmptyAsFree(typed), saved.layout)
        assertFalse(saved.isDraft)
        assertEquals(CardKind.REGULAR, saved.kind) // spec 014 AC-8: the layout never makes it lucky
    }

    @Test
    fun `a full card with the center left empty is saved with the center free`() = runTest {
        val repository = FakeCardRepository()

        useCase(repository).save(standardLayout().with(CardLayout.CENTER, Cell.Empty))

        assertEquals(standardLayout(), repository.cards.value.single().layout)
    }

    @Test
    fun `a flagged cell still blocks save with empty cells around it`() = runTest {
        val repository = FakeCardRepository()

        val result = useCase(repository).save(CardLayout.blank().with(0, Cell.Number(99)))

        assertIs<SaveCardResult.Invalid>(result)
        assertTrue(repository.cards.value.isEmpty())
    }

    @Test
    fun `a draft keeps its empty cells as typed`() = runTest {
        val repository = FakeCardRepository()
        val typed = CardLayout.blank().with(0, Cell.Number(99))

        useCase(repository).save(typed, asDraft = true)

        val saved = repository.cards.value.single()
        assertEquals(typed, saved.layout)
        assertTrue(saved.isDraft)
    }

    @Test
    fun `a card with only empty cells missing is a card even when kept as a draft`() = runTest {
        val repository = FakeCardRepository()
        val typed = standardLayout().with(0, Cell.Empty)

        useCase(repository).save(typed, asDraft = true)

        val saved = repository.cards.value.single()
        assertFalse(saved.isDraft)
        assertEquals(CardRules.withEmptyAsFree(typed), saved.layout)
    }

    @Test
    fun `duplicates are judged on the saved layout`() = runTest {
        val typed = standardLayout().with(0, Cell.Empty)
        val repository = FakeCardRepository(testCard("a", layout = CardRules.withEmptyAsFree(typed)))

        assertEquals(SaveCardResult.DuplicateCard, useCase(repository).save(typed))
    }

    @Test
    fun `an old draft with only empty cells becomes a card when saved`() = runTest {
        val old = standardLayout().with(0, Cell.Empty).with(1, Cell.Empty)
        val repository = FakeCardRepository(testCard("d", layout = old, createdAt = 5))
        assertTrue(repository.cards.value.single().isDraft)

        val result = useCase(repository).save(old, existing = CardId("d"))

        assertEquals(SaveCardResult.Saved(CardId("d")), result)
        assertFalse(repository.cards.value.single().isDraft)
    }

    // Spec 014: lucky Cards and their Patterns.

    private val regularNames = listOf("Single line", "Four corners", "X", "Blackout")
    private val plus = LuckyBuiltInPattern.PLUS.pattern
    private val pair = setOf(0, 1)

    /** A lucky layout: a number in each Cell of [shape], every other Cell empty (saved as FREE). */
    private fun luckyLayout(shape: Set<Int>): CardLayout = CardLayout(
        List(CardLayout.CELL_COUNT) { i -> if (i in shape) Cell.Number(Column.of(i).range.first + i / 5) else Cell.Empty },
    )

    private suspend fun SaveCardUseCase.saveLucky(
        layout: CardLayout,
        existing: CardId? = null,
        patternName: String? = null,
        asDraft: Boolean = false,
        allowDuplicate: Boolean = false,
    ) = this(game, existing, layout, "", asDraft, allowDuplicate, CardKind.LUCKY_NUMBERS, patternName, regularNames)

    @Test
    fun `a new card takes the kind it is added with`() = runTest {
        val repository = FakeCardRepository()

        useCase(repository).saveLucky(luckyLayout(plus.preview))

        assertEquals(CardKind.LUCKY_NUMBERS, repository.cards.value.single().kind)
    }

    @Test
    fun `a lucky card of a built-in shape uses the built-in and makes no pattern`() = runTest {
        val repository = FakeCardRepository()

        assertIs<SaveCardResult.Saved>(useCase(repository).saveLucky(luckyLayout(plus.preview)))

        assertEquals(emptyList(), repository.customPatterns.value)
    }

    @Test
    fun `a lucky card of a saved lucky shape uses it`() = runTest {
        val repository = FakeCardRepository()
        repository.customPatterns.value = listOf(WinPattern(PatternId("p"), PatternName.Custom("Pair"), listOf(pair), PatternKind.LUCKY))

        assertIs<SaveCardResult.Saved>(useCase(repository).saveLucky(luckyLayout(pair)))

        assertEquals(1, repository.customPatterns.value.size)
    }

    @Test
    fun `a new shape that no regular pattern names asks for a name`() = runTest {
        val repository = FakeCardRepository()

        assertEquals(SaveCardResult.NeedsPatternName(pair), useCase(repository).saveLucky(luckyLayout(pair)))
        assertTrue(repository.cards.value.isEmpty())
    }

    @Test
    fun `a named new shape saves the card and its lucky pattern`() = runTest {
        val repository = FakeCardRepository()

        assertIs<SaveCardResult.Saved>(useCase(repository).saveLucky(luckyLayout(pair), patternName = "  Pair "))

        val pattern = repository.customPatterns.value.single()
        assertEquals(PatternName.Custom("Pair"), pattern.name)
        assertEquals(listOf(pair), pattern.shapes)
        assertEquals(PatternKind.LUCKY, pattern.kind)
    }

    @Test
    fun `a new shape of a regular pattern takes its name`() = runTest {
        val repository = FakeCardRepository()
        val x = BuiltInPattern.X.pattern.preview
        val tee = setOf(0, 1, 2, 3, 4, 7)
        repository.customPatterns.value = listOf(WinPattern(PatternId("t"), PatternName.Custom("Letter T"), listOf(tee)))

        useCase(repository).saveLucky(luckyLayout(x))
        useCase(repository).saveLucky(luckyLayout(tee))

        val made = repository.customPatterns.value.filter { it.kind == PatternKind.LUCKY }
        assertEquals(listOf(PatternName.Custom("X"), PatternName.Custom("Letter T")), made.map { it.name })
    }

    // Spec 014 edge cases: the FREE center of a lucky Card is not one of its Cells, but the regular shape's name still applies.
    @Test
    fun `a lucky shape that leaves out the free center takes the regular name`() = runTest {
        val repository = FakeCardRepository()
        val blackout = BuiltInPattern.BLACKOUT.pattern.preview - CardLayout.CENTER
        val x = BuiltInPattern.X.pattern.preview - CardLayout.CENTER

        useCase(repository).saveLucky(luckyLayout(blackout))
        useCase(repository).saveLucky(luckyLayout(x))

        assertEquals(listOf(PatternName.Custom("Blackout"), PatternName.Custom("X")), repository.customPatterns.value.map { it.name })
    }

    // AC-12, AC-13: an edit into a new shape names it as a new Card would.
    @Test
    fun `editing a lucky card into a regular shape takes its name`() = runTest {
        val first = testCard("a", layout = CardRules.withEmptyAsFree(luckyLayout(plus.preview)), kind = CardKind.LUCKY_NUMBERS)
        val repository = FakeCardRepository(first)
        val x = BuiltInPattern.X.pattern.preview - CardLayout.CENTER

        assertIs<SaveCardResult.Saved>(useCase(repository).saveLucky(luckyLayout(x), existing = CardId("a")))

        assertEquals(PatternName.Custom("X"), repository.customPatterns.value.single().name)
    }

    // Another screen made a lucky Pattern of this shape meanwhile: the Card uses it.
    @Test
    fun `a shape taken while saving is saved again with that pattern`() = runTest {
        val repository = FakeCardRepository()
        repository.luckyOutcomes += LuckySaveOutcome.SHAPE_TAKEN
        repository.onShapeTaken = {
            repository.customPatterns.value = listOf(WinPattern(PatternId("p"), PatternName.Custom("Pair"), listOf(pair), PatternKind.LUCKY))
        }

        assertIs<SaveCardResult.Saved>(useCase(repository).saveLucky(luckyLayout(pair), patternName = "Twins"))

        assertEquals(listOf("Pair"), repository.customPatterns.value.map { (it.name as PatternName.Custom).text })
        assertEquals(1, repository.cards.value.size)
    }

    @Test
    fun `a name taken among lucky patterns is refused but a regular name is not`() = runTest {
        val repository = FakeCardRepository()
        repository.customPatterns.value = listOf(
            WinPattern(PatternId("p"), PatternName.Custom("Pair"), listOf(setOf(5, 6)), PatternKind.LUCKY),
            WinPattern(PatternId("r"), PatternName.Custom("Corner"), listOf(setOf(4))),
        )

        assertEquals(SaveCardResult.InvalidPatternName(PatternNameProblem.TAKEN), useCase(repository).saveLucky(luckyLayout(pair), patternName = "pair"))
        assertEquals(SaveCardResult.InvalidPatternName(PatternNameProblem.TAKEN), useCase(repository).saveLucky(luckyLayout(pair), patternName = "+"))
        assertEquals(SaveCardResult.InvalidPatternName(PatternNameProblem.EMPTY), useCase(repository).saveLucky(luckyLayout(pair), patternName = " "))
        assertIs<SaveCardResult.Saved>(useCase(repository).saveLucky(luckyLayout(pair), patternName = "Corner"))
    }

    @Test
    fun `an automatic name already taken among lucky patterns asks for a name`() = runTest {
        val repository = FakeCardRepository()
        repository.customPatterns.value = listOf(WinPattern(PatternId("p"), PatternName.Custom("X"), listOf(pair), PatternKind.LUCKY))

        val x = BuiltInPattern.X.pattern.preview
        assertEquals(SaveCardResult.NeedsPatternName(x), useCase(repository).saveLucky(luckyLayout(x)))
    }

    @Test
    fun `storage refusing the name reports it`() = runTest {
        val repository = FakeCardRepository()
        repository.luckyOutcomes += LuckySaveOutcome.NAME_TAKEN

        assertEquals(SaveCardResult.InvalidPatternName(PatternNameProblem.TAKEN), useCase(repository).saveLucky(luckyLayout(pair), patternName = "Pair"))
    }

    @Test
    fun `a lucky draft brings no pattern`() = runTest {
        val repository = FakeCardRepository()
        val draft = luckyLayout(pair).with(0, Cell.Number(99))

        assertIs<SaveCardResult.Saved>(useCase(repository).saveLucky(draft, asDraft = true))

        assertTrue(repository.cards.value.single().isDraft)
        assertEquals(emptyList(), repository.customPatterns.value)
    }

    @Test
    fun `before setup is done nothing is activated`() = runTest {
        val repository = FakeCardRepository()

        useCase(repository).saveLucky(luckyLayout(plus.preview))

        assertEquals(emptyMap(), repository.active.value)
    }

    @Test
    fun `after setup a shape new to the game is activated`() = runTest {
        val repository = FakeCardRepository()
        repository.active.value = mapOf(game to setOf(BuiltInPattern.X.id))

        useCase(repository).saveLucky(luckyLayout(plus.preview))

        assertEquals(setOf(BuiltInPattern.X.id, plus.id), repository.active.value[game])
    }

    @Test
    fun `a shape the game already has stays as the user left it`() = runTest {
        // The user unticked "+" (AC-17); a second "+" Card, or an edit of the first, doesn't tick it again.
        val first = testCard("a", layout = CardRules.withEmptyAsFree(luckyLayout(plus.preview)), kind = CardKind.LUCKY_NUMBERS)
        val repository = FakeCardRepository(first)
        repository.active.value = mapOf(game to setOf(BuiltInPattern.X.id))

        useCase(repository).saveLucky(luckyLayout(plus.preview).with(2, Cell.Number(32)), allowDuplicate = true)
        useCase(repository).saveLucky(luckyLayout(plus.preview), existing = CardId("a"))

        assertEquals(setOf(BuiltInPattern.X.id), repository.active.value[game])
    }

    @Test
    fun `the duplicate warning compares cards of the same kind only`() = runTest {
        val layout = CardRules.withEmptyAsFree(luckyLayout(plus.preview))
        val repository = FakeCardRepository(testCard("regular", layout = layout))

        assertIs<SaveCardResult.Saved>(useCase(repository).saveLucky(luckyLayout(plus.preview)))
        assertEquals(SaveCardResult.DuplicateCard, useCase(repository).saveLucky(luckyLayout(plus.preview)))
    }
}
