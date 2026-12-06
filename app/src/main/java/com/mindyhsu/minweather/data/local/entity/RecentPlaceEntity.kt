package com.mindyhsu.minweather.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recent_place")
data class RecentPlaceEntity(
    @PrimaryKey val coordinatesKey: String,
    val name: String,
    val localNamesJson: String,
    val state: String?,
    val country: String?,
    val latitude: Double,
    val longitude: Double,
    val usedAtEpochMillis: Long
)
