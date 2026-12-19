package com.mindyhsu.minweather.domain.model

import java.time.Instant

data class SavedCurrentConditions(
    val conditions: CurrentConditions,
    val updatedAt: Instant
)
