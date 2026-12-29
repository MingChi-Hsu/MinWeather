package com.mindyhsu.minweather.feature.widget

import com.mindyhsu.minweather.domain.usecase.GetWidgetWeatherUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WeatherWidgetEntryPoint {
    fun getWidgetWeather(): GetWidgetWeatherUseCase
}
