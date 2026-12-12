package com.beam.bingle.core.common

/** The outcome of an operation that can fail in an expected way. Exceptions are for programmer errors only. */
public sealed interface AppResult<out T> {
    public data class Success<out T>(val value: T) : AppResult<T>
    public data class Failure(val error: AppError) : AppResult<Nothing>
}
