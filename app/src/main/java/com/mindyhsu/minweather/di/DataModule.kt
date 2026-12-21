package com.mindyhsu.minweather.di

import android.content.Context
import android.location.LocationManager
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.mindyhsu.minweather.common.NetworkConstants.CONTENT_TYPE
import com.mindyhsu.minweather.common.NetworkConstants.WEATHER_URL
import com.mindyhsu.minweather.data.remote.LocationDataSource
import com.mindyhsu.minweather.data.remote.LocationDataSourceImpl
import com.mindyhsu.minweather.data.remote.WeatherApiService
import com.mindyhsu.minweather.data.remote.WeatherRemoteDataSource
import com.mindyhsu.minweather.data.remote.WeatherRemoteDataSourceImpl
import com.mindyhsu.minweather.utils.HttpClientUtil
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Singleton
    @Provides
    fun provideFusedLocationProviderClient(
        @ApplicationContext context: Context
    ): FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    @Singleton
    @Provides
    fun provideLocationManager(@ApplicationContext context: Context): LocationManager =
        context.getSystemService(LocationManager::class.java)

    @OptIn(ExperimentalSerializationApi::class)
    @Singleton
    @Provides
    fun provideWeatherApi(): WeatherApiService {
        val json = Json {
            ignoreUnknownKeys = true // Ignore fields the API adds that the models don't declare
            coerceInputValues = true // Use the default value when a field is null but its type isn't nullable
            explicitNulls = false // Treat a missing nullable field as null
        }
        val retrofit = Retrofit.Builder()
            .baseUrl(WEATHER_URL)
            .addConverterFactory(json.asConverterFactory(CONTENT_TYPE.toMediaType()))
            .client(HttpClientUtil.createHttpClient())
            .build()

        return retrofit.create(WeatherApiService::class.java)
    }

    @Singleton
    @Provides
    fun provideRemoteDataSource(apiService: WeatherApiService): WeatherRemoteDataSource {
        return WeatherRemoteDataSourceImpl(apiService)
    }

    @Singleton
    @Provides
    fun provideLocationDataSource(
        locationClient: FusedLocationProviderClient,
        locationManager: LocationManager,
        apiService: WeatherApiService
    ): LocationDataSource {
        return LocationDataSourceImpl(locationClient, locationManager, apiService)
    }
}