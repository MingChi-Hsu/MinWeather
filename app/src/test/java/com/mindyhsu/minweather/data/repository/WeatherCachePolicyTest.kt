package com.mindyhsu.minweather.data.repository

import com.mindyhsu.minweather.domain.model.RefreshTrigger
import com.mindyhsu.minweather.domain.model.WeatherSlot
import com.mindyhsu.minweather.fake.FakeClock
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class WeatherCachePolicyTest {

    private val clock = FakeClock()
    private val policy = WeatherCachePolicy(clock)

    @Test
    fun `current conditions are stale after 10 minutes`() {
        val fetchedAt = clock.instant()

        clock.advanceBy(Duration.ofMinutes(10).plusMillis(1))

        assertTrue(policy.isCurrentConditionsStale(fetchedAt, RefreshTrigger.InApp))
    }

    @Test
    fun `current conditions are not stale within 10 minutes`() {
        val fetchedAt = clock.instant()

        clock.advanceBy(Duration.ofMinutes(9))

        assertFalse(policy.isCurrentConditionsStale(fetchedAt, RefreshTrigger.InApp))
    }

    @Test
    fun `current conditions are not stale at exactly 10 minutes`() {
        val fetchedAt = clock.instant()

        clock.advanceBy(Duration.ofMinutes(10))

        assertFalse(policy.isCurrentConditionsStale(fetchedAt, RefreshTrigger.InApp))
    }

    @Test
    fun `current conditions are stale when the device clock is set before the time they were fetched`() {
        val fetchedAt = clock.instant()

        clock.advanceBy(Duration.ofDays(-1))

        assertTrue(policy.isCurrentConditionsStale(fetchedAt, RefreshTrigger.InApp))
    }

    @Test
    fun `forecast is stale after 60 minutes`() {
        val fetchedAt = clock.instant()

        clock.advanceBy(Duration.ofMinutes(60).plusMillis(1))

        assertTrue(policy.isForecastStale(fetchedAt, RefreshTrigger.InApp))
    }

    @Test
    fun `forecast is not stale within 60 minutes`() {
        val fetchedAt = clock.instant()

        clock.advanceBy(Duration.ofMinutes(59))

        assertFalse(policy.isForecastStale(fetchedAt, RefreshTrigger.InApp))
    }

    @Test
    fun `forecast is not stale at exactly 60 minutes`() {
        val fetchedAt = clock.instant()

        clock.advanceBy(Duration.ofMinutes(60))

        assertFalse(policy.isForecastStale(fetchedAt, RefreshTrigger.InApp))
    }

    @Test
    fun `forecast is stale when the device clock is set before the time it was fetched`() {
        val fetchedAt = clock.instant()

        clock.advanceBy(Duration.ofDays(-1))

        assertTrue(policy.isForecastStale(fetchedAt, RefreshTrigger.InApp))
    }

    @Test
    fun `in the background, weather is stale after 12 hours`() {
        val fetchedAt = clock.instant()

        clock.advanceBy(Duration.ofHours(12).plusMillis(1))

        assertTrue(policy.isCurrentConditionsStale(fetchedAt, RefreshTrigger.Background))
        assertTrue(policy.isForecastStale(fetchedAt, RefreshTrigger.Background))
    }

    @Test
    fun `in the background, weather is not stale at exactly 12 hours`() {
        val fetchedAt = clock.instant()

        clock.advanceBy(Duration.ofHours(12))

        assertFalse(policy.isCurrentConditionsStale(fetchedAt, RefreshTrigger.Background))
        assertFalse(policy.isForecastStale(fetchedAt, RefreshTrigger.Background))
    }

    @Test
    fun `a forecast whose slots are all over is not worth showing`() {
        val now = clock.instant()
        val forecast = listOf(
            slotStart(now.minus(Duration.ofHours(6))),
            slotStart(now.minus(Duration.ofHours(3)))
        )

        assertFalse(policy.isWorthShowing(forecast))
    }

    @Test
    fun `a forecast is worth showing until its last slot is over`() {
        val now = clock.instant()
        val forecast = listOf(
            slotStart(now.minus(Duration.ofHours(6))),
            slotStart(now.minus(Duration.ofHours(3)).plusMillis(1))
        )

        assertTrue(policy.isWorthShowing(forecast))
    }

    @Test
    fun `a forecast with slots still to come is worth showing`() {
        val now = clock.instant()
        val forecast = listOf(
            slotStart(now.minus(Duration.ofHours(1))),
            slotStart(now.plus(Duration.ofHours(2)))
        )

        assertTrue(policy.isWorthShowing(forecast))
    }

    @Test
    fun `an empty forecast is not worth showing`() {
        assertFalse(policy.isWorthShowing(emptyList()))
    }

    private fun slotStart(time: Instant) = WeatherSlot(
        time = time,
        icon = "01d",
        temperature = 20.0,
        minTemperature = 18.0,
        maxTemperature = 22.0,
        precipitationChance = null
    )
}
