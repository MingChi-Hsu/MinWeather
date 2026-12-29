package com.mindyhsu.minweather.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "widget_place")
data class WidgetPlaceEntity(
    @PrimaryKey val id: Int = ONLY_ROW_ID,
    val name: String,
    val localNamesJson: String,
    val state: String?,
    val country: String?,
    val latitude: Double,
    val longitude: Double
) {
    companion object {
        const val ONLY_ROW_ID = 0
    }
}
