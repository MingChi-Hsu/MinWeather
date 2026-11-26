package com.mindyhsu.minweather.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindyhsu.minweather.R
import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.repository.LocationRepository
import com.mindyhsu.minweather.domain.usecase.CurrentLocationWeather
import com.mindyhsu.minweather.domain.usecase.GetCurrentLocationWeatherUseCase
import com.mindyhsu.minweather.domain.usecase.GetWeatherUseCase
import com.mindyhsu.minweather.feature.search.SEARCH_DEBOUNCE_MS
import com.mindyhsu.minweather.feature.search.SearchUiState
import com.mindyhsu.minweather.feature.search.isLongEnoughToSearch
import com.mindyhsu.minweather.utils.emptyString
import com.mindyhsu.minweather.feature.weather.WeatherUiModel
import com.mindyhsu.minweather.feature.weather.WeatherUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getCurrentLocationWeather: GetCurrentLocationWeatherUseCase,
    private val getWeather: GetWeatherUseCase,
    // Search goes straight to the repository: a use case would only pass the call through
    private val locationRepository: LocationRepository
) : ViewModel() {

    private val _isSearchMode = MutableStateFlow(false)
    val isSearchMode = _isSearchMode.asStateFlow()

    // --- Weather ---
    private val _weatherUiModel = MutableStateFlow<WeatherUiModel?>(null)
    private val _locationDesRes = MutableStateFlow<Int?>(null)
    private val _isLoading = MutableStateFlow(false)

    val weatherUiState: StateFlow<WeatherUiState> =
        combine(
            _weatherUiModel,
            _locationDesRes,
            _isLoading
        ) { data, desRes, isLoading ->
            WeatherUiState(
                data = data,
                locationDesRes = desRes,
                isLoading = isLoading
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
    private val _recentLocations = MutableStateFlow<List<Place>>(emptyList())

    val searchUiState: StateFlow<SearchUiState> =
        combine(
            _searchQuery,
            _isSearching,
            _searchResults,
            _recentLocations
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

    private suspend fun search(text: String) {
        if (!isLongEnoughToSearch(text)) {
            _searchResults.value = emptyList()
            return
        }

        _isSearching.value = true
        try {
            when (val result = locationRepository.searchPlace(locationName = text, limit = 5)) {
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
            // Called on every ON_START, so skip if weather is already shown (e.g. a searched city) or loading
            if (_weatherUiModel.value != null || _isLoading.value) return
            _locationDesRes.value = null
            loadCurrentLocationWeather()
        } else {
            _locationDesRes.value = R.string.location_status_unable
        }
    }

    private fun loadCurrentLocationWeather() {
        viewModelScope.launch {
            _isLoading.value = true

            when (val result = getCurrentLocationWeather()) {
                is CurrentLocationWeather.Success -> _weatherUiModel.value = WeatherUiModel(result.report)
                CurrentLocationWeather.LocationUnavailable -> _locationDesRes.value = R.string.location_status_unable
                CurrentLocationWeather.WeatherUnavailable -> Timber.d("[HomeViewModel] current location weather unavailable")
            }

            _isLoading.value = false
        }
    }

    private fun loadWeather(coordinates: Coordinates, selectedLocationName: String) {
        viewModelScope.launch {
            _isLoading.value = true

            when (val result = getWeather(coordinates)) {
                is Result.Success -> _weatherUiModel.value = WeatherUiModel(result.data, selectedLocationName)
                else -> Timber.d("[HomeViewModel] weather unavailable")
            }

            _isLoading.value = false
        }
    }

    fun onSearchTextChange(text: String) {
        _searchQuery.value = text
        if (!isLongEnoughToSearch(text)) {
            _searchResults.value = emptyList()
        }
    }

    fun onResultClick(item: Place) {
        addRecent(item)
        loadWeather(
            coordinates = item.coordinates,
            selectedLocationName = listOfNotNull(item.name, item.country).joinToString(", ")
        )
        exitSearchMode()
    }

    // TODO: Implement room database to store recent searches
    private fun addRecent(location: Place) {
        _recentLocations.update {
            val list = it.toMutableList()
            list.remove(location)
            list.add(0, location)
            list.take(5)
        }
    }
}