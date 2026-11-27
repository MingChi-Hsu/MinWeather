package com.mindyhsu.minweather.domain.usecase

import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.fake.FakeLocationRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchPlacesUseCaseTest {

    private val locationRepository = FakeLocationRepository()
    private val useCase = SearchPlacesUseCase(locationRepository)

    @Test
    fun `text too short to search returns no places without a request`() = runTest {
        val result = useCase("lo")

        assertEquals(Result.Success(emptyList<Nothing>()), result)
        assertEquals(emptyList<String>(), locationRepository.searchedQueries)
    }

    @Test
    fun `text long enough is searched`() = runTest {
        useCase("london")

        assertEquals(listOf("london"), locationRepository.searchedQueries)
    }

    @Test
    fun `Latin text needs 3 characters`() {
        assertFalse(useCase.canSearch("lo"))
        assertTrue(useCase.canSearch("lon"))
    }

    @Test
    fun `Chinese, Japanese and Korean text needs 2 characters`() {
        assertFalse(useCase.canSearch("台"))
        assertTrue(useCase.canSearch("台北"))
        assertTrue(useCase.canSearch("なら"))
        assertTrue(useCase.canSearch("서울"))
    }

    @Test
    fun `spaces around the text do not count`() {
        assertFalse(useCase.canSearch(" lo "))
    }
}
