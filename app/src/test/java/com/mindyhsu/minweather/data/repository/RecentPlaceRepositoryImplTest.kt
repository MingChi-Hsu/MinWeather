package com.mindyhsu.minweather.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mindyhsu.minweather.data.local.MinWeatherDatabase
import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.fake.FakeClock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
class RecentPlaceRepositoryImplTest {

    private lateinit var database: MinWeatherDatabase
    private val clock = FakeClock()
    private lateinit var repository: RecentPlaceRepositoryImpl

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MinWeatherDatabase::class.java
        ).allowMainThreadQueries().build()
        repository = RecentPlaceRepositoryImpl(database.recentPlaceDao(), clock)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `recent places keep the latest pick first, without duplicates, up to 5`() = runTest {
        val places = listOf("A", "B", "C", "D", "E", "F").mapIndexed { i, name -> place(name, latitude = i.toDouble()) }

        places.forEach { pick(it) }
        pick(places[2]) // pick C again

        assertEquals(listOf("C", "F", "E", "D", "B"), repository.observeRecentPlaces().first().map { it.name })
    }

    @Test
    fun `recent places keep their names in other languages`() = runTest {
        val taipei = place("Taipei", latitude = 25.04).copy(localNames = mapOf("zh" to "臺北市", "ja" to "台北市"))

        pick(taipei)

        assertEquals(listOf(taipei), repository.observeRecentPlaces().first())
    }

    private suspend fun pick(place: Place) {
        repository.addRecentPlace(place)
        clock.advanceBy(Duration.ofSeconds(1))
    }

    private fun place(name: String, latitude: Double) =
        Place(name = name, country = "TW", coordinates = Coordinates(latitude = latitude, longitude = 121.0))
}
