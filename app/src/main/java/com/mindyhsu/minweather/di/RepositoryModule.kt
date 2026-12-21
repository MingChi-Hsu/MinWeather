package com.mindyhsu.minweather.di

import com.mindyhsu.minweather.data.repository.LocationRepositoryImpl
import com.mindyhsu.minweather.data.repository.RecentPlaceRepositoryImpl
import com.mindyhsu.minweather.data.repository.WeatherRepositoryImpl
import com.mindyhsu.minweather.data.repository.WidgetPlaceRepositoryImpl
import com.mindyhsu.minweather.domain.repository.LocationRepository
import com.mindyhsu.minweather.domain.repository.RecentPlaceRepository
import com.mindyhsu.minweather.domain.repository.WeatherRepository
import com.mindyhsu.minweather.domain.repository.WidgetPlaceRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Singleton
    @Binds
    abstract fun bindWeatherRepository(impl: WeatherRepositoryImpl): WeatherRepository

    @Singleton
    @Binds
    abstract fun bindLocationRepository(impl: LocationRepositoryImpl): LocationRepository

    @Singleton
    @Binds
    abstract fun bindRecentPlaceRepository(impl: RecentPlaceRepositoryImpl): RecentPlaceRepository

    @Singleton
    @Binds
    abstract fun bindWidgetPlaceRepository(impl: WidgetPlaceRepositoryImpl): WidgetPlaceRepository
}
