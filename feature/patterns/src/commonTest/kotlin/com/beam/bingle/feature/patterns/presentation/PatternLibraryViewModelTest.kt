package com.beam.bingle.feature.patterns.presentation

import app.cash.turbine.test
import com.beam.bingle.core.database.testing.FakePatternDao
import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.patterns.LETTER_T
import com.beam.bingle.feature.patterns.data.DefaultPatternRepository
import com.beam.bingle.feature.patterns.domain.ObservePatternLibraryUseCase
import com.beam.bingle.feature.patterns.row
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PatternLibraryViewModelTest : MainDispatcherTest() {
    private val dao = FakePatternDao()
    private fun viewModel() = PatternLibraryViewModel(ObservePatternLibraryUseCase(DefaultPatternRepository(dao)))

    private suspend fun PatternLibraryViewModel.content(): PatternLibraryUiState.Content {
        var content: PatternLibraryUiState.Content? = null
        uiState.test {
            var item = awaitItem()
            while (item !is PatternLibraryUiState.Content) item = awaitItem()
            content = item
            cancelAndIgnoreRemainingEvents()
        }
        return checkNotNull(content)
    }

    @Test
    fun `built-ins first in fixed order then custom by name`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"), row("d", "diamond", shape = setOf(2, 6, 8, 12)))

        val content = viewModel().content()

        assertEquals(BuiltInPattern.entries.map { PatternName.BuiltIn(it) }, content.builtIns.map { it.name })
        assertEquals(listOf("d", "t"), content.custom.map { it.id })
        assertEquals(PatternRowUi("t", PatternName.Custom("Letter T"), LETTER_T.sorted(), 9, isBuiltIn = false), content.custom.last())
    }

    @Test
    fun `built-in rows are marked built-in with their preview`() = runTest {
        val corners = viewModel().content().builtIns[1]

        assertEquals(PatternRowUi("four_corners", PatternName.BuiltIn(BuiltInPattern.FOUR_CORNERS), listOf(0, 4, 20, 24), 4, isBuiltIn = true), corners)
    }

    @Test
    fun `no custom patterns is an empty custom section`() = runTest {
        assertTrue(viewModel().content().custom.isEmpty())
    }

    @Test
    fun `a new pattern appears in its sorted place`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"))
        val vm = viewModel()
        vm.uiState.test {
            var item = awaitItem()
            while (item !is PatternLibraryUiState.Content) item = awaitItem()
            dao.rows.value = dao.rows.value + row("a", "Arrow", shape = setOf(1))
            assertEquals(listOf("a", "t"), (awaitItem() as PatternLibraryUiState.Content).custom.map { it.id })
        }
    }

    @Test
    fun `a read failure is error`() = runTest {
        dao.failure = IllegalStateException("disk")

        viewModel().uiState.test {
            var item = awaitItem()
            while (item == PatternLibraryUiState.Loading) item = awaitItem()
            assertEquals(PatternLibraryUiState.Error, item)
        }
    }

    // Spec 014 AC-30
    @Test
    fun `lucky patterns have their own section after the custom ones`() = runTest {
        dao.rows.value = listOf(row("t", "Letter T"), row("z", "zig", shape = setOf(1, 2), isLucky = true), row("a", "Arc", shape = setOf(3), isLucky = true))

        val content = viewModel().content()

        assertEquals(listOf("t"), content.custom.map { it.id })
        assertEquals(LuckyBuiltInPattern.entries.map { it.pattern.id.value }, content.luckyBuiltIns.map { it.id })
        assertTrue(content.luckyBuiltIns.all { it.isBuiltIn && it.isLucky })
        assertEquals(PatternName.Custom("+"), content.luckyBuiltIns.last().name)
        assertEquals(listOf("a", "z"), content.lucky.map { it.id })
        assertTrue(content.lucky.none { it.isBuiltIn })
        assertTrue(content.custom.none { it.isLucky })
    }
}

