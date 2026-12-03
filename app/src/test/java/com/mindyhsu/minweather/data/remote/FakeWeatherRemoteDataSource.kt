package com.mindyhsu.minweather.data.remote

import com.mindyhsu.minweather.data.remote.dto.CurrentWeather
import com.mindyhsu.minweather.data.remote.dto.Forecast
import com.mindyhsu.minweather.data.remote.dto.ForecastItem
import com.mindyhsu.minweather.data.remote.dto.Main
import java.io.IOException

class FakeWeatherRemoteDataSource : WeatherRemoteDataSource {

    var currentWeather = currentWeather(tempKelvin = 293.15)
    var forecast = forecast(slotTimesEpochSeconds = listOf(1_764_547_200L, 1_764_558_000L))
    var isOffline = false

    override suspend fun fetchCurrentWeather(latitude: String, longitude: String): CurrentWeather {
        if (isOffline) throw IOException("Offline")
        return currentWeather
    }

    override suspend fun fetch5DaysForecast(latitude: String, longitude: String): Forecast {
        if (isOffline) throw IOException("Offline")
        return forecast
    }

    companion object {
        fun currentWeather(tempKelvin: Double) = CurrentWeather(
            main = main(tempKelvin),
            dt = 1_764_547_200L,
            timezone = 28_800,
            name = "Taipei"
        )

        fun forecast(slotTimesEpochSeconds: List<Long>) = Forecast(
            list = slotTimesEpochSeconds.map { ForecastItem(dt = it, main = main(293.15)) }
        )

        private fun main(tempKelvin: Double) =
            Main(temp = tempKelvin, feelsLike = tempKelvin, tempMin = tempKelvin, tempMax = tempKelvin)
    }
}
