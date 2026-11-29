package com.mindyhsu.minweather.feature.search

import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.utils.emptyString

data class SearchUiState(
    val query: String = emptyString(),
    val isSearching: Boolean = false,
    val results: List<Place> = emptyList(),
    val recent: List<Place> = emptyList()
)
