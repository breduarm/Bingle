package com.beam.bingle.feature.cards.di

import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.database.CardDao
import com.beam.bingle.core.database.PatternDao
import com.beam.bingle.core.database.PlayDao
import com.beam.bingle.core.database.testing.FakePatternDao
import com.beam.bingle.core.database.testing.FakePlayDao
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.core.testing.TestDispatcherProvider
import com.beam.bingle.feature.cards.data.FakeCardDao
import com.beam.bingle.feature.cards.domain.DeleteCardUseCase
import com.beam.bingle.feature.cards.domain.LoadCardUseCase
import com.beam.bingle.feature.cards.domain.ObserveCardsUseCase
import com.beam.bingle.feature.cards.domain.SaveCardUseCase
import com.beam.bingle.feature.cards.importing.domain.GrayImage
import com.beam.bingle.feature.cards.importing.domain.TextPiece
import com.beam.bingle.feature.cards.importing.domain.UnreadableSourceException
import com.beam.bingle.feature.cards.importing.platform.TextRecognizer
import com.beam.bingle.feature.cards.importing.presentation.ImportPages
import com.beam.bingle.feature.cards.importing.presentation.ImportUiState
import com.beam.bingle.feature.cards.importing.presentation.ImportViewModel
import com.beam.bingle.feature.cards.presentation.CardEditorViewModel
import com.beam.bingle.feature.cards.presentation.CardListViewModel
import com.beam.bingle.feature.cards.presentation.RegularPatternNames
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Clock

/** Resolves every binding from the real module, on both platforms (Koin's `verify()` is JVM-only). */
class CardsModuleTest : MainDispatcherTest() {
    private val appGraph = module {
        single<CardDao> { FakeCardDao() }
        single<PatternDao> { FakePatternDao() }
        single<PlayDao> { FakePlayDao() }
        single<IdGenerator> { FakeIdGenerator() }
        single<Clock> { FakeClock() }
        single<DispatcherProvider> { TestDispatcherProvider(UnconfinedTestDispatcher()) }
    }

    /** No platform recognizer on the host: one that reads nothing. */
    private val noRecognizer = module {
        single<TextRecognizer> {
            object : TextRecognizer {
                override suspend fun read(image: GrayImage): List<TextPiece> = emptyList()
            }
        }
    }

    @Test
    fun `resolves every cards use case`() {
        val koin = koinApplication { modules(appGraph, cardsModule) }.koin

        assertNotNull(koin.get<ObserveCardsUseCase>())
        assertNotNull(koin.get<LoadCardUseCase>())
        assertNotNull(koin.get<SaveCardUseCase>())
        assertNotNull(koin.get<DeleteCardUseCase>())
        koin.close()
    }

    @Test
    fun `resolves the card list and both editor modes`() {
        val koin = koinApplication { modules(appGraph, cardsModule) }.koin

        assertNotNull(koin.get<CardListViewModel> { parametersOf(GameId("g1")) })
        assertTrue(koin.get<CardEditorViewModel> { parametersOf(GameId("g1")) }.uiState.value.isNew)
        assertFalse(koin.get<CardEditorViewModel> { parametersOf(GameId("g1"), CardId("c1")) }.uiState.value.isNew)
        koin.close()
    }

    // Spec 006: the import and the editor of one of its Cards
    @Test
    fun `resolves an import and the editor in import mode`() {
        val koin = koinApplication { modules(appGraph, cardsModule, noRecognizer) }.koin
        val pages = ImportPages { throw UnreadableSourceException("none") }

        val import = koin.get<ImportViewModel> { parametersOf(GameId("g1"), pages, RegularPatternNames(emptyList())) }
        val editor = koin.get<CardEditorViewModel> { parametersOf(GameId("g1"), import.session, 1, RegularPatternNames(emptyList())) }

        assertEquals(ImportUiState.CantRead, import.uiState.value)
        assertTrue(editor.uiState.value.isImport)
        koin.close()
    }
}
