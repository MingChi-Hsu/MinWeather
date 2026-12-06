package com.mindyhsu.minweather.logging

import com.google.firebase.crashlytics.FirebaseCrashlytics

interface CrashReporter {
    fun log(message: String)
    fun recordException(error: Throwable)
}

class FirebaseCrashReporter(private val crashlytics: FirebaseCrashlytics) : CrashReporter {
    override fun log(message: String) = crashlytics.log(message)
    override fun recordException(error: Throwable) = crashlytics.recordException(error)
}
