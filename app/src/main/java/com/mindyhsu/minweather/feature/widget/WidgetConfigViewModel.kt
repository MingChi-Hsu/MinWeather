package com.mindyhsu.minweather.feature.widget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.repository.RecentPlaceRepository
import com.mindyhsu.minweather.domain.repository.WidgetPlaceRepository
import com.mindyhsu.minweather.domain.usecase.SearchPlacesUseCase
import com.mindyhsu.minweather.feature.search.PlaceSearch
import com.mindyhsu.minweather.feature.search.SearchUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

@HiltViewModel
class WidgetConfigViewModel @Inject constructor(
    searchPlaces: SearchPlacesUseCase,
    private val recentPlaceRepository: RecentPlaceRepository,
    private val widgetPlaceRepository: WidgetPlaceRepository
) : ViewModel() {

    private val placeSearch = PlaceSearch(searchPlaces, recentPlaceRepository, viewModelScope, isActive = flowOf(true))
    val searchUiState: StateFlow<SearchUiState> = placeSearch.uiState

    fun onSearchTextChange(text: String) = placeSearch.onQueryChange(text)

    suspend fun choosePlace(place: Place) {
        widgetPlaceRepository.setWidgetPlace(place)
        recentPlaceRepository.addRecentPlace(place)
    }
}
