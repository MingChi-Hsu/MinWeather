package com.mindyhsu.minweather.data.mapper

import com.mindyhsu.minweather.data.local.entity.CurrentConditionsEntity
import com.mindyhsu.minweather.data.local.entity.ForecastSlotEntity
import com.mindyhsu.minweather.data.local.entity.RecentPlaceEntity
import com.mindyhsu.minweather.data.local.entity.WidgetPlaceEntity
import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.CurrentConditions
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.WeatherSlot
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.ZoneOffset

fun CurrentConditions.toEntity(placeKey: String, fetchedAt: Instant, language: String) =
    CurrentConditionsEntity(
        placeKey = placeKey,
        fetchedAtEpochMillis = fetchedAt.toEpochMilli(),
        language = language,
        timeEpochMillis = time.toEpochMilli(),
        utcOffsetSeconds = utcOffset.totalSeconds,
        cityName = cityName,
        country = country,
        description = description,
        icon = icon,
        temperature = temperature,
        feelsLike = feelsLike,
        minTemperatureAcrossCity = minTemperatureAcrossCity,
        maxTemperatureAcrossCity = maxTemperatureAcrossCity,
        humidityPercent = humidityPercent,
        windSpeedMetresPerSecond = windSpeedMetresPerSecond,
        visibilityMetres = visibilityMetres,
        sunriseEpochMillis = sunrise?.toEpochMilli(),
        sunsetEpochMillis = sunset?.toEpochMilli()
    )

fun CurrentConditionsEntity.toDomain() = CurrentConditions(
    time = Instant.ofEpochMilli(timeEpochMillis),
    utcOffset = ZoneOffset.ofTotalSeconds(utcOffsetSeconds),
    cityName = cityName,
    country = country,
    description = description,
    icon = icon,
    temperature = temperature,
    feelsLike = feelsLike,
    minTemperatureAcrossCity = minTemperatureAcrossCity,
    maxTemperatureAcrossCity = maxTemperatureAcrossCity,
    humidityPercent = humidityPercent,
    windSpeedMetresPerSecond = windSpeedMetresPerSecond,
    visibilityMetres = visibilityMetres,
    sunrise = sunriseEpochMillis?.let { Instant.ofEpochMilli(it) },
    sunset = sunsetEpochMillis?.let { Instant.ofEpochMilli(it) }
)

fun WeatherSlot.toEntity(placeKey: String) = ForecastSlotEntity(
    placeKey = placeKey,
    timeEpochMillis = time.toEpochMilli(),
    icon = icon,
    temperature = temperature,
    minTemperature = minTemperature,
    maxTemperature = maxTemperature,
    precipitationChance = precipitationChance
)

fun ForecastSlotEntity.toDomain() = WeatherSlot(
    time = Instant.ofEpochMilli(timeEpochMillis),
    icon = icon,
    temperature = temperature,
    minTemperature = minTemperature,
    maxTemperature = maxTemperature,
    precipitationChance = precipitationChance
)

fun Place.toEntity(usedAt: Instant) = RecentPlaceEntity(
    coordinatesKey = "${coordinates.latitude},${coordinates.longitude}",
    name = name,
    localNamesJson = Json.encodeToString(localNames),
    state = state,
    country = country,
    latitude = coordinates.latitude,
    longitude = coordinates.longitude,
    usedAtEpochMillis = usedAt.toEpochMilli()
)

fun RecentPlaceEntity.toDomain() = Place(
    name = name,
    localNames = Json.decodeFromString<Map<String, String>>(localNamesJson),
    state = state,
    country = country,
    coordinates = Coordinates(latitude = latitude, longitude = longitude)
)

fun Place.toWidgetPlaceEntity() = WidgetPlaceEntity(
    name = name,
    localNamesJson = Json.encodeToString(localNames),
    state = state,
    country = country,
    latitude = coordinates.latitude,
    longitude = coordinates.longitude
)

fun WidgetPlaceEntity.toDomain() = Place(
    name = name,
    localNames = Json.decodeFromString<Map<String, String>>(localNamesJson),
    state = state,
    country = country,
    coordinates = Coordinates(latitude = latitude, longitude = longitude)
)
