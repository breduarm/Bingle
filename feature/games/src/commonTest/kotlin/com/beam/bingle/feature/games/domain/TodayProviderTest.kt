package com.beam.bingle.feature.games.domain

import com.beam.bingle.core.testing.FakeClock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class TodayProviderTest {
    @Test
    fun `uses the device time zone not UTC near midnight`() {
        // 03:00 UTC on Dec 13 is still 22:00 on Dec 12 in Guayaquil (UTC-5).
        val clock = FakeClock(Instant.parse("2026-12-13T03:00:00Z"))
        val provider = TodayProvider(clock) { TimeZone.of("America/Guayaquil") }

        assertEquals(LocalDate(2026, 12, 12), provider.today())
    }

    @Test
    fun `reads the time zone on every call`() {
        val clock = FakeClock(Instant.parse("2026-12-13T03:00:00Z"))
        var zone = TimeZone.of("America/Guayaquil")
        val provider = TodayProvider(clock) { zone }
        assertEquals(LocalDate(2026, 12, 12), provider.today())

        zone = TimeZone.of("Europe/Madrid")

        assertEquals(LocalDate(2026, 12, 13), provider.today())
    }
}
