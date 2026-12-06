package com.mindyhsu.minweather.data.error

import kotlinx.serialization.SerializationException
import timber.log.Timber
import java.io.IOException

fun logFailure(message: String, error: Throwable) {
    Timber.w("$message: ${error.javaClass.simpleName}")
    error.toReportable()?.let { Timber.e(it) }
}

fun Throwable.toReportable(): Throwable? = when (this) {
    is IOException -> null
    is SerializationException -> UnreadableResponseException(this)
    else -> this
}

class UnreadableResponseException(cause: SerializationException) : Exception() {
    init {
        stackTrace = cause.stackTrace
    }
}
