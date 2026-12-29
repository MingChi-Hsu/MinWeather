package com.mindyhsu.minweather.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.mindyhsu.minweather.data.local.entity.WidgetPlaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WidgetPlaceDao {

    @Query("SELECT * FROM widget_place LIMIT 1")
    fun observe(): Flow<WidgetPlaceEntity?>

    @Upsert
    suspend fun upsert(place: WidgetPlaceEntity)

    @Query("DELETE FROM widget_place")
    suspend fun deleteAll()
}
