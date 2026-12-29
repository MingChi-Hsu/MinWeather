package com.mindyhsu.minweather.feature.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.lifecycleScope
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.feature.search.SearchScreen
import com.mindyhsu.minweather.ui.theme.MinWeatherTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class WidgetConfigActivity : ComponentActivity() {

    private val viewModel: WidgetConfigViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_CANCELED, resultIntent(appWidgetId))
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        enableEdgeToEdge()
        setContent {
            MinWeatherTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val searchUiState by viewModel.searchUiState.collectAsState()
                    SearchScreen(
                        modifier = Modifier.fillMaxSize(),
                        searchQuery = searchUiState.query,
                        searchResults = searchUiState.results,
                        recentLocations = searchUiState.recent,
                        isSearching = searchUiState.isSearching,
                        onSearchTextChange = viewModel::onSearchTextChange,
                        onExitSearchMode = ::finish,
                        onSearchResultClick = { place -> choose(place, appWidgetId) }
                    )
                }
            }
        }
    }

    private fun choose(place: Place, appWidgetId: Int) {
        lifecycleScope.launch {
            viewModel.choosePlace(place)
            WeatherWidget().updateAll(this@WidgetConfigActivity)
            setResult(RESULT_OK, resultIntent(appWidgetId))
            finish()
        }
    }

    private fun resultIntent(appWidgetId: Int) =
        Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
}
