package com.mindyhsu.minweather.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MinWeatherDatabaseMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        MinWeatherDatabase::class.java
    )

    @Test
    fun `upgrading from version 1 keeps the recent places`() = runTest {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                "INSERT INTO recent_place (coordinatesKey, name, localNamesJson, state, country, latitude, longitude, usedAtEpochMillis) " +
                    "VALUES ('25.04,121.56', 'Taipei', '{}', NULL, 'TW', 25.04, 121.56, 0)"
            )
        }

        withUpgradedDatabase { database ->
            assertEquals(listOf("Taipei"), database.recentPlaceDao().observeRecentPlaces().first().map { it.name })
        }
    }

    @Test
    fun `upgrading from version 1 keeps the saved temperatures`() = runTest {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                "INSERT INTO current_conditions (placeKey, fetchedAtEpochMillis, language, timeEpochMillis, utcOffsetSeconds, " +
                    "temperature, feelsLike, minTemperature, maxTemperature) " +
                    "VALUES ('25.04,121.56', 0, 'zh_tw', 0, 28800, 20.0, 19.0, 18.5, 23.5)"
            )
        }

        withUpgradedDatabase { database ->
            val saved = database.weatherCacheDao().observeCurrentConditions("25.04,121.56").first()
            assertEquals(20.0, saved?.temperature)
            assertEquals(18.5, saved?.minTemperatureAcrossCity)
            assertEquals(23.5, saved?.maxTemperatureAcrossCity)
        }
    }

    private suspend fun withUpgradedDatabase(block: suspend (MinWeatherDatabase) -> Unit) {
        helper.runMigrationsAndValidate(TEST_DB, 2, true).close()

        val database = Room.databaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MinWeatherDatabase::class.java,
            TEST_DB
        ).allowMainThreadQueries().build()
        try {
            block(database)
        } finally {
            database.close()
        }
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
