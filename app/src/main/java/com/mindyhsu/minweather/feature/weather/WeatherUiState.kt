package com.mindyhsu.minweather.feature.weather

data class WeatherUiState(
    val data: WeatherUiModel? = null,
    val locationStatus: LocationStatus? = null,
    val isLoading: Boolean = false,
    val isWeatherUnavailable: Boolean = false,
    val canRefresh: Boolean = true,
    val isRefreshing: Boolean = false,
    val refreshMessageRes: Int? = null
)
