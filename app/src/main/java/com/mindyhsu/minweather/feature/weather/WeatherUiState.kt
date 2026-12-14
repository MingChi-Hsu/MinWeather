package com.mindyhsu.minweather.feature.weather

data class WeatherUiState(
    val data: WeatherUiModel? = null,
    val locationDesRes: Int? = null,
    val isLoading: Boolean = false,
    val isWeatherUnavailable: Boolean = false,
    val isRefreshing: Boolean = false,
    val showRefreshFailed: Boolean = false
)
