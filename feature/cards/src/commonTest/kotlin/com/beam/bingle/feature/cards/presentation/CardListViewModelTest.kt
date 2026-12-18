package com.beam.bingle.feature.cards.presentation

import app.cash.turbine.test
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.cards.domain.FakeCardRepository
import com.beam.bingle.feature.cards.domain.ObserveCardsUseCase
import com.beam.bingle.feature.cards.standardLayout
import com.beam.bingle.feature.cards.testCard
import com.beam.bingle.feature.cards.with
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class CardListViewModelTest : MainDispatcherTest() {
    private val repository = FakeCardRepository()
    private fun viewModel(game: String = "g1", kind: CardKind = CardKind.REGULAR) =
        CardListViewModel(GameId(game), kind, ObserveCardsUseCase(repository))

    private val luckyLayout = standardLayout().with(0, Cell.Free) // 23 numbers and the FREE center
    private val draftLayout = standardLayout().with(0, Cell.Empty)

    // AC-2
    @Test
    fun `emits Empty for a game with no cards`() = runTest {
        repository.cards.value = listOf(testCard("other", game = "g2"))

        viewModel().uiState.test {
            assertEquals(CardListUiState.Empty, expectMostRecentItem())
        }
    }

    // AC-4
    @Test
    fun `lists only this game's cards oldest first`() = runTest {
        repository.cards.value = listOf(
            testCard("newer", createdAt = 20),
            testCard("other", game = "g2", createdAt = 10),
            testCard("older", createdAt = 10),
        )

        viewModel().uiState.test {
            val rows = (expectMostRecentItem() as CardListUiState.Content).rows
            assertEquals(listOf("older", "newer"), rows.map { it.id })
        }
    }

    // AC-5
    @Test
    fun `rows show the label or their position number`() = runTest {
        repository.cards.value = listOf(
            testCard("a", createdAt = 1),
            testCard("b", createdAt = 2, label = "Blue 0042"),
            testCard("c", createdAt = 3),
        )

        viewModel().uiState.test {
            val rows = (expectMostRecentItem() as CardListUiState.Content).rows
            assertEquals(listOf(1, 2, 3), rows.map { it.number })
            assertEquals(listOf(null, "Blue 0042", null), rows.map { it.label })
        }
    }

    @Test
    fun `numbers follow position after a delete`() = runTest {
        repository.cards.value = listOf(testCard("a", createdAt = 1), testCard("b", createdAt = 2))

        viewModel().uiState.test {
            expectMostRecentItem()
            repository.cards.value = listOf(testCard("b", createdAt = 2))

            val rows = (awaitItem() as CardListUiState.Content).rows
            assertEquals(listOf(CardRow("b", label = null, number = 1, isDraft = false, isLuckyNumbers = false)), rows)
        }
    }

    // AC-6, AC-7; spec 014 AC-3, AC-9
    @Test
    fun `each list shows its own kind numbered among its own kind`() = runTest {
        repository.cards.value = listOf(
            testCard("standard", createdAt = 1),
            // Spec 014 AC-8: a lucky-looking layout added as a regular Card stays regular.
            testCard("luckyLooking", createdAt = 2, layout = luckyLayout),
            testCard("lucky", createdAt = 3, layout = luckyLayout, kind = CardKind.LUCKY_NUMBERS),
            testCard("draft", createdAt = 4, layout = draftLayout),
            // A lucky Draft carries both the badge and the tag.
            testCard("luckyDraft", createdAt = 5, layout = draftLayout, kind = CardKind.LUCKY_NUMBERS),
        )

        viewModel().uiState.test {
            val rows = (expectMostRecentItem() as CardListUiState.Content).rows
            assertEquals(listOf("standard", "luckyLooking", "draft"), rows.map { it.id })
            assertEquals(listOf(1, 2, 3), rows.map { it.number })
            assertEquals(listOf(false, false, true), rows.map { it.isDraft })
            assertEquals(listOf(false, false, false), rows.map { it.isLuckyNumbers })
            assertEquals(listOf(emptySet<Int>(), emptySet(), emptySet()), rows.map { it.shape })
        }
        viewModel(kind = CardKind.LUCKY_NUMBERS).uiState.test {
            val rows = (expectMostRecentItem() as CardListUiState.Content).rows
            assertEquals(listOf("lucky", "luckyDraft"), rows.map { it.id })
            assertEquals(listOf(1, 2), rows.map { it.number })
            assertEquals(listOf(false, true), rows.map { it.isDraft })
            assertEquals(listOf(true, true), rows.map { it.isLuckyNumbers })
            // The lucky list shows each Card's shape: its numbered Cells.
            assertEquals((0 until 25).toSet() - setOf(0, 12), rows.first().shape)
        }
    }

    // Spec 014 AC-3, AC-4
    @Test
    fun `a lucky list with only regular cards is empty`() = runTest {
        repository.cards.value = listOf(testCard("standard"))

        viewModel(kind = CardKind.LUCKY_NUMBERS).uiState.test {
            assertEquals(CardListUiState.Empty, expectMostRecentItem())
        }
    }

    // AC-4, AC-38
    @Test
    fun `editing or completing a draft keeps its place`() = runTest {
        repository.cards.value = listOf(
            testCard("a", createdAt = 1, layout = draftLayout),
            testCard("b", createdAt = 2),
        )

        viewModel().uiState.test {
            expectMostRecentItem()
            repository.cards.value = listOf(testCard("b", createdAt = 2), testCard("a", createdAt = 1))

            val rows = (awaitItem() as CardListUiState.Content).rows
            assertEquals(listOf("a", "b"), rows.map { it.id })
            assertEquals(false, rows.first().isDraft)
        }
    }

    @Test
    fun `shows error when cards cannot be read`() = runTest {
        repository.observeFailure = IllegalStateException("database unreadable")

        viewModel().uiState.test {
            assertEquals(CardListUiState.Error, expectMostRecentItem())
        }
    }

    @Test
    fun `updates when a card is saved`() = runTest {
        viewModel().uiState.test {
            assertEquals(CardListUiState.Empty, expectMostRecentItem())

            repository.cards.value = listOf(testCard("new"))

            assertEquals(1, (awaitItem() as CardListUiState.Content).rows.size)
        }
    }
}
