package com.mindyhsu.minweather.data.local

import com.mindyhsu.minweather.domain.model.Coordinates
import kotlin.math.roundToInt

// 0.01 degrees is about 1 km, so small moves of the device still find the saved weather
fun Coordinates.toCacheKey(): String {
    val latitude = (latitude * 100).roundToInt() / 100.0
    val longitude = (longitude * 100).roundToInt() / 100.0
    return "$latitude,$longitude"
}
