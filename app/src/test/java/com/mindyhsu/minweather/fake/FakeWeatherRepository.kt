package com.mindyhsu.minweather.fake

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.CurrentConditions
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.model.WeatherSlot
import com.mindyhsu.minweather.domain.repository.WeatherRepository
import java.time.Instant
import java.time.ZoneOffset

class FakeWeatherRepository : WeatherRepository {

    var currentConditionsResult: Result<CurrentConditions> = Result.Success(currentConditions())
    var forecastResult: Result<List<WeatherSlot>> = Result.Success(emptyList())

    var currentConditionsCalls = 0
        private set

    override suspend fun getCurrentConditions(coordinates: Coordinates): Result<CurrentConditions> {
        currentConditionsCalls++
        return currentConditionsResult
    }

    override suspend fun getForecast(coordinates: Coordinates): Result<List<WeatherSlot>> = forecastResult

    companion object {
        fun currentConditions(
            time: Instant = Instant.EPOCH,
            utcOffset: ZoneOffset = ZoneOffset.UTC,
            cityName: String? = "London",
            country: String? = null
        ) = CurrentConditions(
            time = time,
            utcOffset = utcOffset,
            cityName = cityName,
            country = country,
            description = null,
            icon = null,
            temperature = 10.0,
            feelsLike = 10.0,
            minTemperature = 10.0,
            maxTemperature = 10.0,
            humidityPercent = null,
            windSpeedMetresPerSecond = null,
            visibilityMetres = null,
            sunrise = null,
            sunset = null
        )
    }
}
