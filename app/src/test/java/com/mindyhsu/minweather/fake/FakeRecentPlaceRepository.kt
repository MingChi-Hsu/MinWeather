package com.mindyhsu.minweather.fake

import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.repository.RecentPlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeRecentPlaceRepository : RecentPlaceRepository {

    private val places = MutableStateFlow<List<Place>>(emptyList())

    override fun observeRecentPlaces(): Flow<List<Place>> = places

    override suspend fun addRecentPlace(place: Place) {
        places.update { listOf(place) + (it - place) }
    }
}
