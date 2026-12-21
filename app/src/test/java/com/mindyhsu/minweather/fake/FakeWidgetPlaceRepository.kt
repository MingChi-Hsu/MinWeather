package com.mindyhsu.minweather.fake

import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.repository.WidgetPlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeWidgetPlaceRepository(place: Place? = null) : WidgetPlaceRepository {

    private val place = MutableStateFlow(place)

    override fun observeWidgetPlace(): Flow<Place?> = place

    override suspend fun setWidgetPlace(place: Place) {
        this.place.value = place
    }
}
