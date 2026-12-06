package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.model.WeatherReport
import com.mindyhsu.minweather.domain.repository.WeatherRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

class GetWeatherUseCase @Inject constructor(
    private val weatherRepository: WeatherRepository
) {
    operator fun invoke(coordinates: Coordinates): Flow<WeatherUpdate> = channelFlow {
        val updateFailed = MutableStateFlow(false)
        launch {
            updateFailed.value = weatherRepository.refreshIfStale(coordinates) !is Result.Success
        }

        combine(
            weatherRepository.observeSavedCurrentConditions(coordinates),
            weatherRepository.observeSavedForecast(coordinates),
            updateFailed
        ) { current, forecast, failed ->
            when {
                current != null && forecast != null -> WeatherUpdate.Available(WeatherReport(current, forecast))
                // The saved weather arrives after the update succeeds, so keep loading until then
                failed -> WeatherUpdate.Unavailable
                else -> WeatherUpdate.Loading
            }
        }
            .distinctUntilChanged()
            .collect { send(it) }
    }
}

sealed interface WeatherUpdate {
    data object Loading : WeatherUpdate
    data class Available(val report: WeatherReport) : WeatherUpdate
    data object Unavailable : WeatherUpdate
}
