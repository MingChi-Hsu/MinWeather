package com.mindyhsu.minweather.domain.model

data class WeatherReport(
    val current: CurrentConditions,
    val forecast: List<WeatherSlot>
)
