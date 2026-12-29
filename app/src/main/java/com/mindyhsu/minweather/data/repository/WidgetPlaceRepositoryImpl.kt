package com.mindyhsu.minweather.data.repository

import com.mindyhsu.minweather.data.local.dao.WidgetPlaceDao
import com.mindyhsu.minweather.data.mapper.toDomain
import com.mindyhsu.minweather.data.mapper.toWidgetPlaceEntity
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.repository.WidgetPlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class WidgetPlaceRepositoryImpl @Inject constructor(
    private val widgetPlaceDao: WidgetPlaceDao
) : WidgetPlaceRepository {

    override fun observeWidgetPlace(): Flow<Place?> = widgetPlaceDao.observe().map { it?.toDomain() }

    override suspend fun setWidgetPlace(place: Place) {
        widgetPlaceDao.upsert(place.toWidgetPlaceEntity())
    }

    override suspend fun clearWidgetPlace() {
        widgetPlaceDao.deleteAll()
    }
}
