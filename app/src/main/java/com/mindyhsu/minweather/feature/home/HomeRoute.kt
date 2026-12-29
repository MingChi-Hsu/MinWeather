package com.mindyhsu.minweather.feature.home

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun HomeRoute(
    viewModel: HomeViewModel = hiltViewModel()
) {
    // --- Permissions ---
    val permissionState = rememberPermissionState(
        permission = Manifest.permission.ACCESS_COARSE_LOCATION,
        onPermissionResult = { isGranted -> viewModel.handlePermissionResult(isGranted = isGranted) }
    )

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                permissionState.launchPermissionRequest()
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val context = LocalContext.current
    val onAllowLocationPermission = {
        if (permissionState.status.shouldShowRationale) {
            permissionState.launchPermissionRequest()
        } else {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            )
        }
    }
    val onTurnOnLocation = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }

    // --- State ---
    // TODO: Replace isSearchMode flag with proper Navigation when multi-screen is introduced.
    // TODO: Give SearchScreen / WeatherScreen their own scoped ViewModels OR make them stateless.
    val isSearchMode by viewModel.isSearchMode.collectAsState()
    val weatherUiState by viewModel.weatherUiState.collectAsState()
    val searchUiState by viewModel.searchUiState.collectAsState()

    HomeScreen(
        modifier = Modifier.fillMaxSize(),
        isSearchMode = isSearchMode,
        weatherUiState = weatherUiState,
        onFabClick = viewModel::enterSearchMode,
        searchUiState = searchUiState,
        onSearchTextChange = viewModel::onSearchTextChange,
        onExitSearchMode = viewModel::exitSearchMode,
        onSearchResultClick = viewModel::onResultClick,
        onCurrentLocationClick = { viewModel.onCurrentLocationClick(permissionState.status.isGranted) },
        onRetry = viewModel::retry,
        onAllowLocationPermission = onAllowLocationPermission,
        onTurnOnLocation = onTurnOnLocation,
        onRefresh = viewModel::refresh,
        onRefreshMessageShown = viewModel::onRefreshMessageShown
    )
}