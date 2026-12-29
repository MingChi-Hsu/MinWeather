package com.mindyhsu.minweather.data.remote

import com.mindyhsu.minweather.data.remote.dto.CurrentWeather
import com.mindyhsu.minweather.data.remote.dto.Forecast
import com.mindyhsu.minweather.data.remote.dto.ForecastItem
import com.mindyhsu.minweather.data.remote.dto.Main
import com.mindyhsu.minweather.fake.FakeClock
import kotlinx.coroutines.delay
import java.io.IOException
import java.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class FakeWeatherRemoteDataSource : WeatherRemoteDataSource {

    var currentWeather = currentWeather(tempKelvin = 293.15)
    var forecast = forecast(slotTimesEpochSeconds = listOf(epochSecondsAfterStart(hours = 0), epochSecondsAfterStart(hours = 3)))
    var isOffline = false
    var fetchDelayMs = 0L

    var currentWeatherCalls = 0
        private set
    var forecastCalls = 0
        private set

    override suspend fun fetchCurrentWeather(latitude: String, longitude: String): CurrentWeather {
        currentWeatherCalls++
        delay(fetchDelayMs.milliseconds)
        if (isOffline) throw IOException("Offline")
        return currentWeather
    }

    override suspend fun fetch5DaysForecast(latitude: String, longitude: String): Forecast {
        forecastCalls++
        delay(fetchDelayMs.milliseconds)
        if (isOffline) throw IOException("Offline")
        return forecast
    }

    companion object {
        fun currentWeather(tempKelvin: Double) = CurrentWeather(
            main = main(tempKelvin),
            dt = FakeClock.START.epochSecond,
            timezone = 28_800,
            name = "Taipei"
        )

        fun forecast(slotTimesEpochSeconds: List<Long>) = Forecast(
            list = slotTimesEpochSeconds.map { ForecastItem(dt = it, main = main(293.15)) }
        )

        fun epochSecondsAfterStart(hours: Long) = FakeClock.START.plus(Duration.ofHours(hours)).epochSecond

        private fun main(tempKelvin: Double) =
            Main(temp = tempKelvin, feelsLike = tempKelvin, tempMin = tempKelvin, tempMax = tempKelvin)
    }
}
