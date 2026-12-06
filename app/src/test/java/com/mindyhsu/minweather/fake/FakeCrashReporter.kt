package com.mindyhsu.minweather.fake

import com.mindyhsu.minweather.logging.CrashReporter

class FakeCrashReporter : CrashReporter {
    val logs = mutableListOf<String>()
    val recordedExceptions = mutableListOf<Throwable>()

    override fun log(message: String) {
        logs += message
    }

    override fun recordException(error: Throwable) {
        recordedExceptions += error
    }
}
