package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.model.WeatherReport
import com.mindyhsu.minweather.domain.repository.WeatherRepository
import javax.inject.Inject

/**
 * Gets the current conditions and the forecast for a place. Both are needed to show the weather,
 * so if either fails, the whole report fails.
 */
class GetWeatherUseCase @Inject constructor(
    private val weatherRepository: WeatherRepository
) {
    suspend operator fun invoke(coordinates: Coordinates): Result<WeatherReport> {
        val current = weatherRepository.getCurrentConditions(coordinates)
        val forecast = weatherRepository.getForecast(coordinates)

        return if (current is Result.Success && forecast is Result.Success) {
            Result.Success(WeatherReport(current.data, forecast.data))
        } else {
            Result.Fail("Weather is unavailable")
        }
    }
}
