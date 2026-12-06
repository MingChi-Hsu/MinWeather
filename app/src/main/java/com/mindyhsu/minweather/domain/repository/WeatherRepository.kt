package com.mindyhsu.minweather.domain.repository

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.CurrentConditions
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.model.WeatherSlot
import kotlinx.coroutines.flow.Flow

interface WeatherRepository {
    fun observeSavedCurrentConditions(coordinates: Coordinates): Flow<CurrentConditions?>

    fun observeSavedForecast(coordinates: Coordinates): Flow<List<WeatherSlot>?>

    suspend fun refreshIfStale(coordinates: Coordinates): Result<Unit>
}
