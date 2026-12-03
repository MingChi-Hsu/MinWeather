package com.mindyhsu.minweather.data.local

import com.mindyhsu.minweather.domain.model.Coordinates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CacheKeyTest {

    @Test
    fun `places about 100 m apart share a cache key`() {
        val taipei101 = Coordinates(latitude = 25.0337, longitude = 121.5645)
        val nearby = Coordinates(latitude = 25.0345, longitude = 121.5638)

        assertEquals(taipei101.toCacheKey(), nearby.toCacheKey())
    }

    @Test
    fun `places about 2 km apart have different cache keys`() {
        val taipei101 = Coordinates(latitude = 25.0337, longitude = 121.5645)
        val taipeiMainStation = Coordinates(latitude = 25.0478, longitude = 121.5170)

        assertNotEquals(taipei101.toCacheKey(), taipeiMainStation.toCacheKey())
    }

    @Test
    fun `places just either side of the equator share a cache key`() {
        assertEquals(
            Coordinates(latitude = 0.001, longitude = 0.0).toCacheKey(),
            Coordinates(latitude = -0.001, longitude = 0.0).toCacheKey()
        )
    }
}
