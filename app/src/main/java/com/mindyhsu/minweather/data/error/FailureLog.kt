package com.mindyhsu.minweather.data.error

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import timber.log.Timber
import java.io.IOException

fun logFailure(message: String, error: Throwable) {
    Timber.w("$message: ${error.javaClass.simpleName}")
    error.toReportable()?.let { Timber.e(it) }
}

// Being offline or leaving a screen is expected, so reporting it would bury the failures that need a fix
fun Throwable.toReportable(): Throwable? = when (this) {
    is CancellationException, is IOException -> null
    is SerializationException -> UnreadableResponseException(this)
    else -> this
}

// The original message quotes the response, which names the place and its coordinates
class UnreadableResponseException(cause: SerializationException) : Exception() {
    init {
        stackTrace = cause.stackTrace
    }
}
