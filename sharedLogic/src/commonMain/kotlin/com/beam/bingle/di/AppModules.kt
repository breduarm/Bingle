package com.beam.bingle.di

import androidx.room.RoomDatabase
import com.beam.bingle.core.common.DefaultDispatcherProvider
import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.common.UuidIdGenerator
import com.beam.bingle.core.database.BingleDatabase
import com.beam.bingle.core.database.CardDao
import com.beam.bingle.core.database.GameDao
import com.beam.bingle.core.database.PatternDao
import com.beam.bingle.core.database.PlayDao
import com.beam.bingle.core.database.build
import com.beam.bingle.feature.cards.di.cardsModule
import com.beam.bingle.feature.cards.di.cardsPlatformModule
import com.beam.bingle.feature.games.di.gamesModule
import com.beam.bingle.feature.history.di.historyModule
import com.beam.bingle.feature.patterns.di.patternsModule
import com.beam.bingle.feature.play.di.playModule
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * Bindings for core types every feature can use. They live here, not in a `di/` package of
 * each core module, so `core/common` and `core/database` stay free of Koin.
 */
val coreModule: Module = module {
    single<DispatcherProvider> { DefaultDispatcherProvider }
    single<IdGenerator> { UuidIdGenerator }
    single<Clock> { Clock.System }
    single<BingleDatabase> { get<RoomDatabase.Builder<BingleDatabase>>().build(get<DispatcherProvider>().io) }
    single<GameDao> { get<BingleDatabase>().gameDao() }
    single<CardDao> { get<BingleDatabase>().cardDao() }
    single<PlayDao> { get<BingleDatabase>().playDao() }
    single<PatternDao> { get<BingleDatabase>().patternDao() }
}

/** Binds the platform's `RoomDatabase.Builder<BingleDatabase>`. */
internal expect val platformModule: Module

/** Every Koin module in the app. Feature modules are added here as they arrive. */
val appModules: List<Module> =
    listOf(platformModule, coreModule, gamesModule, cardsModule, cardsPlatformModule, playModule, historyModule, patternsModule)
