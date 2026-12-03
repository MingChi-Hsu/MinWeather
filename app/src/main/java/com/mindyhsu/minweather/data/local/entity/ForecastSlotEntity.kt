package com.mindyhsu.minweather.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "forecast_slot",
    primaryKeys = ["placeKey", "timeEpochMillis"],
    foreignKeys = [
        ForeignKey(
            entity = ForecastEntity::class,
            parentColumns = ["placeKey"],
            childColumns = ["placeKey"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ForecastSlotEntity(
    val placeKey: String,
    val timeEpochMillis: Long,
    val icon: String?,
    val temperature: Double,
    val minTemperature: Double,
    val maxTemperature: Double,
    val precipitationChance: Double?
)
