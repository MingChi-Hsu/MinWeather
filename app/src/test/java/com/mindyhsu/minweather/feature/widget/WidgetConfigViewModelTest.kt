package com.mindyhsu.minweather.feature.widget

import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.usecase.SearchPlacesUseCase
import com.mindyhsu.minweather.fake.FakeLocationRepository
import com.mindyhsu.minweather.fake.FakeRecentPlaceRepository
import com.mindyhsu.minweather.fake.FakeWidgetPlaceRepository
import com.mindyhsu.minweather.feature.search.SEARCH_DEBOUNCE_MS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetConfigViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val locationRepository = FakeLocationRepository()
    private val recentPlaceRepository = FakeRecentPlaceRepository()
    private val widgetPlaceRepository = FakeWidgetPlaceRepository()
    private lateinit var viewModel: WidgetConfigViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = WidgetConfigViewModel(
            searchPlaces = SearchPlacesUseCase(locationRepository),
            recentPlaceRepository = recentPlaceRepository,
            widgetPlaceRepository = widgetPlaceRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `typing a place name shows the places found`() = runTest(testDispatcher) {
        locationRepository.searchResult = Result.Success(listOf(TAIPEI))
        backgroundScope.launch { viewModel.searchUiState.collect {} }

        viewModel.onSearchTextChange("Taipei")
        advanceTimeBy(SEARCH_DEBOUNCE_MS.milliseconds)
        runCurrent()

        assertEquals(listOf(TAIPEI), viewModel.searchUiState.value.results)
    }

    @Test
    fun `choosing a place makes it the widget place and a recent place`() = runTest(testDispatcher) {
        viewModel.choosePlace(TAIPEI)

        assertEquals(TAIPEI, widgetPlaceRepository.observeWidgetPlace().first())
        assertEquals(listOf(TAIPEI), recentPlaceRepository.observeRecentPlaces().first())
    }

    private companion object {
        val TAIPEI = Place(name = "Taipei", country = "TW", coordinates = Coordinates(25.04, 121.56))
    }
}
