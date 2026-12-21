package com.beam.bingle.feature.cards.importing.domain

/** The file or photo can't be read: damaged, password-protected, not a real PDF, or a format the device can't show (AC-9). */
internal class UnreadableSourceException(message: String, cause: Throwable? = null) : Exception(message, cause)
