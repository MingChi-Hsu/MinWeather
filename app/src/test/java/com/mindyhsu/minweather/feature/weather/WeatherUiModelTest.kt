package com.mindyhsu.minweather.feature.weather

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.WeatherReport
import com.mindyhsu.minweather.domain.model.WeatherSlot
import com.mindyhsu.minweather.fake.FakeWeatherRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Locale

/**
 * Characterisation tests: they record how WeatherUiModel behaves today,
 * so the Clean Architecture refactor can be checked against them.
 */
class WeatherUiModelTest {

    private val utc = ZoneOffset.UTC
    private val taipei = ZoneOffset.ofHours(8)

    // Friday 13 November 2026, 09:00 local time
    private val now = LocalDateTime.of(2026, 11, 13, 9, 0)

    // --- getLocationName() ---

    @Test
    fun `location name is the place picked in search when there is one`() {
        val model = weatherUiModel(
            name = "Song",
            country = "TW",
            selectedPlace = place(name = "Zhongli District", country = "TW")
        )

        assertEquals("Zhongli District, TW", model.getLocationName(Locale.UK))
    }

    @Test
    fun `location name of a picked place is in the device language`() {
        val model = weatherUiModel(
            selectedPlace = place(name = "Taipei", country = "TW", localNames = mapOf("zh" to "臺北市"))
        )

        assertEquals("臺北市, TW", model.getLocationName(Locale.TRADITIONAL_CHINESE))
    }

    @Test
    fun `location name falls back to the weather's city and country`() {
        val model = weatherUiModel(name = "London", country = "GB")

        assertEquals("London, GB", model.getLocationName(Locale.UK))
    }

    @Test
    fun `location name skips a blank city name`() {
        val model = weatherUiModel(name = "", country = "GB")

        assertEquals("GB", model.getLocationName(Locale.UK))
    }

    @Test
    fun `location name is empty when the weather has no city or country`() {
        val model = weatherUiModel(name = null, country = null)

        assertEquals("", model.getLocationName(Locale.UK))
    }

    // --- getNext24HForecast() ---

    @Test
    fun `24-hour forecast usually has 8 slots`() {
        // At 09:20 the next slot is 12:00, and 09:00 tomorrow is still within 24 hours
        val model = weatherUiModel(
            now = LocalDateTime.of(2026, 11, 13, 9, 20),
            forecastItems = slots(now.toLocalDate(), 12, 15, 18, 21) +
                    slots(now.toLocalDate().plusDays(1), 0, 3, 6, 9, 12)
        )

        val hours = model.getNext24HForecast(Locale.UK)

        assertEquals(8, hours.size)
        assertEquals("12:00", hours.first().timeStr)
        assertEquals("09:00", hours.last().timeStr)
    }

    @Test
    fun `24-hour forecast leaves out a slot exactly 24 hours later`() {
        // At exactly 09:00, 09:00 tomorrow is not before the 24-hour end, so it is left out
        val model = weatherUiModel(
            forecastItems = slots(now.toLocalDate(), 12, 15, 18, 21) +
                    slots(now.toLocalDate().plusDays(1), 0, 3, 6, 9, 12)
        )

        val hours = model.getNext24HForecast(Locale.UK)

        assertEquals(7, hours.size)
        assertEquals("06:00", hours.last().timeStr)
    }

    // --- getUpdatedTime() ---

    @Test
    fun `updated time today shows only the time`() {
        val model = weatherUiModel(updatedAt = Instant.parse("2026-11-13T07:42:00Z"))

        val updated = model.getUpdatedTime(Locale.UK, ZonedDateTime.of(now, utc))

        assertEquals("07:42", updated)
    }

    @Test
    fun `updated time before today also shows the date`() {
        val model = weatherUiModel(updatedAt = Instant.parse("2026-11-12T15:42:00Z"))

        val updated = model.getUpdatedTime(Locale.TRADITIONAL_CHINESE, ZonedDateTime.of(now, utc))

        assertEquals("11/12 下午3:42", updated)
    }

    @Test
    fun `updated time is in the device's time zone, not the place's`() {
        val model = weatherUiModel(offset = utc, updatedAt = Instant.parse("2026-11-12T23:42:00Z"))

        val updated = model.getUpdatedTime(Locale.UK, ZonedDateTime.of(now, taipei))

        assertEquals("07:42", updated)
    }

    // --- getTodayHighLow() ---

    @Test
    fun `today's high and low come from today's forecast and the temperature now`() {
        val today = now.toLocalDate()
        val model = weatherUiModel(
            temperature = 10.0,
            forecastItems = listOf(
                item(today.atTime(12, 0), temp = 12.0, min = 11.0, max = 13.0),
                item(today.atTime(15, 0), temp = 15.0, min = 13.0, max = 16.0),
                item(today.plusDays(1).atTime(3, 0), temp = 3.0, min = 2.0, max = 20.0)
            )
        )

        assertEquals(TemperatureRange(low = 10.0, high = 16.0), model.getTodayHighLow())
    }

