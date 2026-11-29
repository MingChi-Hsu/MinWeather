package com.mindyhsu.minweather.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class Coordinator(
    val lon: Double,
    val lat: Double
)
