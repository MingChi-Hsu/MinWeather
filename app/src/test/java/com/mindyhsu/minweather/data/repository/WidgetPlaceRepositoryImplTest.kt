package com.mindyhsu.minweather.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mindyhsu.minweather.data.local.MinWeatherDatabase
import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Place
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WidgetPlaceRepositoryImplTest {

    private lateinit var database: MinWeatherDatabase
    private lateinit var repository: WidgetPlaceRepositoryImpl

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MinWeatherDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = WidgetPlaceRepositoryImpl(database.widgetPlaceDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `there is no widget place until one is chosen`() = runTest {
        assertNull(repository.observeWidgetPlace().first())
    }

    @Test
    fun `choosing another widget place replaces the one before`() = runTest {
        val reading = Place(name = "Reading", country = "GB", coordinates = Coordinates(51.45, -0.97))

        repository.setWidgetPlace(TAIPEI)
        repository.setWidgetPlace(reading)

        assertEquals(reading, repository.observeWidgetPlace().first())
    }

    @Test
    fun `clearing the widget place leaves no widget place`() = runTest {
        repository.setWidgetPlace(TAIPEI)

        repository.clearWidgetPlace()

        assertNull(repository.observeWidgetPlace().first())
    }

    private companion object {
        val TAIPEI = Place(
            name = "Taipei",
            localNames = mapOf("zh" to "臺北市"),
            country = "TW",
            coordinates = Coordinates(25.04, 121.56)
        )
    }
}
