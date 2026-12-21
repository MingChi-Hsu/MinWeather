package com.mindyhsu.minweather.data.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RenameColumn
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec
import com.mindyhsu.minweather.data.local.dao.RecentPlaceDao
import com.mindyhsu.minweather.data.local.dao.WeatherCacheDao
import com.mindyhsu.minweather.data.local.dao.WidgetPlaceDao
import com.mindyhsu.minweather.data.local.entity.CurrentConditionsEntity
import com.mindyhsu.minweather.data.local.entity.ForecastEntity
import com.mindyhsu.minweather.data.local.entity.ForecastSlotEntity
import com.mindyhsu.minweather.data.local.entity.RecentPlaceEntity
import com.mindyhsu.minweather.data.local.entity.WidgetPlaceEntity

@Database(
    entities = [
        CurrentConditionsEntity::class,
        ForecastEntity::class,
        ForecastSlotEntity::class,
        RecentPlaceEntity::class,
        WidgetPlaceEntity::class
    ],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2, spec = MinWeatherDatabase.From1To2::class)]
)
abstract class MinWeatherDatabase : RoomDatabase() {
    abstract fun weatherCacheDao(): WeatherCacheDao
    abstract fun recentPlaceDao(): RecentPlaceDao
    abstract fun widgetPlaceDao(): WidgetPlaceDao

    @RenameColumn(
        tableName = "current_conditions",
        fromColumnName = "minTemperature",
        toColumnName = "minTemperatureAcrossCity"
    )
    @RenameColumn(
        tableName = "current_conditions",
        fromColumnName = "maxTemperature",
        toColumnName = "maxTemperatureAcrossCity"
    )
    class From1To2 : AutoMigrationSpec

    companion object {
        const val NAME = "minweather.db"
    }
}
