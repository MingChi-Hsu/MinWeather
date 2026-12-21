package com.mindyhsu.minweather.domain.model

import java.time.Instant
import java.time.ZoneOffset

/**
 * The weather at the place right now. Temperatures are in degrees Celsius.
 *
 * @property utcOffset the place's offset from UTC, used to show its local time
 */
data class CurrentConditions(
    val time: Instant,
    val utcOffset: ZoneOffset,
    val cityName: String?,
    val country: String?,
    val description: String?,
    val icon: String?,
    val temperature: Double,
    val feelsLike: Double,
    val minTemperatureAcrossCity: Double,
    val maxTemperatureAcrossCity: Double,
    val humidityPercent: Int?,
    val windSpeedMetresPerSecond: Double?,
    val visibilityMetres: Int?,
    val sunrise: Instant?,
    val sunset: Instant?
)
