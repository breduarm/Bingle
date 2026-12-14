package com.beam.bingle.feature.patterns.di

import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.database.PatternDao
import com.beam.bingle.core.database.testing.FakePatternDao
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.patterns.presentation.BuiltInPatternNames
import com.beam.bingle.feature.patterns.presentation.PatternEditorViewModel
import com.beam.bingle.feature.patterns.presentation.PatternLibraryViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Clock

/** Resolves every binding from the real module, on both platforms (Koin's `verify()` is JVM-only). */
class PatternsModuleTest : MainDispatcherTest() {
    private val appGraph = module {
        single<PatternDao> { FakePatternDao() }
        single<IdGenerator> { FakeIdGenerator() }
        single<Clock> { FakeClock() }
    }

    @Test
    fun `resolves the library and both editor forms`() {
        val koin = koinApplication { modules(appGraph, patternsModule) }.koin
        val names = BuiltInPatternNames(listOf("Single line"))

        assertNotNull(koin.get<PatternLibraryViewModel>())
        assertTrue(koin.get<PatternEditorViewModel> { parametersOf(names) }.uiState.value.isNew)
        assertFalse(koin.get<PatternEditorViewModel> { parametersOf(names, PatternId("p")) }.uiState.value.isNew)
        koin.close()
    }
}
