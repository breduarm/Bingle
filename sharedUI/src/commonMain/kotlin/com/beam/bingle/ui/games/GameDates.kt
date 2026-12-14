package com.beam.bingle.ui.games

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** The date in the device locale's medium style, e.g. "Dec 12, 2026" in en-US (spec 001 AC-9). */
internal expect fun LocalDate.formatMedium(): String

/** A date and time in the device locale, e.g. "Dec 14, 2026, 9:30 PM" in en-US (spec 004 AC-14). */
internal expect fun LocalDateTime.formatMediumShort(): String

/** Material's date picker works in UTC milliseconds at midnight; these convert without shifting the day. */
internal fun LocalDate.toPickerMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

internal fun localDateFromPickerMillis(millis: Long): LocalDate =
    Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date
