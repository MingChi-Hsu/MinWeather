package com.mindyhsu.minweather.data.repository

import com.mindyhsu.minweather.data.error.logFailure
import com.mindyhsu.minweather.data.local.dao.WeatherCacheDao
import com.mindyhsu.minweather.data.local.entity.ForecastEntity
import com.mindyhsu.minweather.data.local.toCacheKey
import com.mindyhsu.minweather.data.mapper.toDomain
import com.mindyhsu.minweather.data.mapper.toEntity
import com.mindyhsu.minweather.data.remote.WeatherRemoteDataSource
import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.model.SavedCurrentConditions
import com.mindyhsu.minweather.domain.model.WeatherSlot
import com.mindyhsu.minweather.domain.repository.WeatherRepository
import com.mindyhsu.minweather.utils.toOpenWeatherLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Locale
import javax.inject.Inject

class WeatherRepositoryImpl @Inject constructor(
    private val remoteDataSource: WeatherRemoteDataSource,
    private val cacheDao: WeatherCacheDao,
    private val cachePolicy: WeatherCachePolicy,
    private val clock: Clock
) : WeatherRepository {

    override fun observeSavedCurrentConditions(coordinates: Coordinates): Flow<SavedCurrentConditions?> =
        cacheDao.observeCurrentConditions(coordinates.toCacheKey()).map { saved ->
            saved?.let { SavedCurrentConditions(it.toDomain(), Instant.ofEpochMilli(it.fetchedAtEpochMillis)) }
        }

    override fun observeSavedForecast(coordinates: Coordinates): Flow<List<WeatherSlot>?> =
        cacheDao.observeForecast(coordinates.toCacheKey()).map { saved ->
            saved?.slots
                ?.map { it.toDomain() }
                ?.sortedBy { it.time }
                ?.takeIf { cachePolicy.isWorthShowing(it) }
        }

    override suspend fun refreshIfStale(coordinates: Coordinates): Result<Unit> =
        update(coordinates, onlyIfStale = true)

    override suspend fun refresh(coordinates: Coordinates): Result<Unit> =
        update(coordinates, onlyIfStale = false)

    private suspend fun update(coordinates: Coordinates, onlyIfStale: Boolean): Result<Unit> {
        val placeKey = coordinates.toCacheKey()
        val language = Locale.getDefault().toOpenWeatherLanguage()

        val results = coroutineScope {
            val current = async {
                val fetchedAt = cacheDao.getCurrentConditionsFetchedAt(placeKey)?.let(Instant::ofEpochMilli)
                if (onlyIfStale && fetchedAt != null && !cachePolicy.isCurrentConditionsStale(fetchedAt)) {
                    Result.Success(Unit)
                } else {
                    fetchAndSaveCurrentConditions(coordinates, placeKey, language)
                }
            }
            val forecast = async {
                val fetchedAt = cacheDao.getForecastFetchedAt(placeKey)?.let(Instant::ofEpochMilli)
                if (onlyIfStale && fetchedAt != null && !cachePolicy.isForecastStale(fetchedAt)) {
                    Result.Success(Unit)
                } else {
                    fetchAndSaveForecast(coordinates, placeKey, language)
                }
            }
            listOf(current.await(), forecast.await())
        }

        cacheDao.deleteFetchedBefore(clock.instant().minus(RETENTION).toEpochMilli())

        return results.firstOrNull { it !is Result.Success } ?: Result.Success(Unit)
    }

    private suspend fun fetchAndSaveCurrentConditions(
        coordinates: Coordinates,
        placeKey: String,
        language: String
    ): Result<Unit> = fetch("current conditions") {
        val weather = remoteDataSource.fetchCurrentWeather(
            coordinates.latitude.toString(),
            coordinates.longitude.toString()
        )
        cacheDao.upsertCurrentConditions(weather.toDomain().toEntity(placeKey, clock.instant(), language))
    }

    private suspend fun fetchAndSaveForecast(
        coordinates: Coordinates,
        placeKey: String,
        language: String
    ): Result<Unit> = fetch("forecast") {
        val forecast = remoteDataSource.fetch5DaysForecast(
            coordinates.latitude.toString(),
            coordinates.longitude.toString()
        )
        cacheDao.replaceForecast(
            forecast = ForecastEntity(placeKey, clock.instant().toEpochMilli(), language),
            slots = forecast.list.map { it.toDomain().toEntity(placeKey) }
        )
    }

    private inline fun fetch(what: String, block: () -> Unit): Result<Unit> =
        try {
            block()
            Result.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logFailure("[WeatherRepositoryImpl] fetching $what failed", e)
            Result.Error(e)
        }

    private companion object {
        val RETENTION: Duration = Duration.ofDays(7)
    }
}
