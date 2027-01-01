package com.mindyhsu.minweather.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mindyhsu.minweather.data.local.MinWeatherDatabase
import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.RefreshOutcome
import com.mindyhsu.minweather.domain.model.RefreshTrigger
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.fake.FakeClock
import com.mindyhsu.minweather.data.remote.FakeWeatherRemoteDataSource
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class WeatherRepositoryImplTest {

    private lateinit var database: MinWeatherDatabase
    private val remote = FakeWeatherRemoteDataSource()
    private val clock = FakeClock()
    private lateinit var repository: WeatherRepositoryImpl
    private val originalLocale = Locale.getDefault()

    @Before
    fun setUp() {
        Locale.setDefault(Locale.UK)
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MinWeatherDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = WeatherRepositoryImpl(
            remoteDataSource = remote,
            cacheDao = database.weatherCacheDao(),
            cachePolicy = WeatherCachePolicy(clock),
            clock = clock
        )
    }

    @After
    fun tearDown() {
        database.close()
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `refreshing saves the weather in degrees Celsius`() = runTest {
        repository.refreshIfStale(TAIPEI_101)

        assertEquals(20.0, repository.observeSavedCurrentConditions(TAIPEI_101).first()!!.conditions.temperature, 0.001)
        assertEquals(2, repository.observeSavedForecast(TAIPEI_101).first()!!.size)
    }

    @Test
    fun `weather saved for a place can be read from about 100 m away`() = runTest {
        repository.refreshIfStale(TAIPEI_101)

        assertNotNull(repository.observeSavedCurrentConditions(NEAR_TAIPEI_101).first())
        assertNotNull(repository.observeSavedForecast(NEAR_TAIPEI_101).first())
    }

    @Test
    fun `a failed refresh keeps the saved weather and reports the failure`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        clock.advanceBy(Duration.ofHours(1).plusMillis(1))
        remote.isOffline = true

        val result = repository.refreshIfStale(TAIPEI_101)

        assertFalse(result is Result.Success)
        assertNotNull(repository.observeSavedCurrentConditions(TAIPEI_101).first())
        assertNotNull(repository.observeSavedForecast(TAIPEI_101).first())
    }

    @Test
    fun `a new forecast replaces every slot of the old one`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        clock.advanceBy(Duration.ofHours(1).plusMillis(1))
        val newSlotTime = FakeWeatherRemoteDataSource.epochSecondsAfterStart(hours = 6)
        remote.forecast = FakeWeatherRemoteDataSource.forecast(slotTimesEpochSeconds = listOf(newSlotTime))

        repository.refreshIfStale(TAIPEI_101)

        val slotTimes = repository.observeSavedForecast(TAIPEI_101).first()!!.map { it.time }
        assertEquals(listOf(Instant.ofEpochSecond(newSlotTime)), slotTimes)
    }

    @Test
    fun `weather fetched within 10 minutes is not fetched again`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        clock.advanceBy(Duration.ofMinutes(10))
        remote.currentWeather = FakeWeatherRemoteDataSource.currentWeather(tempKelvin = 303.15)
        remote.forecast = FakeWeatherRemoteDataSource.forecast(
            slotTimesEpochSeconds = listOf(FakeWeatherRemoteDataSource.epochSecondsAfterStart(hours = 6))
        )

        repository.refreshIfStale(TAIPEI_101)

        assertEquals(20.0, repository.observeSavedCurrentConditions(TAIPEI_101).first()!!.conditions.temperature, 0.001)
        assertEquals(2, repository.observeSavedForecast(TAIPEI_101).first()!!.size)
    }

    @Test
    fun `refreshing weather fetched within 10 minutes reports it is already up to date`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        clock.advanceBy(Duration.ofMinutes(10))

        assertEquals(Result.Success(RefreshOutcome.AlreadyUpToDate), repository.refreshIfStale(TAIPEI_101))
    }

    @Test
    fun `refreshing the same place twice at the same time fetches it once`() = runTest {
        remote.fetchDelayMs = 1_000

        val outcomes = List(2) { async { repository.refreshIfStale(TAIPEI_101) } }.awaitAll()

        assertEquals(
            listOf(Result.Success(RefreshOutcome.Fetched), Result.Success(RefreshOutcome.AlreadyUpToDate)),
            outcomes
        )
        assertEquals(1, remote.currentWeatherCalls)
        assertEquals(1, remote.forecastCalls)
    }

    @Test
    fun `refreshing reports a fetch even when only the current conditions were stale`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        clock.advanceBy(Duration.ofMinutes(10).plusMillis(1))

        assertEquals(Result.Success(RefreshOutcome.Fetched), repository.refreshIfStale(TAIPEI_101))
    }

    @Test
    fun `refreshing reports a fetch even when only the forecast was stale`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        clock.advanceBy(Duration.ofMinutes(55))
        repository.refreshIfStale(TAIPEI_101)
        clock.advanceBy(Duration.ofMinutes(6))

        assertEquals(Result.Success(RefreshOutcome.Fetched), repository.refreshIfStale(TAIPEI_101))
    }

    @Test
    fun `after switching to Traditional Chinese, weather saved in English is fetched again`() = runTest {
        repository.refreshIfStale(TAIPEI_101)

        Locale.setDefault(Locale.TAIWAN)
        repository.refreshIfStale(TAIPEI_101)

        assertEquals(2, remote.currentWeatherCalls)
        assertEquals(2, remote.forecastCalls)
    }

    @Test
    fun `switching between languages that both show weather in English does not fetch it again`() = runTest {
        Locale.setDefault(Locale.JAPAN)
        repository.refreshIfStale(TAIPEI_101)

        Locale.setDefault(Locale.FRANCE)
        repository.refreshIfStale(TAIPEI_101)

        assertEquals(1, remote.currentWeatherCalls)
        assertEquals(1, remote.forecastCalls)
    }

    @Test
    fun `failing to fetch weather in the new language keeps the weather in the old one`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        remote.isOffline = true

        Locale.setDefault(Locale.TAIWAN)
        repository.refreshIfStale(TAIPEI_101)

        assertNotNull(repository.observeSavedCurrentConditions(TAIPEI_101).first())
        assertNotNull(repository.observeSavedForecast(TAIPEI_101).first())
    }

    @Test
    fun `saved weather says when it was fetched`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        val fetchedAt = clock.instant()
        clock.advanceBy(Duration.ofMinutes(5))

        assertEquals(fetchedAt, repository.observeSavedCurrentConditions(TAIPEI_101).first()!!.updatedAt)
    }

    @Test
    fun `after more than 10 minutes only the current conditions are fetched again`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        clock.advanceBy(Duration.ofMinutes(10).plusMillis(1))
        remote.currentWeather = FakeWeatherRemoteDataSource.currentWeather(tempKelvin = 303.15)
        remote.forecast = FakeWeatherRemoteDataSource.forecast(
            slotTimesEpochSeconds = listOf(FakeWeatherRemoteDataSource.epochSecondsAfterStart(hours = 6))
        )

        repository.refreshIfStale(TAIPEI_101)

        assertEquals(30.0, repository.observeSavedCurrentConditions(TAIPEI_101).first()!!.conditions.temperature, 0.001)
        assertEquals(2, repository.observeSavedForecast(TAIPEI_101).first()!!.size)
    }

    @Test
    fun `two hour old weather is refetched in the app but not in the background`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        clock.advanceBy(Duration.ofHours(2))

        assertEquals(
            Result.Success(RefreshOutcome.AlreadyUpToDate),
            repository.refreshIfStale(TAIPEI_101, RefreshTrigger.Background)
        )
        assertEquals(Result.Success(RefreshOutcome.Fetched), repository.refreshIfStale(TAIPEI_101))
    }

    @Test
    fun `a saved forecast whose slots are all over counts as having no forecast`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        clock.advanceBy(Duration.ofDays(1))

        assertNull(repository.observeSavedForecast(TAIPEI_101).first())
        assertNotNull(repository.observeSavedCurrentConditions(TAIPEI_101).first())
    }

    @Test
    fun `weather not updated for more than 7 days is deleted`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        clock.advanceBy(Duration.ofDays(7).plusMillis(1))

        repository.refreshIfStale(TAICHUNG)

        assertNull(repository.observeSavedCurrentConditions(TAIPEI_101).first())
        assertNull(repository.observeSavedForecast(TAIPEI_101).first())
        assertEquals(0, countRows("forecast_slot WHERE placeKey = '25.03,121.56'"))
        assertNotNull(repository.observeSavedCurrentConditions(TAICHUNG).first())
    }

    @Test
    fun `weather updated exactly 7 days ago is kept`() = runTest {
        repository.refreshIfStale(TAIPEI_101)
        clock.advanceBy(Duration.ofDays(7))

        repository.refreshIfStale(TAICHUNG)

        assertNotNull(repository.observeSavedCurrentConditions(TAIPEI_101).first())
    }

    private fun countRows(tableAndCondition: String): Int =
        database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $tableAndCondition").use {
            it.moveToFirst()
            it.getInt(0)
        }

    private companion object {
        val TAIPEI_101 = Coordinates(latitude = 25.0337, longitude = 121.5645)
        val NEAR_TAIPEI_101 = Coordinates(latitude = 25.0345, longitude = 121.5638)
        val TAICHUNG = Coordinates(latitude = 24.1477, longitude = 120.6736)
    }
}
