package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.RefreshOutcome
import com.mindyhsu.minweather.domain.model.RefreshTrigger
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.fake.FakeWeatherRepository
import com.mindyhsu.minweather.fake.FakeWidgetPlaceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test

class RefreshWidgetWeatherUseCaseTest {

    private val weatherRepository = FakeWeatherRepository()
    private val refreshWidgetWeather =
        RefreshWidgetWeatherUseCase(FakeWidgetPlaceRepository(TAIPEI), weatherRepository)

    @Test
    fun `refreshes the weather of the widget place`() = runTest {
        assertEquals(Result.Success(RefreshOutcome.Fetched), refreshWidgetWeather(RefreshTrigger.InApp))

        assertNotNull(weatherRepository.observeSavedForecast(TAIPEI.coordinates).first())
    }

    @Test
    fun `passes on what triggered the refresh`() = runTest {
        refreshWidgetWeather(RefreshTrigger.Background)

        assertEquals(RefreshTrigger.Background, weatherRepository.lastRefreshTrigger)
    }

    @Test
    fun `with no widget place, fetches nothing`() = runTest {
        val refreshWidgetWeather = RefreshWidgetWeatherUseCase(FakeWidgetPlaceRepository(), weatherRepository)

        assertEquals(Result.Success(RefreshOutcome.AlreadyUpToDate), refreshWidgetWeather(RefreshTrigger.InApp))

        assertEquals(0, weatherRepository.refreshCalls)
    }

    @Test
    fun `reports a failed refresh`() = runTest {
        weatherRepository.forecastFetchFails = true

        assertFalse(refreshWidgetWeather(RefreshTrigger.InApp) is Result.Success)
    }

    private companion object {
        val TAIPEI = Place(name = "Taipei", country = "TW", coordinates = Coordinates(25.04, 121.56))
    }
}
