package com.beam.bingle.feature.games.di

import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.database.GameDao
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.core.database.testing.FakeGameDao
import com.beam.bingle.feature.games.presentation.CreateGameViewModel
import com.beam.bingle.feature.games.presentation.DeleteAllGamesViewModel
import com.beam.bingle.feature.games.presentation.EditGameViewModel
import com.beam.bingle.feature.games.presentation.GameDetailViewModel
import com.beam.bingle.feature.games.presentation.HomeViewModel
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.time.Clock

/** Resolves every ViewModel from the real module, on both platforms (Koin's `verify()` is JVM-only). */
class GamesModuleTest : MainDispatcherTest() {
    private val appGraph = module {
        single<GameDao> { FakeGameDao() }
        single<IdGenerator> { FakeIdGenerator() }
        single<Clock> { FakeClock() }
    }

    @Test
    fun `resolves every games view model`() {
        val koin = koinApplication { modules(appGraph, gamesModule) }.koin

        assertNotNull(koin.get<HomeViewModel>())
        assertNotNull(koin.get<CreateGameViewModel>())
        assertNotNull(koin.get<GameDetailViewModel> { parametersOf(GameId("a")) })
        assertNotNull(koin.get<EditGameViewModel> { parametersOf(GameId("a")) })
        assertNotNull(koin.get<DeleteAllGamesViewModel>())
        koin.close()
    }
}
