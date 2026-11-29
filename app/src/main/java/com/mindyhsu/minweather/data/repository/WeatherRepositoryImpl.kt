package com.mindyhsu.minweather.data.repository

import com.mindyhsu.minweather.data.mapper.toDomain
import com.mindyhsu.minweather.data.remote.WeatherRemoteDataSource
import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.CurrentConditions
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.model.WeatherSlot
import com.mindyhsu.minweather.domain.repository.WeatherRepository
import timber.log.Timber
import javax.inject.Inject

class WeatherRepositoryImpl @Inject constructor(
    private val remoteDataSource: WeatherRemoteDataSource
) : WeatherRepository {

    override suspend fun getCurrentConditions(coordinates: Coordinates): Result<CurrentConditions> {
        return try {
            val weather = remoteDataSource.fetchCurrentWeather(
                coordinates.latitude.toString(),
                coordinates.longitude.toString()
            )
            Result.Success(weather.toDomain())
        } catch (e: Exception) {
            Timber.d("[WeatherRepositoryImpl] getCurrentConditions from remote error: $e")
            Result.Error(e)
        }
    }

    override suspend fun getForecast(coordinates: Coordinates): Result<List<WeatherSlot>> {
        return try {
            val forecast = remoteDataSource.fetch5DaysForecast(
                coordinates.latitude.toString(),
                coordinates.longitude.toString()
            )
            Result.Success(forecast.list.map { it.toDomain() })
        } catch (e: Exception) {
            Timber.d("[WeatherRepositoryImpl] getForecast from remote error: $e")
            Result.Error(e)
        }
    }
}
