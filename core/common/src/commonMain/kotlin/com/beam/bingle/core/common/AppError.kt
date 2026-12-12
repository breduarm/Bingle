package com.beam.bingle.core.common

/**
 * An expected failure, mapped at the data or platform boundary.
 * Carries no exception or message: platform messages can contain user data (PII), so the
 * boundary that catches the exception decides what, if anything, to log.
 */
public sealed interface AppError {
    /** Reading or writing on-device storage failed, for example because the disk is full. */
    public data object Storage : AppError
}