    @Test
    fun `with no forecast left today, the high and low are the next day's`() {
        val tomorrow = now.toLocalDate().plusDays(1)
        val model = weatherUiModel(
            now = now.toLocalDate().atTime(22, 30),
            temperature = 10.0,
            forecastItems = listOf(
                item(tomorrow.atTime(0, 0), temp = 6.0, min = 5.0, max = 6.0),
                item(tomorrow.atTime(12, 0), temp = 13.0, min = 12.0, max = 14.0),
                item(tomorrow.plusDays(1).atTime(12, 0), temp = 20.0, min = 19.0, max = 21.0)
            )
        )

        assertEquals(TemperatureRange(low = 5.0, high = 14.0), model.getTodayHighLow())
    }

    @Test
    fun `today's high and low follow the place's date, not UTC`() {
        val taipei = ZoneOffset.ofHours(8)
        val model = weatherUiModel(
            now = LocalDateTime.of(2026, 11, 13, 23, 0),
            offset = taipei,
            temperature = 10.0,
            forecastItems = listOf(
                item(LocalDateTime.of(2026, 11, 13, 23, 0), taipei, temp = 9.0, min = 8.0, max = 9.0),
                item(LocalDateTime.of(2026, 11, 14, 2, 0), taipei, temp = 1.0, min = 0.0, max = 1.0)
            )
        )

        assertEquals(TemperatureRange(low = 8.0, high = 10.0), model.getTodayHighLow())
    }

    @Test
    fun `with no forecast, the high and low are the temperature now`() {
        val model = weatherUiModel(temperature = 10.0, forecastItems = emptyList())

        assertEquals(TemperatureRange(low = 10.0, high = 10.0), model.getTodayHighLow())
    }

    // --- getNext5DForecast() ---

    @Test
    fun `5-day forecast leaves out today and has one row per day`() {
        val model = weatherUiModel(
            forecastItems = slots(now.toLocalDate(), 12, 15, 18, 21) +
                slots(now.toLocalDate().plusDays(1), 0, 3, 6, 9, 12, 15, 18, 21) +
                slots(now.toLocalDate().plusDays(2), 0, 3, 6, 9, 12, 15, 18, 21)
        )

        val days = model.getNext5DForecast(Locale.UK)

        assertEquals(listOf("14/11", "15/11"), days.map { it.dateStr })
    }

    @Test
    fun `5-day forecast takes the daily high and low from all slots of the day`() {
        val tomorrow = now.toLocalDate().plusDays(1)
        val model = weatherUiModel(
            forecastItems = listOf(
                item(tomorrow.atTime(3, 0), temp = 6.0, min = 5.0, max = 7.0),
                item(tomorrow.atTime(12, 0), temp = 12.0, min = 11.0, max = 13.0),
                item(tomorrow.atTime(15, 0), temp = 14.0, min = 13.0, max = 16.0)
            )
        )

        val day = model.getNext5DForecast(Locale.UK).single()

        assertEquals("5", day.minTempStr)
        assertEquals("16", day.maxTempStr)
    }

    @Test
    fun `5-day forecast uses the slot nearest midday for the icon and temperature`() {
        // Forecast slots are fixed at 00, 03 ... 21 UTC. For example, in Taipei (UTC+8) they fall on
        // 02, 05 ... 23 local time, so there is no 12 o'clock slot and 11 o'clock is the nearest
        val tomorrow = now.toLocalDate().plusDays(1)
        val model = weatherUiModel(
            offset = taipei,
            forecastItems = listOf(2, 5, 8, 11, 14, 17, 20, 23).map { hour ->
                item(
                    tomorrow.atTime(hour, 0),
                    offset = taipei,
                    temp = hour.toDouble(),
                    icon = if (hour == 11) "10d" else "01n"
                )
            }
        )

        val day = model.getNext5DForecast(Locale.TRADITIONAL_CHINESE).single()

        assertEquals("11", day.tempStr)
        assertTrue(day.icon.endsWith("10d@2x.png"))
    }

    // --- Helpers ---

    private fun weatherUiModel(
        now: LocalDateTime = this.now,
        offset: ZoneOffset = utc,
        name: String? = "London",
        country: String? = "GB",
        temperature: Double = 10.0,
        forecastItems: List<WeatherSlot> = emptyList(),
        selectedPlace: Place? = null,
        updatedAt: Instant = now.toInstant(offset)
    ) = WeatherUiModel(
        report = WeatherReport(
            current = FakeWeatherRepository.currentConditions(
                time = now.toInstant(offset),
                utcOffset = offset,
                cityName = name,
                country = country,
                temperature = temperature
            ),
            forecast = forecastItems,
            updatedAt = updatedAt
        ),
        selectedPlace = selectedPlace
    )

    private fun place(name: String, country: String, localNames: Map<String, String> = emptyMap()) =
        Place(name = name, localNames = localNames, country = country, coordinates = Coordinates(0.0, 0.0))

    private fun slots(date: LocalDate, vararg hours: Int) =
        hours.map { item(date.atTime(it, 0), temp = 10.0) }

    // Temperatures are in degrees Celsius
    private fun item(
        dateTime: LocalDateTime,
        offset: ZoneOffset = utc,
        temp: Double,
        min: Double = temp,
        max: Double = temp,
        icon: String = "01d"
    ) = WeatherSlot(
        time = dateTime.toInstant(offset),
        icon = icon,
        temperature = temp,
        minTemperature = min,
        maxTemperature = max,
        precipitationChance = null
    )
}
