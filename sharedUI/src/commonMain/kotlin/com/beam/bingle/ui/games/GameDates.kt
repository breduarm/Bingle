package com.beam.bingle.ui.games

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** The date in the device locale's medium style, e.g. "Dec 12, 2026" in en-US (spec 001 AC-9). */
internal expect fun LocalDate.formatMedium(): String

/** Material's date picker works in UTC milliseconds at midnight; these convert without shifting the day. */
internal fun LocalDate.toPickerMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

internal fun localDateFromPickerMillis(millis: Long): LocalDate =
    Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date
