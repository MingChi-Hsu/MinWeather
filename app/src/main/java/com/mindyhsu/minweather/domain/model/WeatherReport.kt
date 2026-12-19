package com.mindyhsu.minweather.domain.model

import java.time.Instant

data class WeatherReport(
    val current: CurrentConditions,
    val forecast: List<WeatherSlot>,
    val updatedAt: Instant
)
