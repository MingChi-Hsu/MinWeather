package com.mindyhsu.minweather.data.repository

import com.mindyhsu.minweather.domain.model.WeatherSlot
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

// TODO(TDD): write WeatherCachePolicyTest first. Until then everything is stale, so the app fetches every time
class WeatherCachePolicy @Inject constructor(
    private val clock: Clock
) {
    fun isCurrentConditionsStale(fetchedAt: Instant): Boolean = true

    fun isForecastStale(fetchedAt: Instant): Boolean = true

    fun isWorthShowing(forecast: List<WeatherSlot>): Boolean = true
}
