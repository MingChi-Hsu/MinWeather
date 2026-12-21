package com.mindyhsu.minweather.data.remote

import android.location.Location
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.data.remote.dto.LocationInfo

interface LocationDataSource {
    fun isLocationEnabled(): Boolean

    suspend fun getCurrentLocation(): Result<Location>

    suspend fun fetchLocationInfo(locationName: String, limit: Int?): List<LocationInfo>
}