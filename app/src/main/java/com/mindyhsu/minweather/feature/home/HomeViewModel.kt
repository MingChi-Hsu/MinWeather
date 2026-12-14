package com.mindyhsu.minweather.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindyhsu.minweather.R
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.usecase.CurrentLocationWeather
import com.mindyhsu.minweather.domain.usecase.GetCurrentLocationWeatherUseCase
import com.mindyhsu.minweather.domain.usecase.GetWeatherUseCase
import com.mindyhsu.minweather.domain.usecase.Refresh
import com.mindyhsu.minweather.domain.usecase.SearchPlacesUseCase
import com.mindyhsu.minweather.domain.usecase.WeatherUpdate
import com.mindyhsu.minweather.domain.repository.RecentPlaceRepository
import com.mindyhsu.minweather.feature.search.SEARCH_DEBOUNCE_MS
import com.mindyhsu.minweather.feature.search.SearchUiState
import com.mindyhsu.minweather.utils.emptyString
import com.mindyhsu.minweather.feature.weather.WeatherUiModel
import com.mindyhsu.minweather.feature.weather.WeatherUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getCurrentLocationWeather: GetCurrentLocationWeatherUseCase,
    private val getWeather: GetWeatherUseCase,
    private val searchPlaces: SearchPlacesUseCase,
    private val recentPlaceRepository: RecentPlaceRepository
) : ViewModel() {

    private val _isSearchMode = MutableStateFlow(false)
    val isSearchMode = _isSearchMode.asStateFlow()

    // --- Weather ---
    private val _weatherUiModel = MutableStateFlow<WeatherUiModel?>(null)
    private val _locationDesRes = MutableStateFlow<Int?>(null)
    private val _isLoading = MutableStateFlow(false)
    private val _isWeatherUnavailable = MutableStateFlow(false)
    private val _userRefresh = MutableStateFlow(UserRefresh())

    private var lastWeatherRequest: WeatherRequest? = null
    private var weatherJob: Job? = null

    val weatherUiState: StateFlow<WeatherUiState> =
        combine(
            _weatherUiModel,
            _locationDesRes,
            _isLoading,
            _isWeatherUnavailable,
            _userRefresh
        ) { data, desRes, isLoading, isWeatherUnavailable, userRefresh ->
            WeatherUiState(
                data = data,
                locationDesRes = desRes,
                isLoading = isLoading,
                isWeatherUnavailable = isWeatherUnavailable,
                isRefreshing = userRefresh.inProgress,
                showRefreshFailed = userRefresh.failed
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000), // Keep active for 5s after last subscriber
            initialValue = WeatherUiState()
        )

    // --- Search ---
    private val _searchQuery = MutableStateFlow(emptyString())
    private val _isSearching = MutableStateFlow(false)
    private val _searchResults = MutableStateFlow<List<Place>>(emptyList())

    val searchUiState: StateFlow<SearchUiState> =
        combine(
            _searchQuery,
            _isSearching,
            _searchResults,
            recentPlaceRepository.observeRecentPlaces()
        ) { query, searching, results, recent ->
            SearchUiState(
                query = query,
                isSearching = searching,
                results = results,
                recent = recent
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000), // Keep active for 5s after last subscriber
            initialValue = SearchUiState()
        )

    init {
        observeSearchQuery()
    }

    // Search after the user stops typing, and only for text long enough to be a place name.
    // Leaving search mode cancels a pending search; new text cancels a search still in flight.
    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    private fun observeSearchQuery() {
        _isSearchMode
            .flatMapLatest { inSearch ->
                if (!inSearch) emptyFlow()
                else _searchQuery
                    .debounce(SEARCH_DEBOUNCE_MS.milliseconds)
                    .distinctUntilChanged()
                    .mapLatest { text -> search(text) }
            }
            .launchIn(viewModelScope)
    }

    // Text too short to search comes back as no places, which also clears the results
    private suspend fun search(text: String) {
        _isSearching.value = true
        try {
            when (val result = searchPlaces(text)) {
                is Result.Success -> _searchResults.value = result.data
                is Result.Error -> Timber.d("[HomeViewModel] search result error")
                is Result.Fail -> Timber.d("[HomeViewModel] search result fail")
                is Result.Loading -> Timber.d("[HomeViewModel] search loading")
            }
        } finally {
            _isSearching.value = false
        }
    }

    fun enterSearchMode() {
        // Clear the text first, so the search flow never starts with old text
        _searchQuery.value = emptyString()
        _searchResults.value = emptyList()
        _isSearchMode.value = true
    }

    fun exitSearchMode() {
        _isSearchMode.value = false
        _searchQuery.value = emptyString()
        _searchResults.value = emptyList()
    }

    fun handlePermissionResult(isGranted: Boolean) {
        Timber.d("[handlePermissionResult] isGranted=$isGranted, data=${_weatherUiModel.value != null}, loading=${_isLoading.value}")
        if (isGranted) {
            // Called on every ON_START, so skip if weather is already shown (e.g. a searched city),
            // loading, or failed with a retry button on screen
            if (_weatherUiModel.value != null || _isLoading.value || _isWeatherUnavailable.value ||
                _userRefresh.value.inProgress
            ) return
            _locationDesRes.value = null
            loadWeather(WeatherRequest.CurrentLocation)
        } else {
            _locationDesRes.value = R.string.location_status_unable
        }
    }

    fun retry() {
        lastWeatherRequest?.let { loadWeather(it) }
    }

    fun refresh() {
        lastWeatherRequest?.let { loadWeather(it, isUserRefresh = true) }
    }

    fun onRefreshFailureShown() {
        _userRefresh.value = _userRefresh.value.copy(failed = false)
    }

    // Never completes: the screen follows the saved weather until the next request cancels it.
    // A pull to refresh keeps what is on screen and shows its own indicator instead of the loading screen
    private fun loadWeather(request: WeatherRequest, isUserRefresh: Boolean = false) {
        lastWeatherRequest = request
        weatherJob?.cancel()
        _userRefresh.value = UserRefresh(inProgress = isUserRefresh)
        if (!isUserRefresh) {
            _isWeatherUnavailable.value = false
            _isLoading.value = true
        }

        weatherJob = viewModelScope.launch {
            Timber.i("[HomeViewModel] loading weather for ${request.logName}")
            when (request) {
                WeatherRequest.CurrentLocation -> getCurrentLocationWeather(forceRefresh = isUserRefresh).collect { result ->
                    when (result) {
                        CurrentLocationWeather.Loading -> showLoading(isUserRefresh)
                        is CurrentLocationWeather.Available ->
                            showWeather(WeatherUiModel(result.report), result.refresh, isUserRefresh)
                        CurrentLocationWeather.WeatherUnavailable -> showWeatherUnavailable()
                        CurrentLocationWeather.LocationUnavailable -> showLocationUnavailable(isUserRefresh)
                    }
                }

                is WeatherRequest.SelectedPlace -> getWeather(request.place.coordinates, forceRefresh = isUserRefresh).collect { update ->
                    when (update) {
                        WeatherUpdate.Loading -> showLoading(isUserRefresh)
                        is WeatherUpdate.Available ->
                            showWeather(WeatherUiModel(update.report, request.place), update.refresh, isUserRefresh)
                        WeatherUpdate.Unavailable -> showWeatherUnavailable()
                    }
                }
            }
        }
    }

    private fun showLoading(isUserRefresh: Boolean) {
        if (!isUserRefresh) _isLoading.value = true
    }

    private fun showWeather(uiModel: WeatherUiModel, refresh: Refresh, isUserRefresh: Boolean) {
        _weatherUiModel.value = uiModel
        _locationDesRes.value = null
        _isWeatherUnavailable.value = false
        _isLoading.value = false
        if (refresh != Refresh.InProgress) {
            _userRefresh.value = UserRefresh(failed = isUserRefresh && refresh == Refresh.Failed)
        }
    }

    // Clears the previous place's weather, so it is not mistaken for the place that failed
    private fun showWeatherUnavailable() {
        _weatherUiModel.value = null
        _isLoading.value = false
        _isWeatherUnavailable.value = true
        _userRefresh.value = UserRefresh()
    }

    // Weather already on screen stays, so a failed pull to refresh only says it could not update
    private fun showLocationUnavailable(isUserRefresh: Boolean) {
        _isLoading.value = false
        _locationDesRes.value = R.string.location_status_unable
        _userRefresh.value = UserRefresh(failed = isUserRefresh && _weatherUiModel.value != null)
    }

    fun onSearchTextChange(text: String) {
        _searchQuery.value = text
        if (!searchPlaces.canSearch(text)) {
            _searchResults.value = emptyList()
        }
    }

    fun onResultClick(item: Place) {
        viewModelScope.launch { recentPlaceRepository.addRecentPlace(item) }
        loadWeather(WeatherRequest.SelectedPlace(item))
        exitSearchMode()
    }

    private data class UserRefresh(val inProgress: Boolean = false, val failed: Boolean = false)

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
