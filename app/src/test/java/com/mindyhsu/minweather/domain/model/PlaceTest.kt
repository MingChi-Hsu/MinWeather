package com.mindyhsu.minweather.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class PlaceTest {

    // Reading, England has names in many languages
    private val readingEngland = Place(
        name = "Reading",
        localNames = mapOf("en" to "Reading", "zh" to "雷丁", "ja" to "レディング"),
        state = "England",
        country = "GB",
        coordinates = Coordinates(latitude = 51.46, longitude = -0.97)
    )

    // Reading, Kansas has no names in other languages
    private val readingKansas = Place(
        name = "Reading",
        state = "Kansas",
        country = "US",
        coordinates = Coordinates(latitude = 38.52, longitude = -95.96)
    )

    @Test
    fun `uses the name in the device language`() {
        assertEquals("レディング", readingEngland.localizedName(Locale.JAPAN))
    }

    @Test
    fun `Traditional and Simplified Chinese both use the Chinese name`() {
        assertEquals("雷丁", readingEngland.localizedName(Locale.TRADITIONAL_CHINESE))
        assertEquals("雷丁", readingEngland.localizedName(Locale.SIMPLIFIED_CHINESE))
    }

    @Test
    fun `falls back to the default name when there is none in the device language`() {
        assertEquals("Reading", readingKansas.localizedName(Locale.TRADITIONAL_CHINESE))
        assertEquals("Reading", readingEngland.localizedName(Locale.KOREA))
    }

    @Test
    fun `ignores an empty name`() {
        val place = readingEngland.copy(localNames = mapOf("zh" to ""))

        assertEquals("Reading", place.localizedName(Locale.TRADITIONAL_CHINESE))
    }
}
