package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.fake.FakeLocationRepository
import com.mindyhsu.minweather.fake.FakeWeatherRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetCurrentLocationWeatherUseCaseTest {

    private val locationRepository = FakeLocationRepository()
    private val weatherRepository = FakeWeatherRepository()
    private val useCase = GetCurrentLocationWeatherUseCase(locationRepository, GetWeatherUseCase(weatherRepository))

    @Test
    fun `returns the weather at the current location`() = runTest {
        val result = useCase()

        assertTrue(result is CurrentLocationWeather.Success)
    }

    @Test
    fun `reports the location as unavailable and does not ask for weather`() = runTest {
        locationRepository.currentLocationResult = Result.Fail("Location is null")

        val result = useCase()

        assertEquals(CurrentLocationWeather.LocationUnavailable, result)
        assertEquals(0, weatherRepository.currentConditionsCalls)
    }

    @Test
    fun `reports the weather as unavailable when the current conditions fail`() = runTest {
        weatherRepository.currentConditionsResult = Result.Error(Exception("Network error"))

        assertEquals(CurrentLocationWeather.WeatherUnavailable, useCase())
    }

    @Test
    fun `reports the weather as unavailable when the forecast fails`() = runTest {
        weatherRepository.forecastResult = Result.Error(Exception("Network error"))

        assertEquals(CurrentLocationWeather.WeatherUnavailable, useCase())
    }
}
