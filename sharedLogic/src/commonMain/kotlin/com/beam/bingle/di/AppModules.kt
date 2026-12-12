package com.beam.bingle.di

import com.beam.bingle.core.common.DefaultDispatcherProvider
import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.core.common.IdGenerator
import com.beam.bingle.core.common.UuidIdGenerator
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * Bindings for `core/common` types every feature can use. They live here, not in a
 * `core/common` `di/` package, so `core/common` stays free of Koin.
 */
val coreModule: Module = module {
    single<DispatcherProvider> { DefaultDispatcherProvider }
    single<IdGenerator> { UuidIdGenerator }
    single<Clock> { Clock.System }
}

/** Every Koin module in the app. Feature modules are added here as they arrive. */
val appModules: List<Module> = listOf(coreModule)
