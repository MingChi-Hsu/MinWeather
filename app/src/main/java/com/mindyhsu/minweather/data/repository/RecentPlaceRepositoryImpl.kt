package com.mindyhsu.minweather.data.repository

import com.mindyhsu.minweather.data.local.dao.RecentPlaceDao
import com.mindyhsu.minweather.data.mapper.toDomain
import com.mindyhsu.minweather.data.mapper.toEntity
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.repository.RecentPlaceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

class RecentPlaceRepositoryImpl @Inject constructor(
    private val recentPlaceDao: RecentPlaceDao,
    private val clock: Clock
) : RecentPlaceRepository {

    override fun observeRecentPlaces(): Flow<List<Place>> =
        recentPlaceDao.observeRecentPlaces().map { places -> places.map { it.toDomain() } }

    override suspend fun addRecentPlace(place: Place) {
        recentPlaceDao.addAndKeepNewest(place.toEntity(usedAt = clock.instant()), keep = MAX_RECENT_PLACES)
    }

    private companion object {
        const val MAX_RECENT_PLACES = 5
    }
}
