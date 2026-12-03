package com.mindyhsu.minweather.domain.repository

import com.mindyhsu.minweather.domain.model.Place
import kotlinx.coroutines.flow.Flow

interface RecentPlaceRepository {
    fun observeRecentPlaces(): Flow<List<Place>>

    suspend fun addRecentPlace(place: Place)
}
