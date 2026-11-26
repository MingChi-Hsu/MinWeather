package com.mindyhsu.minweather.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class Pod(
    val pod: String? = null // (n - night, d - day)
)
