package com.mindyhsu.minweather.data.repository

import com.mindyhsu.minweather.data.mapper.toDomain
import com.mindyhsu.minweather.data.remote.LocationDataSource
import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.repository.LocationRepository
import timber.log.Timber
import javax.inject.Inject

class LocationRepositoryImpl @Inject constructor(
    private val locationDataSource: LocationDataSource
) : LocationRepository {

    override suspend fun getCurrentLocation(): Result<Coordinates> {
        return when (val result = locationDataSource.getCurrentLocation()) {
            is Result.Success -> Result.Success(
                Coordinates(latitude = result.data.latitude, longitude = result.data.longitude)
            )
            is Result.Fail -> result
            is Result.Error -> result
            is Result.Loading -> result
        }
    }

    override suspend fun searchPlace(locationName: String, limit: Int?): Result<List<Place>> {
        return try {
            val places = locationDataSource.fetchLocationInfo(locationName, limit)
            Result.Success(places.map { it.toDomain() })
        } catch (e: Exception) {
            Timber.d("[LocationRepositoryImpl] searchPlace from remote error: $e")
            Result.Error(e)
        }
    }
}
