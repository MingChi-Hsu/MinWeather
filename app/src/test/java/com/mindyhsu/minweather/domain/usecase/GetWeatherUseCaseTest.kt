package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.WeatherReport
import com.mindyhsu.minweather.fake.FakeWeatherRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GetWeatherUseCaseTest {

    // The update takes a while, like a real network request
    private val repository = FakeWeatherRepository().apply { refreshDelayMs = UPDATE_DELAY_MS }
    private val useCase = GetWeatherUseCase(repository)

    @Test
    fun `shows the saved weather before the update ends`() = runTest {
        repository.save(PLACE, SAVED_CURRENT, emptyList())

        val updates = collectUpdates()
        runCurrent()

        assertEquals(listOf(WeatherUpdate.Available(WeatherReport(SAVED_CURRENT, emptyList()))), updates)
    }

    @Test
    fun `shows the updated weather once the update ends`() = runTest {
        repository.save(PLACE, SAVED_CURRENT, emptyList())

        val updates = collectUpdates()
        finishUpdate()

        assertEquals(WeatherUpdate.Available(WeatherReport(FETCHED_CURRENT, emptyList())), updates.last())
    }

    @Test
    fun `is loading until the update ends when nothing is saved`() = runTest {
        val updates = collectUpdates()
        finishUpdate()

        assertEquals(
            listOf(WeatherUpdate.Loading, WeatherUpdate.Available(WeatherReport(FETCHED_CURRENT, emptyList()))),
            updates
        )
    }

    @Test
    fun `is unavailable when nothing is saved and the update fails`() = runTest {
        repository.currentConditionsFetchFails = true

        val updates = collectUpdates()
        finishUpdate()

        assertEquals(listOf(WeatherUpdate.Loading, WeatherUpdate.Unavailable), updates)
    }

    @Test
    fun `keeps the saved weather when the update fails`() = runTest {
        repository.save(PLACE, SAVED_CURRENT, emptyList())
        repository.currentConditionsFetchFails = true
        repository.forecastFetchFails = true

        val updates = collectUpdates()
        finishUpdate()

        assertEquals(listOf(WeatherUpdate.Available(WeatherReport(SAVED_CURRENT, emptyList()))), updates)
    }

    @Test
    fun `is unavailable when the current conditions can be shown but the forecast cannot`() = runTest {
        repository.forecastFetchFails = true

        val updates = collectUpdates()
        finishUpdate()

        assertEquals(listOf(WeatherUpdate.Loading, WeatherUpdate.Unavailable), updates)
    }

    private fun TestScope.finishUpdate() {
        advanceTimeBy(UPDATE_DELAY_MS + 1)
        runCurrent()
    }

    private fun TestScope.collectUpdates(): List<WeatherUpdate> {
        val updates = mutableListOf<WeatherUpdate>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase(PLACE).toList(updates) }
        return updates
    }

    private companion object {
        const val UPDATE_DELAY_MS = 1_000L
        val PLACE = Coordinates(latitude = 25.03, longitude = 121.56)
        val SAVED_CURRENT = FakeWeatherRepository.currentConditions(temperature = 15.0)
        val FETCHED_CURRENT = FakeWeatherRepository.currentConditions()
    }
}
