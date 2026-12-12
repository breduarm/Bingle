package com.beam.bingle.di

import com.beam.bingle.core.database.bingleDatabaseBuilder
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformModule: Module = module {
    single { bingleDatabaseBuilder() }
}
