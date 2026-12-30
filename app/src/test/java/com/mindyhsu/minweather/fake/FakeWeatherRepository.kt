package com.mindyhsu.minweather.fake

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.CurrentConditions
import com.mindyhsu.minweather.domain.model.RefreshOutcome
import com.mindyhsu.minweather.domain.model.RefreshTrigger
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.model.SavedCurrentConditions
import com.mindyhsu.minweather.domain.model.WeatherSlot
import com.mindyhsu.minweather.domain.repository.WeatherRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.time.ZoneOffset
import kotlin.time.Duration.Companion.milliseconds

class FakeWeatherRepository : WeatherRepository {

    private val savedCurrentConditions = mutableMapOf<Coordinates, MutableStateFlow<SavedCurrentConditions?>>()
    private val savedForecasts = mutableMapOf<Coordinates, MutableStateFlow<List<WeatherSlot>?>>()

    var fetchedCurrentConditions: CurrentConditions = currentConditions()
    var fetchedAt: Instant = Instant.EPOCH
    var fetchedForecast: List<WeatherSlot> = emptyList()
    var currentConditionsFetchFails = false
    var forecastFetchFails = false
    var savedWeatherIsUpToDate = false

    // Like a real network call, the refresh can end after the caller has moved on
    var refreshDelayMs = 0L

    var refreshCalls = 0
        private set
    var lastRefreshTrigger: RefreshTrigger? = null
        private set

    fun save(
        coordinates: Coordinates,
        currentConditions: CurrentConditions?,
        forecast: List<WeatherSlot>?,
        updatedAt: Instant = Instant.EPOCH
    ) {
        currentConditionsOf(coordinates).value = currentConditions?.let { SavedCurrentConditions(it, updatedAt) }
        forecastOf(coordinates).value = forecast
    }

    override fun observeSavedCurrentConditions(coordinates: Coordinates): Flow<SavedCurrentConditions?> =
        currentConditionsOf(coordinates)

    override fun observeSavedForecast(coordinates: Coordinates): Flow<List<WeatherSlot>?> = forecastOf(coordinates)

    override suspend fun refreshIfStale(coordinates: Coordinates, trigger: RefreshTrigger): Result<RefreshOutcome> {
        refreshCalls++
        lastRefreshTrigger = trigger
        delay(refreshDelayMs.milliseconds)
        if (savedWeatherIsUpToDate) return Result.Success(RefreshOutcome.AlreadyUpToDate)

        if (!currentConditionsFetchFails) {
            currentConditionsOf(coordinates).value = SavedCurrentConditions(fetchedCurrentConditions, fetchedAt)
        }
        if (!forecastFetchFails) forecastOf(coordinates).value = fetchedForecast

        return if (currentConditionsFetchFails || forecastFetchFails) Result.Error(Exception("Network error"))
        else Result.Success(RefreshOutcome.Fetched)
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
            minTemperatureAcrossCity = 10.0,
            maxTemperatureAcrossCity = 10.0,
            humidityPercent = null,
            windSpeedMetresPerSecond = null,
            visibilityMetres = null,
            sunrise = null,
            sunset = null
        )
    }
}
