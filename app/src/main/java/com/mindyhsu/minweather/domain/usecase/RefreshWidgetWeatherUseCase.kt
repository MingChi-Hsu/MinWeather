package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.RefreshOutcome
import com.mindyhsu.minweather.domain.model.RefreshTrigger
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.repository.WeatherRepository
import com.mindyhsu.minweather.domain.repository.WidgetPlaceRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class RefreshWidgetWeatherUseCase @Inject constructor(
    private val widgetPlaceRepository: WidgetPlaceRepository,
    private val weatherRepository: WeatherRepository
) {
    suspend operator fun invoke(trigger: RefreshTrigger): Result<RefreshOutcome> {
        val place = widgetPlaceRepository.observeWidgetPlace().first()
            ?: return Result.Success(RefreshOutcome.AlreadyUpToDate)
        return weatherRepository.refreshIfStale(place.coordinates, trigger)
    }
}
