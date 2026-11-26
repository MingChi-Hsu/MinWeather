package com.mindyhsu.minweather.data.remote

import com.mindyhsu.minweather.data.remote.dto.LocationInfo
import com.mindyhsu.minweather.data.remote.dto.CurrentWeather
import com.mindyhsu.minweather.data.remote.dto.Forecast
import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApiService {
    @GET("data/2.5/weather")
    suspend fun getCurrentWeather(
        @Query("lat") latitude: String,
        @Query("lon") longitude: String
    ): CurrentWeather

    @GET("data/2.5/forecast")
    suspend fun get5DaysForecast(
        @Query("lat") latitude: String,
        @Query("lon") longitude: String
    ): Forecast

    @GET("geo/1.0/direct")
    suspend fun getGeocoding(
        @Query("q") locationName: String,
        @Query("limit") limit: Int?
    ): List<LocationInfo>
}