package com.mindyhsu.minweather.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindyhsu.minweather.R
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.usecase.CurrentLocationWeather
import com.mindyhsu.minweather.domain.usecase.GetCurrentLocationWeatherUseCase
import com.mindyhsu.minweather.domain.usecase.GetWeatherUseCase
import com.mindyhsu.minweather.domain.usecase.Refresh
import com.mindyhsu.minweather.domain.usecase.SearchPlacesUseCase
import com.mindyhsu.minweather.domain.usecase.WeatherUpdate
import com.mindyhsu.minweather.domain.repository.RecentPlaceRepository
import com.mindyhsu.minweather.domain.repository.WidgetPlaceRepository
import com.mindyhsu.minweather.feature.search.PlaceSearch
import com.mindyhsu.minweather.feature.search.SearchUiState
import com.mindyhsu.minweather.feature.weather.LocationStatus
import com.mindyhsu.minweather.feature.weather.WeatherUiModel
import com.mindyhsu.minweather.feature.weather.WeatherUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

const val MINIMUM_USER_REFRESH_MS = 500L

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getCurrentLocationWeather: GetCurrentLocationWeatherUseCase,
    private val getWeather: GetWeatherUseCase,
    private val searchPlaces: SearchPlacesUseCase,
    private val recentPlaceRepository: RecentPlaceRepository,
    private val widgetPlaceRepository: WidgetPlaceRepository
) : ViewModel() {

    private val _isSearchMode = MutableStateFlow(false)
    val isSearchMode = _isSearchMode.asStateFlow()

    // --- Weather ---
    private val _weatherUiModel = MutableStateFlow<WeatherUiModel?>(null)
    private val _locationStatus = MutableStateFlow<LocationStatus?>(null)
    private val _isLoading = MutableStateFlow(false)
    private val _isWeatherUnavailable = MutableStateFlow(false)
    private val _userRefresh = MutableStateFlow(UserRefresh.Idle)

    private var lastWeatherRequest: WeatherRequest? = null
    private var observeWeatherJob: Job? = null

    val weatherUiState: StateFlow<WeatherUiState> =
        combine(
            _weatherUiModel,
            _locationStatus,
            _isLoading,
            _isWeatherUnavailable,
            _userRefresh
        ) { data, locationStatus, isLoading, isWeatherUnavailable, userRefresh ->
            WeatherUiState(
                data = data,
                locationStatus = locationStatus,
                canRefresh = !(data == null && locationStatus == LocationStatus.PermissionDenied),
                isLoading = isLoading,
                isWeatherUnavailable = isWeatherUnavailable,
                isRefreshing = userRefresh == UserRefresh.InProgress,
                refreshMessageRes = when (userRefresh) {
                    UserRefresh.Failed -> R.string.refresh_failed
                    UserRefresh.AlreadyUpToDate -> R.string.weather_up_to_date
                    UserRefresh.Idle, UserRefresh.InProgress -> null
                }
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000), // Keep active for 5s after last subscriber
            initialValue = WeatherUiState()
        )

    // --- Search ---
    private val placeSearch = PlaceSearch(searchPlaces, recentPlaceRepository, viewModelScope, _isSearchMode)
    val searchUiState: StateFlow<SearchUiState> = placeSearch.uiState

    fun enterSearchMode() {
        // Clear the text first, so the search flow never starts with old text
        placeSearch.clear()
        _isSearchMode.value = true
    }

    fun exitSearchMode() {
        _isSearchMode.value = false
        placeSearch.clear()
    }

    fun handlePermissionResult(isGranted: Boolean) {
        Timber.d("[handlePermissionResult] isGranted=$isGranted, data=${_weatherUiModel.value != null}, loading=${_isLoading.value}")
        if (!isGranted) _locationStatus.value = LocationStatus.PermissionDenied

        if (isLoadingOrWaitingForRetry()) return

        if (_weatherUiModel.value != null) {
            updateShownWeather(hasLocationPermission = isGranted)
        } else if (isGranted) {
            _locationStatus.value = null
            loadWeather(WeatherRequest.CurrentLocation)
        }
    }

    private fun isLoadingOrWaitingForRetry(): Boolean =
        _isLoading.value || _userRefresh.value == UserRefresh.InProgress || _isWeatherUnavailable.value

    private fun updateShownWeather(hasLocationPermission: Boolean) {
        val request = lastWeatherRequest ?: return
        if (request == WeatherRequest.CurrentLocation && !hasLocationPermission) return
        loadWeather(request, LoadReason.ReturnToApp)
    }

    fun retry() {
        lastWeatherRequest?.let { loadWeather(it) }
    }

    fun refresh() {
        lastWeatherRequest?.let { loadWeather(it, LoadReason.PullToRefresh) }
    }

    fun onRefreshMessageShown() {
        _userRefresh.update { if (it == UserRefresh.InProgress) it else UserRefresh.Idle }
    }

    private fun loadWeather(request: WeatherRequest, reason: LoadReason = LoadReason.ShowWeather) {
        lastWeatherRequest = request
        observeWeatherJob?.cancel()
        _userRefresh.value = if (reason == LoadReason.PullToRefresh) UserRefresh.InProgress else UserRefresh.Idle
        if (reason == LoadReason.ShowWeather) {
            _isWeatherUnavailable.value = false
            _isLoading.value = true
        }

        observeWeatherJob = viewModelScope.launch {
            Timber.i("[HomeViewModel] loading weather for ${request.logName}")
            val minimumUserRefresh =
                if (reason == LoadReason.PullToRefresh) launch { delay(MINIMUM_USER_REFRESH_MS) } else null
            when (request) {
                WeatherRequest.CurrentLocation -> getCurrentLocationWeather().collect { result ->
                    if (result.isFinished) minimumUserRefresh?.join()
                    when (result) {
                        CurrentLocationWeather.Loading -> showLoading(reason)
                        is CurrentLocationWeather.Available ->
                            showWeather(WeatherUiModel(result.report), result.refresh, reason)
                        CurrentLocationWeather.WeatherUnavailable -> showWeatherUnavailable()
                        CurrentLocationWeather.LocationOff ->
                            showLocationUnavailable(LocationStatus.LocationOff, reason)
                        CurrentLocationWeather.LocationUnavailable ->
                            showLocationUnavailable(LocationStatus.Unavailable, reason)
                    }
                }

                is WeatherRequest.SelectedPlace -> getWeather(request.place.coordinates).collect { update ->
                    if (update.isFinished) minimumUserRefresh?.join()
                    when (update) {
                        WeatherUpdate.Loading -> showLoading(reason)
                        is WeatherUpdate.Available ->
                            showWeather(WeatherUiModel(update.report, request.place), update.refresh, reason)
                        WeatherUpdate.Unavailable -> showWeatherUnavailable()
                    }
                }
            }
        }
    }

    private fun showLoading(reason: LoadReason) {
        if (reason == LoadReason.ShowWeather) _isLoading.value = true
    }

    private fun showWeather(uiModel: WeatherUiModel, refresh: Refresh, reason: LoadReason) {
        _weatherUiModel.value = uiModel
        _locationStatus.value = null
        _isWeatherUnavailable.value = false
        _isLoading.value = false
        if (refresh != Refresh.InProgress) {
            _userRefresh.value = when {
                reason != LoadReason.PullToRefresh -> UserRefresh.Idle
                refresh == Refresh.Failed -> UserRefresh.Failed
                refresh == Refresh.AlreadyUpToDate -> UserRefresh.AlreadyUpToDate
                else -> UserRefresh.Idle
            }
        }
    }

    private fun showWeatherUnavailable() {
        _weatherUiModel.value = null
        _isLoading.value = false
        _isWeatherUnavailable.value = true
        _userRefresh.value = UserRefresh.Idle
    }

    private fun showLocationUnavailable(status: LocationStatus, reason: LoadReason) {
        _isLoading.value = false
        _locationStatus.value = status
        _userRefresh.value =
            if (reason == LoadReason.PullToRefresh && _weatherUiModel.value != null) UserRefresh.Failed
            else UserRefresh.Idle
    }

    fun onSearchTextChange(text: String) = placeSearch.onQueryChange(text)

    fun onCurrentLocationClick(hasLocationPermission: Boolean) {
        exitSearchMode()
        _weatherUiModel.value = null
        if (hasLocationPermission) {
            loadWeather(WeatherRequest.CurrentLocation)
        } else {
            observeWeatherJob?.cancel()
            lastWeatherRequest = WeatherRequest.CurrentLocation
            _isLoading.value = false
            _isWeatherUnavailable.value = false
            _userRefresh.value = UserRefresh.Idle
            _locationStatus.value = LocationStatus.PermissionDenied
        }
    }

    fun showWidgetPlace() {
        exitSearchMode()
        observeWeatherJob?.cancel()
        _isLoading.value = true
        viewModelScope.launch {
            val place = widgetPlaceRepository.observeWidgetPlace().first()
            loadWeather(if (place != null) WeatherRequest.SelectedPlace(place) else WeatherRequest.CurrentLocation)
        }
    }

    fun onResultClick(item: Place) {
        viewModelScope.launch { recentPlaceRepository.addRecentPlace(item) }
        loadWeather(WeatherRequest.SelectedPlace(item))
        exitSearchMode()
    }

    private val CurrentLocationWeather.isFinished: Boolean
        get() = when (this) {
            CurrentLocationWeather.Loading -> false
            is CurrentLocationWeather.Available -> refresh != Refresh.InProgress
            CurrentLocationWeather.WeatherUnavailable,
            CurrentLocationWeather.LocationOff,
            CurrentLocationWeather.LocationUnavailable -> true
        }

    private val WeatherUpdate.isFinished: Boolean
        get() = when (this) {
            WeatherUpdate.Loading -> false
            is WeatherUpdate.Available -> refresh != Refresh.InProgress
            WeatherUpdate.Unavailable -> true
        }

    private enum class LoadReason { ShowWeather, PullToRefresh, ReturnToApp }

    private enum class UserRefresh { Idle, InProgress, Failed, AlreadyUpToDate }

    private sealed interface WeatherRequest {
        val logName: String

        data object CurrentLocation : WeatherRequest {
            override val logName = "the current location"
        }

        data class SelectedPlace(val place: Place) : WeatherRequest {
            override val logName = "a selected place"
        }
    }
}
