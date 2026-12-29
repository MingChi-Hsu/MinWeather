package com.mindyhsu.minweather.data.mapper

import com.mindyhsu.minweather.data.remote.dto.CurrentWeather
import com.mindyhsu.minweather.data.remote.dto.ForecastItem
import com.mindyhsu.minweather.data.remote.dto.Main
import com.mindyhsu.minweather.data.remote.dto.Sys
import com.mindyhsu.minweather.data.remote.dto.Weather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class WeatherMapperTest {

    @Test
    fun `current weather converts Kelvin to Celsius`() {
        val conditions = currentWeather(main = main(temp = 283.15, feelsLike = 281.15, min = 280.15, max = 285.15)).toDomain()

        assertEquals(10.0, conditions.temperature, DELTA)
        assertEquals(8.0, conditions.feelsLike, DELTA)
        assertEquals(7.0, conditions.minTemperatureAcrossCity, DELTA)
        assertEquals(12.0, conditions.maxTemperatureAcrossCity, DELTA)
    }

    @Test
    fun `current weather keeps the place's time and UTC offset`() {
        val conditions = currentWeather(dt = 1_800_000_000, timezone = 8 * 3600, sunrise = 1_799_990_000).toDomain()

        assertEquals(Instant.ofEpochSecond(1_800_000_000), conditions.time)
        assertEquals(ZoneOffset.ofHours(8), conditions.utcOffset)
        assertEquals(Instant.ofEpochSecond(1_799_990_000), conditions.sunrise)
    }

    @Test
    fun `current weather takes the description and icon from the first weather entry`() {
        val conditions = currentWeather(
            weather = listOf(Weather(description = "light rain", icon = "10d"), Weather(description = "mist", icon = "50d"))
        ).toDomain()

        assertEquals("light rain", conditions.description)
        assertEquals("10d", conditions.icon)
    }

    @Test
    fun `current weather leaves missing optional fields empty`() {
        val conditions = currentWeather(weather = emptyList()).toDomain()

        assertNull(conditions.description)
        assertNull(conditions.icon)
        assertNull(conditions.sunrise)
        assertNull(conditions.windSpeedMetresPerSecond)
    }

    @Test
    fun `forecast item becomes a slot in Celsius`() {
        val slot = ForecastItem(
            dt = 1_800_000_000,
            main = main(temp = 283.15, min = 280.15, max = 285.15),
            weather = listOf(Weather(icon = "01d")),
            pop = 0.4
        ).toDomain()

        assertEquals(Instant.ofEpochSecond(1_800_000_000), slot.time)
        assertEquals(10.0, slot.temperature, DELTA)
        assertEquals(7.0, slot.minTemperature, DELTA)
        assertEquals(12.0, slot.maxTemperature, DELTA)
        assertEquals("01d", slot.icon)
        assertEquals(0.4, slot.precipitationChance!!, DELTA)
    }

    // --- Helpers ---

    private fun currentWeather(
        main: Main = main(temp = 283.15),
        dt: Long = 0,
        timezone: Int = 0,
        sunrise: Long? = null,
        weather: List<Weather> = emptyList()
    ) = CurrentWeather(
        main = main,
        dt = dt,
        timezone = timezone,
        weather = weather,
        sys = sunrise?.let { Sys(sunrise = it) }
    )

    private fun main(temp: Double, feelsLike: Double = temp, min: Double = temp, max: Double = temp) =
        Main(temp = temp, feelsLike = feelsLike, tempMin = min, tempMax = max)

    private companion object {
        const val DELTA = 0.0001
    }
}
