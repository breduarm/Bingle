package com.beam.bingle.di

import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

/**
 * Starts Koin. Call once per process: a second call throws. Android calls it from
 * `BingleApplication` with `androidContext`; iOS goes through the idempotent `BingleKoin.start()`.
 */
fun initKoin(platformConfig: KoinAppDeclaration = {}): KoinApplication = startKoin {
    platformConfig()
    modules(appModules)
}
