package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.RefreshOutcome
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
        val refresh = MutableStateFlow(Refresh.InProgress)
        launch {
            val result = weatherRepository.refreshIfStale(coordinates)
            refresh.value = when {
                result !is Result.Success -> Refresh.Failed
                result.data == RefreshOutcome.AlreadyUpToDate -> Refresh.AlreadyUpToDate
                else -> Refresh.Succeeded
            }
        }

        combine(
            weatherRepository.observeSavedCurrentConditions(coordinates),
            weatherRepository.observeSavedForecast(coordinates),
            refresh
        ) { current, forecast, refreshState ->
            when {
                current != null && forecast != null -> WeatherUpdate.Available(
                    report = WeatherReport(current.conditions, forecast, current.updatedAt),
                    refresh = refreshState
                )
                // The saved weather arrives after the update succeeds, so keep loading until then
                refreshState == Refresh.Failed -> WeatherUpdate.Unavailable
                else -> WeatherUpdate.Loading
            }
        }
            .distinctUntilChanged()
            .collect { send(it) }
    }
}

enum class Refresh { InProgress, Succeeded, AlreadyUpToDate, Failed }

sealed interface WeatherUpdate {
    data object Loading : WeatherUpdate
    data class Available(val report: WeatherReport, val refresh: Refresh) : WeatherUpdate
    data object Unavailable : WeatherUpdate
}
