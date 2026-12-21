package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.CurrentConditions
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.WeatherSlot
import com.mindyhsu.minweather.fake.FakeClock
import com.mindyhsu.minweather.fake.FakeWeatherRepository
import com.mindyhsu.minweather.fake.FakeWidgetPlaceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant

class GetWidgetWeatherUseCaseTest {

    private val clock = FakeClock()
    private val weatherRepository = FakeWeatherRepository()
    private val widgetPlaceRepository = FakeWidgetPlaceRepository(TAIPEI)
    private val useCase = GetWidgetWeatherUseCase(widgetPlaceRepository, weatherRepository, clock)

    @Test
    fun `with no chosen place, asks to choose one`() = runTest {
        val useCase = GetWidgetWeatherUseCase(FakeWidgetPlaceRepository(), weatherRepository, clock)

        assertEquals(WidgetWeather.NoPlace, useCase().first())
    }

    @Test
    fun `a place with nothing saved fetches its weather once and shows it`() = runTest {
        weatherRepository.fetchedCurrentConditions = currentConditions(observedAt = clock.now, temperature = 12.0)
        weatherRepository.fetchedForecast = listOf(slot(clock.now + hours(1), temperature = 15.0))

        val weather = useCase().first { it !is WidgetWeather.Loading }

        assertEquals(WidgetWeather.Available(TAIPEI, temperature = 12.0, icon = "01d"), weather)
        assertEquals(1, weatherRepository.refreshCalls)
    }

    @Test
    fun `a place with saved weather shows it without fetching`() = runTest {
        saveWeather(current = currentConditions(observedAt = clock.now, temperature = 12.0))

        useCase().first { it !is WidgetWeather.Loading }

        assertEquals(0, weatherRepository.refreshCalls)
    }

    @Test
    fun `failing to fetch a place with nothing saved asks for an update`() = runTest {
        weatherRepository.forecastFetchFails = true

        assertEquals(WidgetWeather.NeedsUpdate(TAIPEI), useCase().first { it !is WidgetWeather.Loading })
    }

    @Test
    fun `a fetch that takes too long asks for an update`() = runTest {
        weatherRepository.fetchedForecast = listOf(slot(clock.now + hours(1), temperature = 15.0))
        weatherRepository.refreshDelayMs = 60_000

        assertEquals(WidgetWeather.NeedsUpdate(TAIPEI), useCase().first { it !is WidgetWeather.Loading })
    }

    @Test
    fun `right after an update, shows the current conditions instead of the next slot`() = runTest {
        saveWeather(current = currentConditions(observedAt = clock.now - minutes(10), temperature = 12.0))

        assertEquals(12.0, availableTemperature(), 0.0)
    }

    @Test
    fun `once a later slot has started, shows that slot`() = runTest {
        saveWeather(current = currentConditions(observedAt = clock.now - minutes(10), temperature = 12.0))
        clock.advanceBy(hours(2))

        assertEquals(15.0, availableTemperature(), 0.0)
    }

    @Test
    fun `with no current conditions and no slot started yet, shows the first slot`() = runTest {
        saveWeather(current = null)

        assertEquals(15.0, availableTemperature(), 0.0)
    }

    @Test
    fun `choosing another place shows that place`() = runTest {
        val reading = Place(name = "Reading", country = "GB", coordinates = Coordinates(51.45, -0.97))
        saveWeather(current = currentConditions(observedAt = clock.now, temperature = 12.0), place = reading)

        widgetPlaceRepository.setWidgetPlace(reading)

        assertEquals(reading, (useCase().first() as WidgetWeather.Available).place)
    }

    private suspend fun availableTemperature() =
        (useCase().first { it !is WidgetWeather.Loading } as WidgetWeather.Available).temperature

    private fun saveWeather(current: CurrentConditions?, place: Place = TAIPEI) {
        weatherRepository.save(
            place.coordinates,
            current,
            listOf(
                slot(clock.now + hours(1), temperature = 15.0),
                slot(clock.now + hours(4), temperature = 18.0)
            )
        )
    }

    private fun currentConditions(observedAt: Instant, temperature: Double) =
        FakeWeatherRepository.currentConditions(time = observedAt, temperature = temperature).copy(icon = "01d")

    private fun slot(time: Instant, temperature: Double) = WeatherSlot(
        time = time,
        icon = "02d",
        temperature = temperature,
        minTemperature = temperature,
        maxTemperature = temperature,
        precipitationChance = null
    )

    private fun hours(hours: Long) = Duration.ofHours(hours)

    private fun minutes(minutes: Long) = Duration.ofMinutes(minutes)

    private companion object {
        val TAIPEI = Place(name = "Taipei", country = "TW", coordinates = Coordinates(25.04, 121.56))
    }
}
