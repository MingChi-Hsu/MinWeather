package com.mindyhsu.minweather.feature.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import androidx.annotation.DimenRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.material3.ColorProviders
import androidx.glance.preview.ExperimentalGlancePreviewApi
import androidx.glance.preview.Preview
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.mindyhsu.minweather.MainActivity
import com.mindyhsu.minweather.R
import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.usecase.WidgetWeather
import com.mindyhsu.minweather.ui.theme.DarkColorScheme
import com.mindyhsu.minweather.ui.theme.LightColorScheme
import com.mindyhsu.minweather.utils.toTemperatureString
import com.mindyhsu.minweather.utils.toUrl
import dagger.hilt.android.EntryPointAccessors

private val ShortSize = DpSize(110.dp, 110.dp)
private val TallSize = DpSize(110.dp, 170.dp)

class WeatherWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(ShortSize, TallSize))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val getWidgetWeather = EntryPointAccessors
            .fromApplication(context.applicationContext, WeatherWidgetEntryPoint::class.java)
            .getWidgetWeather()
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)

        provideContent {
            val weather by remember { getWidgetWeather() }.collectAsState(initial = null)
            val iconCode = (weather as? WidgetWeather.Available)?.icon
            val icon by produceState<Bitmap?>(initialValue = null, iconCode) {
                value = iconCode?.let { context.loadIcon(it) }
            }

            GlanceTheme(colors = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) GlanceTheme.colors else AppColors) {
                WeatherWidgetContent(
                    weather = weather,
                    icon = icon,
                    onClick = if (weather == WidgetWeather.NoPlace) choosePlace(context, appWidgetId) else openApp(context)
                )
            }
        }
    }

    private suspend fun Context.loadIcon(iconCode: String): Bitmap? {
        val request = ImageRequest.Builder(this).data(iconCode.toUrl()).allowHardware(false).build()
        return (imageLoader.execute(request) as? SuccessResult)?.drawable?.toBitmap()
    }

    private fun choosePlace(context: Context, appWidgetId: Int): Action =
        actionStartActivity(
            Intent(context, WidgetConfigActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        )

    private fun openApp(context: Context): Action = actionStartActivity(MainActivity.showWidgetPlaceIntent(context))

    private companion object {
        val AppColors = ColorProviders(light = LightColorScheme, dark = DarkColorScheme)
    }
}

@Composable
private fun WeatherWidgetContent(weather: WidgetWeather?, icon: Bitmap?, onClick: Action) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(R.dimen.widget_corner)
            .padding(R.dimen.widget_padding)
            .clickable(onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (weather) {
            null -> Unit
            WidgetWeather.NoPlace -> Message(R.string.widget_choose_place)
            is WidgetWeather.Loading -> {
                PlaceName(weather.place)
                Message(R.string.widget_loading)
            }
            is WidgetWeather.NeedsUpdate -> {
                PlaceName(weather.place)
                Message(R.string.widget_needs_update)
            }
            is WidgetWeather.Available -> {
                PlaceName(weather.place)
                if (LocalSize.current.height >= TallSize.height) {
                    WeatherIcon(icon, sizeRes = R.dimen.widget_icon_size)
                    Temperature(weather.temperature, fontSize = 32.sp)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WeatherIcon(icon, sizeRes = R.dimen.widget_icon_size_small)
                        Temperature(weather.temperature, fontSize = 24.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceName(place: Place) {
    val locale = LocalContext.current.resources.configuration.locales[0]
    Text(
        text = place.localizedName(locale),
        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 16.sp, textAlign = TextAlign.Center),
        maxLines = 1
    )
}

@Composable
private fun WeatherIcon(icon: Bitmap?, @DimenRes sizeRes: Int) {
    icon?.let {
        Image(provider = ImageProvider(it), contentDescription = null, modifier = GlanceModifier.size(sizeRes))
    }
}

@Composable
private fun Temperature(temperature: Double, fontSize: TextUnit) {
    Text(
        text = LocalContext.current.getString(R.string.temp_degree, temperature.toTemperatureString()),
        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = fontSize, fontWeight = FontWeight.Bold),
        maxLines = 1
    )
}

@Composable
private fun Message(textRes: Int) {
    Text(
        text = LocalContext.current.getString(textRes),
        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 14.sp, textAlign = TextAlign.Center)
    )
}

private val PreviewPlace = Place(name = "Taipei", country = "TW", coordinates = Coordinates(25.04, 121.56))

@Composable
private fun WeatherWidgetPreview(weather: WidgetWeather) {
    val placeholderIcon = ContextCompat.getDrawable(LocalContext.current, R.drawable.ic_launcher_foreground)?.toBitmap()
    GlanceTheme {
        WeatherWidgetContent(weather = weather, icon = placeholderIcon, onClick = actionStartActivity(Intent()))
    }
}

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 160)
@Composable
private fun ShortAvailablePreview() = WeatherWidgetPreview(WidgetWeather.Available(PreviewPlace, temperature = 21.0, icon = null))

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 142, heightDp = 208)
@Composable
private fun TallAvailablePreview() = WeatherWidgetPreview(WidgetWeather.Available(PreviewPlace, temperature = 21.0, icon = null))

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 160)
@Composable
private fun LoadingPreview() = WeatherWidgetPreview(WidgetWeather.Loading(PreviewPlace))

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 160)
@Composable
private fun NeedsUpdatePreview() = WeatherWidgetPreview(WidgetWeather.NeedsUpdate(PreviewPlace))

@OptIn(ExperimentalGlancePreviewApi::class)
@Preview(widthDp = 160, heightDp = 160)
@Composable
private fun NoPlacePreview() = WeatherWidgetPreview(WidgetWeather.NoPlace)
