package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.CurrentConditions
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.model.WeatherSlot
import com.mindyhsu.minweather.domain.repository.WeatherRepository
import com.mindyhsu.minweather.domain.repository.WidgetPlaceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

class GetWidgetWeatherUseCase @Inject constructor(
    private val widgetPlaceRepository: WidgetPlaceRepository,
    private val weatherRepository: WeatherRepository,
    private val clock: Clock
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<WidgetWeather> =
        widgetPlaceRepository.observeWidgetPlace().flatMapLatest { place ->
            if (place == null) flowOf(WidgetWeather.NoPlace) else weatherAt(place)
        }

    private fun weatherAt(place: Place): Flow<WidgetWeather> = channelFlow {
        val firstFetchFailed = MutableStateFlow(false)
        launch {
            if (weatherRepository.observeSavedForecast(place.coordinates).first() == null) {
                val result = withTimeoutOrNull(FETCH_TIMEOUT_MILLIS.milliseconds) {
                    weatherRepository.refreshIfStale(place.coordinates)
                }
                firstFetchFailed.value = result !is Result.Success
            }
        }

        combine(
            weatherRepository.observeSavedCurrentConditions(place.coordinates),
            weatherRepository.observeSavedForecast(place.coordinates),
            firstFetchFailed
        ) { saved, forecast, fetchFailed ->
            when {
                forecast == null && fetchFailed -> WidgetWeather.NeedsUpdate(place)
                forecast == null -> WidgetWeather.Loading(place)
                else -> weatherNow(saved?.conditions, forecast, clock.instant())
                    .let { (temperature, icon) -> WidgetWeather.Available(place, temperature, icon) }
            }
        }.distinctUntilChanged().collect { send(it) }
    }

    private data class WeatherNow(val temperature: Double, val icon: String?)

    private fun weatherNow(current: CurrentConditions?, forecast: List<WeatherSlot>, now: Instant): WeatherNow {
        val startedSlot = forecast.lastOrNull { !it.time.isAfter(now) }
        return when {
            current != null && (startedSlot == null || !current.time.isBefore(startedSlot.time)) ->
                WeatherNow(current.temperature, current.icon)
            startedSlot != null -> WeatherNow(startedSlot.temperature, startedSlot.icon)
            else -> forecast.first().let { WeatherNow(it.temperature, it.icon) }
        }
    }

    private companion object {
        const val FETCH_TIMEOUT_MILLIS = 10_000L
    }
}

sealed interface WidgetWeather {
    data object NoPlace : WidgetWeather
    data class Loading(val place: Place) : WidgetWeather
    data class NeedsUpdate(val place: Place) : WidgetWeather
    data class Available(val place: Place, val temperature: Double, val icon: String?) : WidgetWeather
}
