package com.mindyhsu.minweather.fake

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class FakeClock(var now: Instant = START) : Clock() {

    fun advanceBy(duration: Duration) {
        now = now.plus(duration)
    }

    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId?): Clock = this

    companion object {
        val START: Instant = Instant.parse("2026-12-01T00:00:00Z")
    }
}
