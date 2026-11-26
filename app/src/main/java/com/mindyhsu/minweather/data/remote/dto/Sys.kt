package com.mindyhsu.minweather.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class Sys(
    val type: Int? = null,
    val id: Int? = null,
    val country: String? = null,
    val sunrise: Long? = null,
    val sunset: Long? = null
)
