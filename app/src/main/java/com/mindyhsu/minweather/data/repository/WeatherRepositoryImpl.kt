package com.mindyhsu.minweather.data.repository

import com.mindyhsu.minweather.data.error.logFailure
import com.mindyhsu.minweather.data.local.dao.WeatherCacheDao
import com.mindyhsu.minweather.data.local.entity.ForecastEntity
import com.mindyhsu.minweather.data.local.entity.SavedFetch
import com.mindyhsu.minweather.data.local.toCacheKey
import com.mindyhsu.minweather.data.mapper.toDomain
import com.mindyhsu.minweather.data.mapper.toEntity
import com.mindyhsu.minweather.data.remote.WeatherRemoteDataSource
import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.RefreshOutcome
import com.mindyhsu.minweather.domain.model.RefreshTrigger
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

class WeatherRepositoryImpl @Inject constructor(
    private val remoteDataSource: WeatherRemoteDataSource,
    private val cacheDao: WeatherCacheDao,
    private val cachePolicy: WeatherCachePolicy,
    private val clock: Clock
) : WeatherRepository {

    private val refreshLocks = ConcurrentHashMap<String, Mutex>()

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

    override suspend fun refreshIfStale(coordinates: Coordinates, trigger: RefreshTrigger): Result<RefreshOutcome> {
        val placeKey = coordinates.toCacheKey()
        val results = refreshLocks.getOrPut(placeKey) { Mutex() }.withLock {
            fetchStaleWeather(coordinates, placeKey, trigger)
        }

        cacheDao.deleteFetchedBefore(clock.instant().minus(RETENTION).toEpochMilli())

        return results.firstOrNull { it !is Result.Success }
            ?: Result.Success(
                if (results.any { it == Result.Success(RefreshOutcome.Fetched) }) RefreshOutcome.Fetched
                else RefreshOutcome.AlreadyUpToDate
            )
    }

    private suspend fun fetchStaleWeather(
        coordinates: Coordinates,
        placeKey: String,
        trigger: RefreshTrigger
    ): List<Result<RefreshOutcome>> {
        val language = Locale.getDefault().toOpenWeatherLanguage()

        return coroutineScope {
            val current = async {
                val lastFetch = cacheDao.getCurrentConditionsFetch(placeKey)
                if (lastFetch.isUsable(language) { cachePolicy.isCurrentConditionsStale(it, trigger) }) {
                    Result.Success(RefreshOutcome.AlreadyUpToDate)
                } else {
                    fetchAndSaveCurrentConditions(coordinates, placeKey, language)
                }
            }
            val forecast = async {
                val lastFetch = cacheDao.getForecastFetch(placeKey)
                if (lastFetch.isUsable(language) { cachePolicy.isForecastStale(it, trigger) }) {
                    Result.Success(RefreshOutcome.AlreadyUpToDate)
                } else {
                    fetchAndSaveForecast(coordinates, placeKey, language)
                }
            }
            listOf(current.await(), forecast.await())
        }
    }

    private fun SavedFetch?.isUsable(language: String, isStale: (fetchedAt: Instant) -> Boolean): Boolean =
        this != null && this.language == language && !isStale(Instant.ofEpochMilli(fetchedAtEpochMillis))

    private suspend fun fetchAndSaveCurrentConditions(
        coordinates: Coordinates,
        placeKey: String,
        language: String
    ): Result<RefreshOutcome> = fetch("current conditions") {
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
    ): Result<RefreshOutcome> = fetch("forecast") {
        val forecast = remoteDataSource.fetch5DaysForecast(
            coordinates.latitude.toString(),
            coordinates.longitude.toString()
        )
        cacheDao.replaceForecast(
            forecast = ForecastEntity(placeKey, clock.instant().toEpochMilli(), language),
            slots = forecast.list.map { it.toDomain().toEntity(placeKey) }
        )
    }

    private inline fun fetch(what: String, block: () -> Unit): Result<RefreshOutcome> =
        try {
            block()
            Result.Success(RefreshOutcome.Fetched)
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
