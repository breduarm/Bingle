package com.beam.bingle.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

/**
 * Base class for ViewModel tests. `viewModelScope` runs on Dispatchers.Main, so each test swaps in a test
 * dispatcher that `runTest` shares.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public abstract class MainDispatcherTest {
    @BeforeTest
    public fun setMainDispatcher() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    public fun resetMainDispatcher() {
        Dispatchers.resetMain()
    }
}
