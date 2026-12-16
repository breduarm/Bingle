package com.beam.bingle.feature.play.di

import com.beam.bingle.core.database.CardDao
import com.beam.bingle.core.database.CardEntity
import com.beam.bingle.core.database.PatternDao
import com.beam.bingle.core.database.PlayDao
import com.beam.bingle.core.database.testing.FakePatternDao
import com.beam.bingle.core.database.testing.FakePlayDao
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.MainDispatcherTest
import com.beam.bingle.feature.play.domain.DeleteCardUseCase
import com.beam.bingle.feature.play.domain.EnterCallUseCase
import com.beam.bingle.feature.play.domain.FinishGameUseCase
import com.beam.bingle.feature.play.domain.ObservePlayEntryUseCase
import com.beam.bingle.feature.play.domain.ObservePlayUseCase
import com.beam.bingle.feature.play.domain.ReconcileWinsUseCase
import com.beam.bingle.feature.play.domain.SetActivePatternsUseCase
import com.beam.bingle.feature.play.domain.TapNumberUseCase
import com.beam.bingle.feature.play.presentation.GamePatternsViewModel
import com.beam.bingle.feature.play.presentation.PlayEntryViewModel
import com.beam.bingle.feature.play.presentation.PlayViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.time.Clock

/** Resolves every binding from the real module, on both platforms (Koin's `verify()` is JVM-only). */
class PlayModuleTest : MainDispatcherTest() {
    private val appGraph = module {
        single<PlayDao> { FakePlayDao() }
        single<PatternDao> { FakePatternDao() }
        single<Clock> { FakeClock() }
        single<CardDao> {
            object : CardDao {
                override fun observeByGame(gameId: String): Flow<List<CardEntity>> = flowOf(emptyList())
                override suspend fun getById(id: String): CardEntity? = null
                override suspend fun upsert(card: CardEntity) = Unit
                override suspend fun delete(id: String) = Unit
            }
        }
    }

    @Test
    fun `resolves every play use case`() {
        val koin = koinApplication { modules(appGraph, playModule) }.koin

        assertNotNull(koin.get<ObservePlayUseCase>())
        assertNotNull(koin.get<ObservePlayEntryUseCase>())
        assertNotNull(koin.get<EnterCallUseCase>())
        assertNotNull(koin.get<TapNumberUseCase>())
        assertNotNull(koin.get<DeleteCardUseCase>())
        assertNotNull(koin.get<SetActivePatternsUseCase>())
        assertNotNull(koin.get<ReconcileWinsUseCase>())
        assertNotNull(koin.get<FinishGameUseCase>())
        koin.close()
    }

    @Test
    fun `resolves every play view model`() {
        val koin = koinApplication { modules(appGraph, playModule) }.koin

        assertNotNull(koin.get<PlayEntryViewModel> { parametersOf(GameId("g1")) })
        assertNotNull(koin.get<PlayViewModel> { parametersOf(GameId("g1")) })
        assertNotNull(koin.get<GamePatternsViewModel> { parametersOf(GameId("g1"), true) })
        assertNotNull(koin.get<GamePatternsViewModel> { parametersOf(GameId("g1"), false) })
        koin.close()
    }
}
