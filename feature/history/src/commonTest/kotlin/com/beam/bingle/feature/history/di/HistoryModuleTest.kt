package com.beam.bingle.feature.history.di

import com.beam.bingle.core.database.GameDao
import com.beam.bingle.core.database.PlayDao
import com.beam.bingle.core.database.testing.FakePlayDao
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.core.database.testing.FakeGameDao
import com.beam.bingle.feature.history.domain.ObserveFinishedGameUseCase
import com.beam.bingle.feature.history.domain.ObserveFinishedGamesUseCase
import com.beam.bingle.feature.history.presentation.FinishedGameViewModel
import com.beam.bingle.feature.history.presentation.HistoryViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull

/** Resolves every binding from the real module, on both platforms (Koin's `verify()` is JVM-only). */
class HistoryModuleTest : MainDispatcherTest() {
    private val appGraph = module {
        single<GameDao> { FakeGameDao() }
        single<PlayDao> { FakePlayDao() }
    }

    @Test
    fun `resolves every history use case and view model`() {
        val koin = koinApplication { modules(appGraph, historyModule) }.koin

        assertNotNull(koin.get<ObserveFinishedGamesUseCase>())
        assertNotNull(koin.get<ObserveFinishedGameUseCase>())
        assertNotNull(koin.get<HistoryViewModel>())
        assertNotNull(koin.get<FinishedGameViewModel> { parametersOf(GameId("g1")) })
        koin.close()
    }
}
