package com.mindyhsu.minweather.feature.weather

import com.mindyhsu.minweather.domain.model.CurrentConditions
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.WeatherReport
import com.mindyhsu.minweather.utils.DateTimeFormats
import com.mindyhsu.minweather.utils.toTemperatureString
import com.mindyhsu.minweather.utils.toUrl
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.util.Locale
import kotlin.math.abs

data class WeatherUiModel(
    val report: WeatherReport,
    // The place the user picked in search. The weather's own city name is the nearest city
    // to the coordinates, which can differ from the place the user chose
    val selectedPlace: Place? = null
) {
    val current: CurrentConditions get() = report.current

    // Times are shown in the place's local time, not the device's
    private fun Instant.toLocalDateTime(): LocalDateTime =
        atOffset(current.utcOffset).toLocalDateTime()

    fun getNow() = current.time.toLocalDateTime()

    // In the device's time zone, unlike the place's times: it says when this phone last got the weather
    fun getUpdatedTime(locale: Locale, now: ZonedDateTime): String {
        val updated = report.updatedAt.atZone(now.zone)
        val time = updated.format(DateTimeFormats.time(locale))
        return if (updated.toLocalDate() == now.toLocalDate()) time
        else "${updated.format(DateTimeFormats.shortDate(locale))} $time"
    }

    // Takes the locale from the screen, so the name follows the device language as soon as it changes
    fun getLocationName(locale: Locale): String {
        val parts = selectedPlace?.let { listOfNotNull(it.localizedName(locale), it.country) }
            ?: listOfNotNull(current.cityName, current.country)
        return parts.filter { it.isNotBlank() }.joinToString(", ")
    }

    fun getSunriseDateTime() = current.sunrise?.toLocalDateTime()

    fun getSunsetDateTime() = current.sunset?.toLocalDateTime()

    fun getIconUrl() = current.icon?.toUrl().orEmpty()

    fun getPrecipitationChance() = report.forecast.firstOrNull()?.precipitationChance

    fun getNext24HForecast(locale: Locale): List<Forecast24HUiModel> {
        val hourFormatter = DateTimeFormats.time(locale)
        val now = getNow()
        val end = now.plusDays(1)

        return report.forecast
            .map {
                it to it.time.toLocalDateTime()
            }.takeWhile { (_, dt) ->
                dt.isBefore(end)
            }.map { (slot, dt) ->
                Forecast24HUiModel(
                    timeStr = dt.format(hourFormatter),
                    icon = slot.icon?.toUrl().orEmpty(),
                    tempStr = slot.temperature.toTemperatureString()
                )
            }
    }

    fun getNext5DForecast(locale: Locale): List<Forecast5DUiModel> {
        val dateFormatter = DateTimeFormats.shortDate(locale)
        val dayOfWeekFormatter = DateTimeFormats.dayOfWeek(locale)
        val today = getNow().toLocalDate()

        return report.forecast
            .map {
                it to it.time.toLocalDateTime()
            }.filter { (_, dt) ->
                dt.toLocalDate().isAfter(today)
            }.groupBy { (_, dt) ->
                dt.toLocalDate()
            }.map { (_, slots) ->
                // The slot closest to midday represents the day's weather (icon and temperature)
                val (midday, middayDt) = slots.minBy { (_, dt) -> abs(dt.hour - MIDDAY_HOUR) }
                // The min and max of a single slot only describe that slot,
                // so the daily high and low come from all slots of the day
                Forecast5DUiModel(
                    dateStr = middayDt.format(dateFormatter),
                    dayOfWeek = middayDt.format(dayOfWeekFormatter),
                    icon = midday.icon?.toUrl().orEmpty(),
                    tempStr = midday.temperature.toTemperatureString(),
                    minTempStr = slots.minOf { (slot, _) -> slot.minTemperature }.toTemperatureString(),
                    maxTempStr = slots.maxOf { (slot, _) -> slot.maxTemperature }.toTemperatureString()
                )
            }
    }

    private companion object {
        const val MIDDAY_HOUR = 12
    }
}
