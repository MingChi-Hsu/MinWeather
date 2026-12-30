package com.mindyhsu.minweather.domain.repository

import com.mindyhsu.minweather.domain.model.Place
import kotlinx.coroutines.flow.Flow

interface WidgetPlaceRepository {
    fun observeWidgetPlace(): Flow<Place?>

    suspend fun setWidgetPlace(place: Place)

    suspend fun clearWidgetPlace()
}
