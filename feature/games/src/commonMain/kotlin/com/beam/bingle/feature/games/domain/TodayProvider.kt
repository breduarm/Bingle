package com.beam.bingle.feature.games.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Today's date in the device's current time zone (spec 001 AC-8). */
internal class TodayProvider(
    private val clock: Clock,
    private val timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    fun today(): LocalDate = clock.todayIn(timeZone())
}
