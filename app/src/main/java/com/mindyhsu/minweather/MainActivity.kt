package com.mindyhsu.minweather

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.mindyhsu.minweather.feature.home.HomeRoute
import com.mindyhsu.minweather.feature.home.HomeViewModel
import com.mindyhsu.minweather.ui.theme.MinWeatherTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val homeViewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)
        enableEdgeToEdge()
        setContent {
            MinWeatherTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    HomeRoute() // TODO: change to NavHost
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == ACTION_SHOW_WIDGET_PLACE) homeViewModel.showWidgetPlace()
    }

    companion object {
        private const val ACTION_SHOW_WIDGET_PLACE = "com.mindyhsu.minweather.action.SHOW_WIDGET_PLACE"

        fun showWidgetPlaceIntent(context: Context): Intent =
            Intent(context, MainActivity::class.java)
                .setAction(ACTION_SHOW_WIDGET_PLACE)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }
}
