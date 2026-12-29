package com.mindyhsu.minweather.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

// Same units as the domain model rather than the API's, so changing the data source leaves the cache alone
@Entity(tableName = "current_conditions")
data class CurrentConditionsEntity(
    @PrimaryKey val placeKey: String,
    val fetchedAtEpochMillis: Long,
    val language: String,
    val timeEpochMillis: Long,
    val utcOffsetSeconds: Int,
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
    val sunriseEpochMillis: Long?,
    val sunsetEpochMillis: Long?
)
