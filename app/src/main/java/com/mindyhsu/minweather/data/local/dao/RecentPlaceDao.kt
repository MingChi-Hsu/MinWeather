package com.mindyhsu.minweather.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.mindyhsu.minweather.data.local.entity.RecentPlaceEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RecentPlaceDao {

    @Query("SELECT * FROM recent_place ORDER BY usedAtEpochMillis DESC")
    abstract fun observeRecentPlaces(): Flow<List<RecentPlaceEntity>>

    @Transaction
    open suspend fun addAndKeepNewest(place: RecentPlaceEntity, keep: Int) {
        upsert(place)
        deleteAllButNewest(keep)
    }

    @Upsert
    protected abstract suspend fun upsert(place: RecentPlaceEntity)

    @Query(
        "DELETE FROM recent_place WHERE coordinatesKey NOT IN " +
            "(SELECT coordinatesKey FROM recent_place ORDER BY usedAtEpochMillis DESC LIMIT :keep)"
    )
    protected abstract suspend fun deleteAllButNewest(keep: Int)
}
