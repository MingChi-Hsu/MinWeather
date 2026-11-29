package com.mindyhsu.minweather.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RainAndSnow(
    @SerialName("1h") val oneHour: Double? = null
)
