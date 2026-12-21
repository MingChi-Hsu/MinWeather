package com.mindyhsu.minweather.data.mapper

import com.mindyhsu.minweather.common.TemperatureConstants.TEMP_K_OFFSET
import com.mindyhsu.minweather.data.remote.dto.CurrentWeather
import com.mindyhsu.minweather.data.remote.dto.ForecastItem
import com.mindyhsu.minweather.domain.model.CurrentConditions
import com.mindyhsu.minweather.domain.model.WeatherSlot
import java.time.Instant
import java.time.ZoneOffset

// OpenWeather returns temperatures in Kelvin and times in Unix seconds

fun CurrentWeather.toDomain() = CurrentConditions(
    time = Instant.ofEpochSecond(dt),
    utcOffset = ZoneOffset.ofTotalSeconds(timezone),
    cityName = name,
    country = sys?.country,
    description = weather.firstOrNull()?.description,
    icon = weather.firstOrNull()?.icon,
    temperature = main.temp.kelvinToCelsius(),
    feelsLike = main.feelsLike.kelvinToCelsius(),
    minTemperatureAcrossCity = main.tempMin.kelvinToCelsius(),
    maxTemperatureAcrossCity = main.tempMax.kelvinToCelsius(),
    humidityPercent = main.humidity,
    windSpeedMetresPerSecond = wind?.speed,
    visibilityMetres = visibility,
    sunrise = sys?.sunrise?.let { Instant.ofEpochSecond(it) },
    sunset = sys?.sunset?.let { Instant.ofEpochSecond(it) }
)

fun ForecastItem.toDomain() = WeatherSlot(
    time = Instant.ofEpochSecond(dt),
    icon = weather.firstOrNull()?.icon,
    temperature = main.temp.kelvinToCelsius(),
    minTemperature = main.tempMin.kelvinToCelsius(),
    maxTemperature = main.tempMax.kelvinToCelsius(),
    precipitationChance = pop
)

private fun Double.kelvinToCelsius() = this - TEMP_K_OFFSET
