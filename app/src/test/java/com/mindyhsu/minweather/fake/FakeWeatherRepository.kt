package com.mindyhsu.minweather.fake

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.CurrentConditions
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.model.WeatherSlot
import com.mindyhsu.minweather.domain.repository.WeatherRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.milliseconds

class FakeWeatherRepository : WeatherRepository {

    private val savedCurrentConditions = mutableMapOf<Coordinates, MutableStateFlow<CurrentConditions?>>()
    private val savedForecasts = mutableMapOf<Coordinates, MutableStateFlow<List<WeatherSlot>?>>()

    var fetchedCurrentConditions: CurrentConditions = currentConditions()
    var fetchedForecast: List<WeatherSlot> = emptyList()
    var currentConditionsFetchFails = false
    var forecastFetchFails = false

    // Like a real network call, the refresh can end after the caller has moved on
    var refreshDelayMs = 0L

    var refreshCalls = 0
        private set

    fun save(coordinates: Coordinates, currentConditions: CurrentConditions?, forecast: List<WeatherSlot>?) {
        currentConditionsOf(coordinates).value = currentConditions
        forecastOf(coordinates).value = forecast
    }

    override fun observeSavedCurrentConditions(coordinates: Coordinates): Flow<CurrentConditions?> =
        currentConditionsOf(coordinates)

    override fun observeSavedForecast(coordinates: Coordinates): Flow<List<WeatherSlot>?> = forecastOf(coordinates)

    override suspend fun refreshIfStale(coordinates: Coordinates): Result<Unit> {
        refreshCalls++
        delay(refreshDelayMs.milliseconds)

        if (!currentConditionsFetchFails) currentConditionsOf(coordinates).value = fetchedCurrentConditions
        if (!forecastFetchFails) forecastOf(coordinates).value = fetchedForecast

        return if (currentConditionsFetchFails || forecastFetchFails) Result.Error(Exception("Network error"))
        else Result.Success(Unit)
    }

    private fun currentConditionsOf(coordinates: Coordinates) =
        savedCurrentConditions.getOrPut(coordinates) { MutableStateFlow(null) }

    private fun forecastOf(coordinates: Coordinates) =
        savedForecasts.getOrPut(coordinates) { MutableStateFlow(null) }

    companion object {
        fun currentConditions(
            time: Instant = Instant.EPOCH,
            utcOffset: ZoneOffset = ZoneOffset.UTC,
            cityName: String? = "London",
            country: String? = null,
            temperature: Double = 10.0
        ) = CurrentConditions(
            time = time,
            utcOffset = utcOffset,
            cityName = cityName,
            country = country,
            description = null,
            icon = null,
            temperature = temperature,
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
