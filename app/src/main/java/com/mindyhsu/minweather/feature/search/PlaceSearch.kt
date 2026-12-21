package com.mindyhsu.minweather.feature.search

import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.repository.RecentPlaceRepository
import com.mindyhsu.minweather.domain.usecase.SearchPlacesUseCase
import com.mindyhsu.minweather.utils.emptyString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import timber.log.Timber
import kotlin.time.Duration.Companion.milliseconds

class PlaceSearch(
    private val searchPlaces: SearchPlacesUseCase,
    recentPlaceRepository: RecentPlaceRepository,
    scope: CoroutineScope,
    isActive: Flow<Boolean>
) {
    private val query = MutableStateFlow(emptyString())
    private val isSearching = MutableStateFlow(false)
    private val results = MutableStateFlow<List<Place>>(emptyList())

    val uiState: StateFlow<SearchUiState> =
        combine(
            query,
            isSearching,
            results,
            recentPlaceRepository.observeRecentPlaces()
        ) { query, searching, results, recent ->
            SearchUiState(
                query = query,
                isSearching = searching,
                results = results,
                recent = recent
            )
        }.stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SearchUiState()
        )

    init {
        observeQuery(isActive, scope)
    }

    fun onQueryChange(text: String) {
        query.value = text
        if (!searchPlaces.canSearch(text)) {
            results.value = emptyList()
        }
    }

    fun clear() {
        query.value = emptyString()
        results.value = emptyList()
    }

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    private fun observeQuery(isActive: Flow<Boolean>, scope: CoroutineScope) {
        isActive
            .flatMapLatest { active ->
                if (!active) emptyFlow()
                else query
                    .debounce(SEARCH_DEBOUNCE_MS.milliseconds)
                    .distinctUntilChanged()
                    .mapLatest { text -> search(text) }
            }
            .launchIn(scope)
    }

    private suspend fun search(text: String) {
        isSearching.value = true
        try {
            when (val result = searchPlaces(text)) {
                is Result.Success -> results.value = result.data
                is Result.Error -> Timber.d("[PlaceSearch] search result error")
                is Result.Fail -> Timber.d("[PlaceSearch] search result fail")
                is Result.Loading -> Timber.d("[PlaceSearch] search loading")
            }
        } finally {
            isSearching.value = false
        }
    }
}
