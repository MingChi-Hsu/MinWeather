package com.mindyhsu.minweather.domain.repository

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.Result

interface LocationRepository {
    suspend fun getCurrentLocation(): Result<Coordinates>

    suspend fun searchPlace(locationName: String, limit: Int?): Result<List<Place>>
}
