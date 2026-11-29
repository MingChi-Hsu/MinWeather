package com.mindyhsu.minweather.utils

import com.mindyhsu.minweather.common.NetworkConstants.WEATHER_ICON_URL
import kotlin.math.roundToInt

fun Double.toTemperatureString() = roundToInt().toString()

fun Double.toPercentage(decimalPlaces: Int = 0) = "%.${decimalPlaces}f%%".format(this * 100)

fun String.toUrl() = if (this.isNotBlank()) String.format(WEATHER_ICON_URL, this) else emptyString()

fun emptyString() = ""