package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.fake.FakeLocationRepository
import com.mindyhsu.minweather.fake.FakeWeatherRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GetCurrentLocationWeatherUseCaseTest {

    private val locationRepository = FakeLocationRepository()
    private val weatherRepository = FakeWeatherRepository()
    private val useCase = GetCurrentLocationWeatherUseCase(locationRepository, GetWeatherUseCase(weatherRepository))

    @Test
    fun `returns the weather at the current location`() = runTest {
        val results = collectResults()
        advanceUntilIdle()

        assertTrue(results.last() is CurrentLocationWeather.Available)
    }

    @Test
    fun `reports the location as unavailable and does not ask for weather`() = runTest {
        locationRepository.currentLocationResult = Result.Fail("Location is null")

        val results = collectResults()
        advanceUntilIdle()

        assertEquals(listOf(CurrentLocationWeather.Loading, CurrentLocationWeather.LocationUnavailable), results)
        assertEquals(0, weatherRepository.refreshCalls)
    }

    @Test
    fun `reports the location as off without asking for the location or weather`() = runTest {
        locationRepository.locationEnabled = false

        val results = collectResults()
        advanceUntilIdle()

        assertEquals(listOf(CurrentLocationWeather.Loading, CurrentLocationWeather.LocationOff), results)
        assertEquals(0, locationRepository.currentLocationRequests)
        assertEquals(0, weatherRepository.refreshCalls)
    }

    @Test
    fun `reports the weather as unavailable when it cannot be loaded`() = runTest {
        weatherRepository.currentConditionsFetchFails = true

        val results = collectResults()
        advanceUntilIdle()

        assertEquals(CurrentLocationWeather.WeatherUnavailable, results.last())
    }

    private fun TestScope.collectResults(): List<CurrentLocationWeather> {
        val results = mutableListOf<CurrentLocationWeather>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase().toList(results) }
        return results
    }
}
