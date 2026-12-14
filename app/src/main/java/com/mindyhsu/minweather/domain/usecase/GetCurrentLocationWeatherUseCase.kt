package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.model.WeatherReport
import com.mindyhsu.minweather.domain.repository.LocationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GetCurrentLocationWeatherUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
    private val getWeather: GetWeatherUseCase
) {
    operator fun invoke(forceRefresh: Boolean = false): Flow<CurrentLocationWeather> = flow {
        emit(CurrentLocationWeather.Loading)

        val location = locationRepository.getCurrentLocation()
        if (location !is Result.Success) {
            emit(CurrentLocationWeather.LocationUnavailable)
            return@flow
        }

        emitAll(
            getWeather(location.data, forceRefresh).map { update ->
                when (update) {
                    WeatherUpdate.Loading -> CurrentLocationWeather.Loading
                    is WeatherUpdate.Available -> CurrentLocationWeather.Available(update.report, update.refresh)
                    WeatherUpdate.Unavailable -> CurrentLocationWeather.WeatherUnavailable
                }
            }
        )
    }
}

sealed interface CurrentLocationWeather {
    data object Loading : CurrentLocationWeather
    data class Available(val report: WeatherReport, val refresh: Refresh) : CurrentLocationWeather
    data object LocationUnavailable : CurrentLocationWeather
    data object WeatherUnavailable : CurrentLocationWeather
}
