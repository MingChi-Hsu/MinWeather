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
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class GetWeatherUseCaseTest {

    // The update takes a while, like a real network request
    private val repository = FakeWeatherRepository().apply { refreshDelayMs = UPDATE_DELAY_MS }
    private val useCase = GetWeatherUseCase(repository)

    @Test
    fun `shows the saved weather before the update ends`() = runTest {
        repository.save(PLACE, SAVED_CURRENT, emptyList(), SAVED_AT)

        val updates = collectUpdates()
        runCurrent()

        assertEquals(listOf(available(SAVED_REPORT, Refresh.InProgress)), updates)
    }

    @Test
    fun `shows the updated weather once the update ends`() = runTest {
        repository.save(PLACE, SAVED_CURRENT, emptyList(), SAVED_AT)

        val updates = collectUpdates()
        finishUpdate()

        assertEquals(available(FETCHED_REPORT, Refresh.Succeeded), updates.last())
    }

    @Test
    fun `the weather says when it was saved`() = runTest {
        repository.save(PLACE, SAVED_CURRENT, emptyList(), SAVED_AT)

        val updates = collectUpdates()
        runCurrent()

        assertEquals(SAVED_AT, (updates.single() as WeatherUpdate.Available).report.updatedAt)
    }

    @Test
    fun `a forced update fetches even when the saved weather is recent`() = runTest {
        repository.save(PLACE, SAVED_CURRENT, emptyList(), SAVED_AT)

        collectUpdates(forceRefresh = true)
        finishUpdate()

        assertEquals(1, repository.forcedRefreshCalls)
    }

    @Test
    fun `a normal update only fetches stale weather`() = runTest {
        repository.save(PLACE, SAVED_CURRENT, emptyList(), SAVED_AT)

        collectUpdates()
        finishUpdate()

        assertEquals(0, repository.forcedRefreshCalls)
    }

    @Test
    fun `is loading until the update ends when nothing is saved`() = runTest {
        val updates = collectUpdates()
        finishUpdate()

        assertEquals(WeatherUpdate.Loading, updates.first())
        assertEquals(available(FETCHED_REPORT, Refresh.Succeeded), updates.last())
    }

    @Test
    fun `is unavailable when nothing is saved and the update fails`() = runTest {
        repository.currentConditionsFetchFails = true

        val updates = collectUpdates()
        finishUpdate()

        assertEquals(listOf(WeatherUpdate.Loading, WeatherUpdate.Unavailable), updates)
    }

    @Test
    fun `keeps the saved weather and reports the failure when the update fails`() = runTest {
        repository.save(PLACE, SAVED_CURRENT, emptyList(), SAVED_AT)
        repository.currentConditionsFetchFails = true
        repository.forecastFetchFails = true

        val updates = collectUpdates()
        finishUpdate()

        assertEquals(
            listOf(available(SAVED_REPORT, Refresh.InProgress), available(SAVED_REPORT, Refresh.Failed)),
            updates
        )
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

    private fun TestScope.collectUpdates(forceRefresh: Boolean = false): List<WeatherUpdate> {
        val updates = mutableListOf<WeatherUpdate>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase(PLACE, forceRefresh).toList(updates) }
        return updates
    }

    private fun available(report: WeatherReport, refresh: Refresh) = WeatherUpdate.Available(report, refresh)

    private companion object {
        const val UPDATE_DELAY_MS = 1_000L
        val PLACE = Coordinates(latitude = 25.03, longitude = 121.56)
        val SAVED_CURRENT = FakeWeatherRepository.currentConditions(temperature = 15.0)
        val FETCHED_CURRENT = FakeWeatherRepository.currentConditions()
        val SAVED_AT: Instant = Instant.parse("2026-12-14T08:00:00Z")
        val SAVED_REPORT = WeatherReport(SAVED_CURRENT, emptyList(), SAVED_AT)
        val FETCHED_REPORT = WeatherReport(FETCHED_CURRENT, emptyList(), Instant.EPOCH)
    }
}
