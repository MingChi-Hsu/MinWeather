package com.mindyhsu.minweather.di

import android.content.Context
import androidx.room.Room
import com.mindyhsu.minweather.data.local.MinWeatherDatabase
import com.mindyhsu.minweather.data.local.dao.RecentPlaceDao
import com.mindyhsu.minweather.data.local.dao.WidgetPlaceDao
import com.mindyhsu.minweather.data.local.dao.WeatherCacheDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Singleton
    @Provides
    fun provideDatabase(@ApplicationContext context: Context): MinWeatherDatabase =
        Room.databaseBuilder(context, MinWeatherDatabase::class.java, MinWeatherDatabase.NAME).build()

    @Provides
    fun provideWeatherCacheDao(database: MinWeatherDatabase): WeatherCacheDao = database.weatherCacheDao()

    @Provides
    fun provideRecentPlaceDao(database: MinWeatherDatabase): RecentPlaceDao = database.recentPlaceDao()

    @Provides
    fun provideWidgetPlaceDao(database: MinWeatherDatabase): WidgetPlaceDao = database.widgetPlaceDao()

    @Provides
    fun provideClock(): Clock = Clock.systemUTC()
}
