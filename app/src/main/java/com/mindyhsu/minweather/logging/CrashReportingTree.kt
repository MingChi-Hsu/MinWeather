package com.mindyhsu.minweather.logging

import android.util.Log
import timber.log.Timber

class CrashReportingTree(private val reporter: CrashReporter) : Timber.Tree() {

    override fun isLoggable(tag: String?, priority: Int): Boolean = priority >= Log.INFO

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        if (priority >= Log.ERROR && t != null) {
            reporter.recordException(t)
        } else {
            reporter.log("${priority.label()} $message")
        }
    }

    private fun Int.label(): String = when (this) {
        Log.INFO -> "I"
        Log.WARN -> "W"
        else -> "E"
    }
}
