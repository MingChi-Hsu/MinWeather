package com.mindyhsu.minweather.data.repository

import com.mindyhsu.minweather.domain.model.WeatherSlot
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

class WeatherCachePolicy @Inject constructor(
    private val clock: Clock
) {
    fun isCurrentConditionsStale(fetchedAt: Instant): Boolean =
        isOlderThan(fetchedAt, CURRENT_CONDITIONS_MAX_AGE)

    fun isForecastStale(fetchedAt: Instant): Boolean =
        isOlderThan(fetchedAt, FORECAST_MAX_AGE)

    fun isWorthShowing(forecast: List<WeatherSlot>): Boolean {
        val now = clock.instant()
        return forecast.any { it.time.plus(SLOT_LENGTH).isAfter(now) }
    }

    private fun isOlderThan(fetchedAt: Instant, maxAge: Duration): Boolean {
        val now = clock.instant()
        return now.isBefore(fetchedAt) || now.isAfter(fetchedAt.plus(maxAge))
    }

    private companion object {
        val CURRENT_CONDITIONS_MAX_AGE: Duration = Duration.ofMinutes(10)
        val FORECAST_MAX_AGE: Duration = Duration.ofHours(1)
        val SLOT_LENGTH: Duration = Duration.ofHours(3)
    }
}
