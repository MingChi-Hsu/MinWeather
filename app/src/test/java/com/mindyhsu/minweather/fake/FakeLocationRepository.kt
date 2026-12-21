package com.mindyhsu.minweather.fake

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.repository.LocationRepository
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

class FakeLocationRepository : LocationRepository {

    var locationEnabled = true
    var currentLocationRequests = 0
    var currentLocationResult: Result<Coordinates> = Result.Success(Coordinates(latitude = 0.0, longitude = 0.0))
    var searchResult: Result<List<Place>> = Result.Success(emptyList())

    override fun isLocationEnabled(): Boolean = locationEnabled

    override suspend fun getCurrentLocation(): Result<Coordinates> {
        currentLocationRequests++
        return currentLocationResult
    }

    // Every query sent to searchPlace, in order, so tests can check when and what was searched
    val searchedQueries = mutableListOf<String>()

    // Like a real network call, the result can arrive after the caller has moved on
    var searchDelayMs = 0L

    override suspend fun searchPlace(locationName: String, limit: Int?): Result<List<Place>> {
        searchedQueries += locationName
        delay(searchDelayMs.milliseconds)
        return searchResult
    }
}
