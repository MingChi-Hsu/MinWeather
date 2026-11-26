package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.model.WeatherReport
import com.mindyhsu.minweather.domain.repository.LocationRepository
import javax.inject.Inject

/**
 * Gets the device's location, then the weather there. The two failures are kept apart,
 * because the screen shows a message only when the location is unavailable.
 */
class GetCurrentLocationWeatherUseCase @Inject constructor(
    private val locationRepository: LocationRepository,
    private val getWeather: GetWeatherUseCase
) {
    suspend operator fun invoke(): CurrentLocationWeather {
        val location = locationRepository.getCurrentLocation()
        if (location !is Result.Success) return CurrentLocationWeather.LocationUnavailable

        return when (val weather = getWeather(location.data)) {
            is Result.Success -> CurrentLocationWeather.Success(weather.data)
            else -> CurrentLocationWeather.WeatherUnavailable
        }
    }
}

sealed interface CurrentLocationWeather {
    data class Success(val report: WeatherReport) : CurrentLocationWeather
    data object LocationUnavailable : CurrentLocationWeather
    data object WeatherUnavailable : CurrentLocationWeather
}
