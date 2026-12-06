package com.mindyhsu.minweather.logging

import com.mindyhsu.minweather.fake.FakeCrashReporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashReportingTreeTest {

    private val reporter = FakeCrashReporter()
    private val tree = CrashReportingTree(reporter)

    @Test
    fun `debug logs are not sent`() {
        tree.d("checking state")

        assertTrue(reporter.logs.isEmpty())
        assertTrue(reporter.recordedExceptions.isEmpty())
    }

    @Test
    fun `info and warning logs are kept for the next crash report`() {
        tree.i("loading weather")
        tree.w("loading weather failed")

        assertEquals(listOf("I loading weather", "W loading weather failed"), reporter.logs)
        assertTrue(reporter.recordedExceptions.isEmpty())
    }

    @Test
    fun `an error with an exception is recorded as a non-fatal error`() {
        val error = IllegalStateException()

        tree.e(error)

        assertEquals(listOf<Throwable>(error), reporter.recordedExceptions)
        assertTrue(reporter.logs.isEmpty())
    }

    @Test
    fun `an error without an exception is kept as a log`() {
        tree.e("weather unavailable")

        assertEquals(listOf("E weather unavailable"), reporter.logs)
        assertTrue(reporter.recordedExceptions.isEmpty())
    }
}
