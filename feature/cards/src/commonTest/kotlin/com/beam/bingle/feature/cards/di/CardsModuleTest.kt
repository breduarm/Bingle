package com.beam.bingle.feature.cards.di

import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.database.CardDao
import com.beam.bingle.core.testing.FakeClock
import com.beam.bingle.core.testing.FakeIdGenerator
import com.beam.bingle.feature.cards.data.FakeCardDao
import com.beam.bingle.feature.cards.domain.DeleteCardUseCase
import com.beam.bingle.feature.cards.domain.LoadCardUseCase
import com.beam.bingle.feature.cards.domain.ObserveCardsUseCase
import com.beam.bingle.feature.cards.domain.SaveCardUseCase
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.time.Clock

/** Resolves every binding from the real module, on both platforms (Koin's `verify()` is JVM-only). */
class CardsModuleTest {
    private val appGraph = module {
        single<CardDao> { FakeCardDao() }
        single<IdGenerator> { FakeIdGenerator() }
        single<Clock> { FakeClock() }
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
}
