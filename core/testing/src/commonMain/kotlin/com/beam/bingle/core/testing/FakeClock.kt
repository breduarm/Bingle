package com.beam.bingle.core.testing

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** A clock that only moves when a test moves it. */
public class FakeClock(public var current: Instant = Instant.fromEpochMilliseconds(0)) : Clock {
    override fun now(): Instant = current

    public fun advanceBy(duration: Duration) {
        current += duration
    }
}
