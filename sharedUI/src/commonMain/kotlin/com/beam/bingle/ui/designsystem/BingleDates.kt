package com.beam.bingle.ui.designsystem

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** The date in the device locale's medium style, e.g. "Dec 12, 2026" in en-US (spec 001 AC-9). */
internal expect fun LocalDate.formatMedium(): String

/** A date and time in the device locale, e.g. "Dec 14, 2026, 9:30 PM" in en-US (spec 004 AC-14). */
internal expect fun LocalDateTime.formatMediumShort(): String
