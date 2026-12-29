package com.mindyhsu.minweather.data.mapper

import com.mindyhsu.minweather.domain.model.CurrentConditions
import com.mindyhsu.minweather.domain.model.WeatherSlot
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class CacheMapperTest {

    @Test
    fun `current conditions come back unchanged from the cache`() {
        val current = CurrentConditions(
            time = Instant.ofEpochSecond(1_000),
            utcOffset = ZoneOffset.ofHours(8),
            cityName = "Taipei",
            country = "TW",
            description = "clear sky",
            icon = "01d",
            temperature = 20.5,
            feelsLike = 21.5,
            minTemperatureAcrossCity = 18.5,
            maxTemperatureAcrossCity = 23.5,
            humidityPercent = 70,
            windSpeedMetresPerSecond = 3.5,
            visibilityMetres = 10_000,
            sunrise = Instant.ofEpochSecond(2_000),
            sunset = Instant.ofEpochSecond(3_000)
        )

        val entity = current.toEntity(placeKey = "25.03,121.56", fetchedAt = Instant.EPOCH, language = "en")

        assertEquals(current, entity.toDomain())
    }

    @Test
    fun `forecast slots come back unchanged from the cache`() {
        val slot = WeatherSlot(
            time = Instant.ofEpochSecond(1_000),
            icon = "10n",
            temperature = 20.5,
            minTemperature = 18.5,
            maxTemperature = 23.5,
            precipitationChance = 0.4
        )

        assertEquals(slot, slot.toEntity(placeKey = "25.03,121.56").toDomain())
    }
}
