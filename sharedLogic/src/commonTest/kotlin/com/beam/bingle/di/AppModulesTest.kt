package com.beam.bingle.di

import com.beam.bingle.core.common.DispatcherProvider
import com.beam.bingle.core.common.IdGenerator
import org.koin.core.context.stopKoin
import org.koin.test.KoinTest
import org.koin.test.get
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.time.Clock

class AppModulesTest : KoinTest {
    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `app graph resolves core bindings`() {
        initKoin()

        assertNotNull(get<DispatcherProvider>())
        assertNotNull(get<IdGenerator>())
        assertNotNull(get<Clock>())
    }
}
