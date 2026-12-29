package com.mindyhsu.minweather.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mindyhsu.minweather.R
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.feature.search.SearchScreen
import com.mindyhsu.minweather.feature.weather.LocationStatus
import com.mindyhsu.minweather.feature.search.SearchUiState
import com.mindyhsu.minweather.feature.weather.WeatherScreen
import com.mindyhsu.minweather.feature.weather.WeatherUiState
import com.mindyhsu.minweather.ui.EmptyState
import com.mindyhsu.minweather.ui.LoadingOverlay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    isSearchMode: Boolean,
    weatherUiState: WeatherUiState,
    onFabClick: () -> Unit,
    searchUiState: SearchUiState,
    onSearchTextChange: (String) -> Unit,
    onExitSearchMode: () -> Unit,
    onSearchResultClick: (Place) -> Unit,
    onCurrentLocationClick: () -> Unit,
    onRetry: () -> Unit,
    onAllowLocationPermission: () -> Unit,
    onTurnOnLocation: () -> Unit,
    onRefresh: () -> Unit,
    onRefreshMessageShown: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val refreshMessage = weatherUiState.refreshMessageRes?.let { stringResource(id = it) }
    LaunchedEffect(refreshMessage) {
        if (refreshMessage != null) {
            snackbarHostState.showSnackbar(refreshMessage)
            onRefreshMessageShown()
        }
    }

    // Using Scaffold now to prepare for future layout expansion.
    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            AnimatedVisibility(visible = !isSearchMode && !weatherUiState.isLoading) {
                FloatingActionButton(onClick = onFabClick) {
                    Icon(Icons.Default.Search, contentDescription = stringResource(id = R.string.cd_search))
                }
            }
        }
    ) { innerPadding ->
        if (weatherUiState.isLoading) {
            LoadingOverlay()
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                AnimatedContent(targetState = isSearchMode) { searchMode ->
                    if (searchMode) {
                        with(searchUiState) {
                            SearchScreen(
                                modifier = Modifier.fillMaxSize(),
                                searchQuery = query,
                                searchResults = results,
                                recentLocations = recent,
                                isSearching = isSearching,
                                onSearchTextChange = onSearchTextChange,
                                onExitSearchMode = onExitSearchMode,
                                onSearchResultClick = onSearchResultClick,
                                onCurrentLocationClick = onCurrentLocationClick
                            )
                        }
                    } else {
                        val pullToRefreshState = rememberPullToRefreshState()
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pullToRefresh(
                                    isRefreshing = weatherUiState.isRefreshing,
                                    state = pullToRefreshState,
                                    enabled = weatherUiState.canRefresh,
                                    onRefresh = onRefresh
                                )
                        ) {
                            when {
                                weatherUiState.data != null -> {
                                    WeatherScreen(
                                        modifier = Modifier.fillMaxSize(),
                                        data = weatherUiState.data
                                    )
                                }

                                weatherUiState.isWeatherUnavailable -> {
                                    PullableEmptyState(
                                        message = stringResource(id = R.string.weather_unavailable),
                                        actionLabel = stringResource(id = R.string.retry),
                                        onAction = onRetry
                                    )
                                }

                                weatherUiState.locationStatus == LocationStatus.PermissionDenied -> {
                                    PullableEmptyState(
                                        message = stringResource(id = R.string.location_permission_needed),
                                        actionLabel = stringResource(id = R.string.allow_location_permission),
                                        onAction = onAllowLocationPermission
                                    )
                                }

                                weatherUiState.locationStatus == LocationStatus.LocationOff -> {
                                    PullableEmptyState(
                                        message = stringResource(id = R.string.location_off),
                                        actionLabel = stringResource(id = R.string.turn_on_location),
                                        onAction = onTurnOnLocation
                                    )
                                }

                                weatherUiState.locationStatus == LocationStatus.Unavailable -> {
                                    PullableEmptyState(
                                        message = stringResource(id = R.string.location_unavailable),
                                        actionLabel = stringResource(id = R.string.retry),
                                        onAction = onRetry
                                    )
                                }

                                else -> PullableEmptyState(message = "")
                            }
                            PullToRefreshDefaults.Indicator(
                                modifier = Modifier.align(Alignment.TopCenter),
                                isRefreshing = weatherUiState.isRefreshing,
                                state = pullToRefreshState
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PullableEmptyState(
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            EmptyState(
                modifier = Modifier.fillParentMaxSize(),
                message = message,
                actionLabel = actionLabel,
                onAction = onAction
            )
        }
    }
}
