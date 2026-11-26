package com.mindyhsu.minweather.domain.repository

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.CurrentConditions
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.model.WeatherSlot

interface WeatherRepository {
    suspend fun getCurrentConditions(coordinates: Coordinates): Result<CurrentConditions>

    suspend fun getForecast(coordinates: Coordinates): Result<List<WeatherSlot>>
}
