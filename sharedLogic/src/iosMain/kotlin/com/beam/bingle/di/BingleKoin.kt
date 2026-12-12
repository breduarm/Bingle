package com.beam.bingle.di

import org.koin.mp.KoinPlatformTools

/** Swift entry point: `BingleKoin.shared.start()` from `iOSApp.init`. Safe to call more than once. */
object BingleKoin {
    fun start() {
        if (KoinPlatformTools.defaultContext().getOrNull() == null) {
            initKoin()
        }
    }
}
