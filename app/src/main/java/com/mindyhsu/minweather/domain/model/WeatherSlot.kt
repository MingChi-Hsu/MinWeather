package com.mindyhsu.minweather.domain.model

import java.time.Instant

/**
 * The forecast for one time slot. Temperatures are in degrees Celsius.
 *
 * A forecast is a list of slots in time order. The slot length depends on the data source
 * (3 hours today), so nothing outside the data layer should assume it.
 *
 * @property time when the slot starts
 * @property precipitationChance from 0.0 to 1.0
 */
data class WeatherSlot(
    val time: Instant,
    val icon: String?,
    val temperature: Double,
    val minTemperature: Double,
    val maxTemperature: Double,
    val precipitationChance: Double?
)
