package com.mindyhsu.minweather.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.mindyhsu.minweather.data.local.entity.CurrentConditionsEntity
import com.mindyhsu.minweather.data.local.entity.ForecastEntity
import com.mindyhsu.minweather.data.local.entity.ForecastSlotEntity
import com.mindyhsu.minweather.data.local.entity.ForecastWithSlots
import com.mindyhsu.minweather.data.local.entity.SavedFetch
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WeatherCacheDao {

    @Query("SELECT * FROM current_conditions WHERE placeKey = :placeKey")
    abstract fun observeCurrentConditions(placeKey: String): Flow<CurrentConditionsEntity?>

    @Query("SELECT fetchedAtEpochMillis, language FROM current_conditions WHERE placeKey = :placeKey")
    abstract suspend fun getCurrentConditionsFetch(placeKey: String): SavedFetch?

    @Upsert
    abstract suspend fun upsertCurrentConditions(currentConditions: CurrentConditionsEntity)

    @Transaction
    @Query("SELECT * FROM forecast WHERE placeKey = :placeKey")
    abstract fun observeForecast(placeKey: String): Flow<ForecastWithSlots?>

    @Query("SELECT fetchedAtEpochMillis, language FROM forecast WHERE placeKey = :placeKey")
    abstract suspend fun getForecastFetch(placeKey: String): SavedFetch?

    @Transaction
    open suspend fun replaceForecast(forecast: ForecastEntity, slots: List<ForecastSlotEntity>) {
        deleteForecast(forecast.placeKey)
        insertForecast(forecast)
        insertSlots(slots)
    }

    @Transaction
    open suspend fun deleteFetchedBefore(epochMillis: Long) {
        deleteCurrentConditionsFetchedBefore(epochMillis)
        deleteForecastsFetchedBefore(epochMillis)
    }

    @Query("DELETE FROM forecast WHERE placeKey = :placeKey")
    protected abstract suspend fun deleteForecast(placeKey: String)

    @Insert
    protected abstract suspend fun insertForecast(forecast: ForecastEntity)

    @Insert
    protected abstract suspend fun insertSlots(slots: List<ForecastSlotEntity>)

    @Query("DELETE FROM current_conditions WHERE fetchedAtEpochMillis < :epochMillis")
    protected abstract suspend fun deleteCurrentConditionsFetchedBefore(epochMillis: Long)

    @Query("DELETE FROM forecast WHERE fetchedAtEpochMillis < :epochMillis")
    protected abstract suspend fun deleteForecastsFetchedBefore(epochMillis: Long)
}
