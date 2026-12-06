package com.mindyhsu.minweather.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "forecast")
data class ForecastEntity(
    @PrimaryKey val placeKey: String,
    val fetchedAtEpochMillis: Long,
    val language: String
)

data class ForecastWithSlots(
    @Embedded val forecast: ForecastEntity,
    @Relation(parentColumn = "placeKey", entityColumn = "placeKey")
    val slots: List<ForecastSlotEntity>
)
