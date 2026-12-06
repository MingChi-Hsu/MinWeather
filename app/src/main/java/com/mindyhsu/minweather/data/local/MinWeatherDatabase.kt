package com.mindyhsu.minweather.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mindyhsu.minweather.data.local.dao.RecentPlaceDao
import com.mindyhsu.minweather.data.local.dao.WeatherCacheDao
import com.mindyhsu.minweather.data.local.entity.CurrentConditionsEntity
import com.mindyhsu.minweather.data.local.entity.ForecastEntity
import com.mindyhsu.minweather.data.local.entity.ForecastSlotEntity
import com.mindyhsu.minweather.data.local.entity.RecentPlaceEntity

@Database(
    entities = [
        CurrentConditionsEntity::class,
        ForecastEntity::class,
        ForecastSlotEntity::class,
        RecentPlaceEntity::class
    ],
    version = 1
)
abstract class MinWeatherDatabase : RoomDatabase() {
    abstract fun weatherCacheDao(): WeatherCacheDao
    abstract fun recentPlaceDao(): RecentPlaceDao

    companion object {
        const val NAME = "minweather.db"
    }
}
