package com.mindyhsu.minweather.data.remote

import android.annotation.SuppressLint
import android.location.Location
import android.location.LocationManager
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.mindyhsu.minweather.data.error.logFailure
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.data.remote.dto.LocationInfo
import javax.inject.Inject
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds

class LocationDataSourceImpl @Inject constructor(
    private val locationClient: FusedLocationProviderClient,
    private val locationManager: LocationManager,
    private val apiService: WeatherApiService
) : LocationDataSource {

    override fun isLocationEnabled(): Boolean = LocationManagerCompat.isLocationEnabled(locationManager)

    override suspend fun getCurrentLocation(): Result<Location> =
        // The location task may never complete (e.g. permission granted while the app is running),
        // so time out instead of waiting forever
        withTimeoutOrNull(LOCATION_TIMEOUT_MILLIS.milliseconds) { requestCurrentLocation() }
            ?: Result.Fail("Location request timed out")

    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocation(): Result<Location> =
        suspendCancellableCoroutine { continuation ->
            val cancellationTokenSource = CancellationTokenSource()
            // Stop the location request if the calling coroutine is cancelled
            continuation.invokeOnCancellation { cancellationTokenSource.cancel() }

            // Unlike lastLocation, getCurrentLocation still returns a location when there is no cached one
            locationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cancellationTokenSource.token
            )
                .addOnSuccessListener { location ->
                    if (location != null) {
                        continuation.resume(Result.Success(location))
                    } else {
                        continuation.resume(Result.Fail("Location is null"))
                    }
                }
                .addOnFailureListener {
                    logFailure("[LocationDataSourceImpl] getting the current location failed", it)
                    continuation.resume(Result.Error(it))
                }
                .addOnCanceledListener {
                    if (continuation.isActive) {
                        continuation.resume(Result.Fail("Location request cancelled"))
                    }
                }
        }

    override suspend fun fetchLocationInfo(
        locationName: String,
        limit: Int?
    ): List<LocationInfo> {
        return apiService.getGeocoding(locationName, limit)
    }

    companion object {
        private const val LOCATION_TIMEOUT_MILLIS = 10_000L
    }
}