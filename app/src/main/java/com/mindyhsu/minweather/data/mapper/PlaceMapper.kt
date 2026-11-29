package com.mindyhsu.minweather.data.mapper

import com.mindyhsu.minweather.data.remote.dto.LocationInfo
import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Place

fun LocationInfo.toDomain() = Place(
    name = name,
    localNames = localNames.orEmpty(),
    state = state,
    country = country,
    coordinates = Coordinates(latitude = lat, longitude = lon)
)
