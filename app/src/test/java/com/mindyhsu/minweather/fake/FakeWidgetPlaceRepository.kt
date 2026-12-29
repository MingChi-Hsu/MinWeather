package com.mindyhsu.minweather.fake

import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.repository.WidgetPlaceRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart
import kotlin.time.Duration.Companion.milliseconds

class FakeWidgetPlaceRepository(place: Place? = null) : WidgetPlaceRepository {

    private val place = MutableStateFlow(place)

    var readDelayMs = 0L

    override fun observeWidgetPlace(): Flow<Place?> = place.onStart { delay(readDelayMs.milliseconds) }

    override suspend fun setWidgetPlace(place: Place) {
        this.place.value = place
    }

    override suspend fun clearWidgetPlace() {
        place.value = null
    }
}
