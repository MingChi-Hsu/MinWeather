package com.mindyhsu.minweather.feature.home

import com.mindyhsu.minweather.R
import com.mindyhsu.minweather.domain.model.Coordinates
import com.mindyhsu.minweather.domain.model.Place
import com.mindyhsu.minweather.domain.model.Result
import com.mindyhsu.minweather.domain.usecase.GetCurrentLocationWeatherUseCase
import com.mindyhsu.minweather.domain.usecase.GetWeatherUseCase
import com.mindyhsu.minweather.domain.usecase.SearchPlacesUseCase
import com.mindyhsu.minweather.fake.FakeLocationRepository
import com.mindyhsu.minweather.fake.FakeRecentPlaceRepository
import com.mindyhsu.minweather.fake.FakeWeatherRepository
import com.mindyhsu.minweather.fake.FakeWidgetPlaceRepository
import com.mindyhsu.minweather.feature.weather.LocationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var weatherRepository: FakeWeatherRepository
    private lateinit var locationRepository: FakeLocationRepository
    private val widgetPlaceRepository = FakeWidgetPlaceRepository()
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        // viewModelScope runs on Dispatchers.Main, which does not exist in JVM tests
        Dispatchers.setMain(testDispatcher)
        weatherRepository = FakeWeatherRepository()
        locationRepository = FakeLocationRepository()
        // Real use cases on top of fake repositories, so the tests cover the whole flow below the ViewModel
        val getWeather = GetWeatherUseCase(weatherRepository)
        viewModel = HomeViewModel(
            getCurrentLocationWeather = GetCurrentLocationWeatherUseCase(locationRepository, getWeather),
            getWeather = getWeather,
            searchPlaces = SearchPlacesUseCase(locationRepository),
            recentPlaceRepository = FakeRecentPlaceRepository(),
            widgetPlaceRepository = widgetPlaceRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // --- Current location ---

    @Test
    fun `granting location permission loads weather for the current location`() = runTest(testDispatcher) {
        collectUiStates()

        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertFalse(state.isLoading)
        assertNull(state.locationStatus)
    }

    @Test
    fun `denying location permission with no weather shown asks for the permission and cannot be pulled to refresh`() = runTest(testDispatcher) {
        collectUiStates()

        viewModel.handlePermissionResult(isGranted = false)

        val state = viewModel.weatherUiState.value
        assertEquals(LocationStatus.PermissionDenied, state.locationStatus)
        assertFalse(state.canRefresh)
    }

    @Test
    fun `granting permission after denying it loads weather and can be pulled to refresh`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = false)

        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertNull(state.locationStatus)
        assertTrue(state.canRefresh)
    }

    @Test
    fun `a picked place can be pulled to refresh even without location permission`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = false)

        viewModel.onResultClick(place("Zhongli District", "TW"))
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertTrue(state.canRefresh)
    }

    @Test
    fun `location turned off asks to turn it on`() = runTest(testDispatcher) {
        locationRepository.locationEnabled = false
        collectUiStates()

        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertEquals(LocationStatus.LocationOff, state.locationStatus)
        assertFalse(state.isLoading)
        assertTrue(state.canRefresh)
    }

    @Test
    fun `failing to get the location offers a retry`() = runTest(testDispatcher) {
        locationRepository.currentLocationResult = Result.Fail("Location is null")
        collectUiStates()

        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertEquals(LocationStatus.Unavailable, state.locationStatus)
        assertFalse(state.isLoading)
        assertTrue(state.canRefresh)
    }

    @Test
    fun `pulling to refresh while location is off stops refreshing`() = runTest(testDispatcher) {
        locationRepository.locationEnabled = false
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertEquals(LocationStatus.LocationOff, state.locationStatus)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `failing to load weather with nothing saved offers a retry`() = runTest(testDispatcher) {
        weatherRepository.currentConditionsFetchFails = true
        collectUiStates()

        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNull(state.data)
        assertTrue(state.isWeatherUnavailable)
        assertFalse(state.isLoading)
    }

    @Test
    fun `retrying after a failure loads the weather`() = runTest(testDispatcher) {
        weatherRepository.currentConditionsFetchFails = true
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        weatherRepository.currentConditionsFetchFails = false
        viewModel.retry()
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertFalse(state.isWeatherUnavailable)
    }

    @Test
    fun `coming back to the app after a failure waits for a retry`() = runTest(testDispatcher) {
        weatherRepository.currentConditionsFetchFails = true
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        assertEquals(1, weatherRepository.refreshCalls)
    }

    @Test
    fun `failing to load a picked place clears the weather of the place before`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        weatherRepository.currentConditionsFetchFails = true
        viewModel.onResultClick(place("Nowhere", "TW", Coordinates(latitude = 1.0, longitude = 1.0)))
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNull(state.data)
        assertTrue(state.isWeatherUnavailable)
    }

    // --- Coming back to the app ---

    @Test
    fun `coming back to the app shows newly fetched weather`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        weatherRepository.fetchedCurrentConditions = FakeWeatherRepository.currentConditions(cityName = "Taipei")
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        assertEquals("Taipei", viewModel.weatherUiState.value.data?.current?.cityName)
    }

    @Test
    fun `while updating after coming back to the app, the old weather stays with no loading or refresh indicator`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()
        weatherRepository.refreshDelayMs = 1_000

        viewModel.handlePermissionResult(isGranted = true)
        runCurrent()

        val state = viewModel.weatherUiState.value
        assertEquals(2, weatherRepository.refreshCalls)
        assertNotNull(state.data)
        assertFalse(state.isLoading)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `coming back to the app with weather already up to date shows no message`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        weatherRepository.savedWeatherIsUpToDate = true
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertNull(state.refreshMessageRes)
    }

    @Test
    fun `a failed update after coming back to the app keeps the weather and shows no message`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        weatherRepository.currentConditionsFetchFails = true
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertNull(state.refreshMessageRes)
    }

    @Test
    fun `coming back to the app somewhere new without a connection clears the weather of the place before and offers a retry`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        locationRepository.currentLocationResult = Result.Success(Coordinates(latitude = 1.0, longitude = 1.0))
        weatherRepository.currentConditionsFetchFails = true
        weatherRepository.forecastFetchFails = true
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNull(state.data)
        assertTrue(state.isWeatherUnavailable)
    }

    @Test
    fun `coming back to the app with location turned off keeps the weather and shows no message`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        locationRepository.locationEnabled = false
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertFalse(state.isLoading)
        assertNull(state.refreshMessageRes)
    }

    @Test
    fun `coming back to the app on a picked place updates that place instead of the current location`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.onResultClick(place("Zhongli District", "TW"))
        advanceUntilIdle()

        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        assertEquals("Zhongli District, TW", viewModel.weatherUiState.value.data?.getLocationName(Locale.UK))
        assertEquals(2, weatherRepository.refreshCalls)
        assertEquals(0, locationRepository.currentLocationRequests)
    }

    @Test
    fun `coming back to the app updates a picked place even without location permission`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.onResultClick(place("Zhongli District", "TW"))
        advanceUntilIdle()

        viewModel.handlePermissionResult(isGranted = false)
        advanceUntilIdle()

        assertNotNull(viewModel.weatherUiState.value.data)
        assertEquals(2, weatherRepository.refreshCalls)
    }

    @Test
    fun `coming back to the app does not interrupt a pull to refresh`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()
        weatherRepository.refreshDelayMs = 1_000
        viewModel.refresh()
        runCurrent()

        viewModel.handlePermissionResult(isGranted = true)
        runCurrent()

        assertTrue(viewModel.weatherUiState.value.isRefreshing)
        assertEquals(2, weatherRepository.refreshCalls)
    }

    // --- Pull to refresh ---

    @Test
    fun `after pulling to refresh, the screen shows newly fetched weather`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        weatherRepository.fetchedCurrentConditions = FakeWeatherRepository.currentConditions(cityName = "Taipei")
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals("Taipei", viewModel.weatherUiState.value.data?.current?.cityName)
    }

    @Test
    fun `while pulling to refresh, the old weather stays with a refresh indicator instead of the loading screen`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()
        weatherRepository.refreshDelayMs = 1_000

        viewModel.refresh()
        runCurrent()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertTrue(state.isRefreshing)
        assertFalse(state.isLoading)

        advanceUntilIdle()
        assertFalse(viewModel.weatherUiState.value.isRefreshing)
    }

    @Test
    fun `a failed pull to refresh keeps the weather and says it could not update`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        weatherRepository.currentConditionsFetchFails = true
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertEquals(R.string.refresh_failed, state.refreshMessageRes)
        assertFalse(state.isRefreshing)
    }

    @Test
    fun `a refresh message is shown once`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()
        weatherRepository.currentConditionsFetchFails = true
        viewModel.refresh()
        advanceUntilIdle()

        viewModel.onRefreshMessageShown()

        assertNull(viewModel.weatherUiState.value.refreshMessageRes)
    }

    @Test
    fun `failing to get the location on a pull to refresh keeps the weather`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        locationRepository.currentLocationResult = Result.Fail("Location is null")
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertEquals(R.string.refresh_failed, state.refreshMessageRes)
    }

    @Test
    fun `a pull to refresh that ends right away still shows refreshing for a moment`() = runTest(testDispatcher) {
        locationRepository.locationEnabled = false
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        viewModel.refresh()
        runCurrent()
        assertTrue(viewModel.weatherUiState.value.isRefreshing)

        advanceTimeBy(MINIMUM_USER_REFRESH_MS.milliseconds)
        runCurrent()
        assertFalse(viewModel.weatherUiState.value.isRefreshing)
    }

    @Test
    fun `turning location off before a pull to refresh keeps the weather and says it could not update`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        locationRepository.locationEnabled = false
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertFalse(state.isRefreshing)
        assertEquals(R.string.refresh_failed, state.refreshMessageRes)
    }

    @Test
    fun `pulling to refresh retries getting the location after it failed`() = runTest(testDispatcher) {
        locationRepository.currentLocationResult = Result.Fail("Location is null")
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        locationRepository.currentLocationResult = Result.Success(Coordinates(latitude = 0.0, longitude = 0.0))
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertNull(state.locationStatus)
    }

    @Test
    fun `a failed automatic update shows no could not update message`() = runTest(testDispatcher) {
        val here = Coordinates(latitude = 0.0, longitude = 0.0)
        weatherRepository.save(here, FakeWeatherRepository.currentConditions(), emptyList())
        weatherRepository.currentConditionsFetchFails = true
        collectUiStates()

        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertNull(state.refreshMessageRes)
    }

    @Test
    fun `pulling to refresh weather that is already up to date says so`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        weatherRepository.savedWeatherIsUpToDate = true
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertEquals(R.string.weather_up_to_date, state.refreshMessageRes)
    }

    @Test
    fun `an automatic update that fetches nothing shows no message`() = runTest(testDispatcher) {
        weatherRepository.save(Coordinates(latitude = 0.0, longitude = 0.0), FakeWeatherRepository.currentConditions(), emptyList())
        weatherRepository.savedWeatherIsUpToDate = true
        collectUiStates()

        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNotNull(state.data)
        assertNull(state.refreshMessageRes)
    }

    // --- Search results ---

    @Test
    fun `picking a search result shows its name instead of the weather's city name`() = runTest(testDispatcher) {
        weatherRepository.fetchedCurrentConditions = FakeWeatherRepository.currentConditions(cityName = "Song")
        collectUiStates()
        viewModel.enterSearchMode()

        viewModel.onResultClick(place("Zhongli District", "TW"))
        advanceUntilIdle()

        assertEquals("Zhongli District, TW", viewModel.weatherUiState.value.data?.getLocationName(Locale.UK))
        assertFalse(viewModel.isSearchMode.value)
    }

    @Test
    fun `picking a search result adds it to the recent places`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.enterSearchMode()

        viewModel.onResultClick(place("Zhongli District", "TW"))

        assertEquals(listOf("Zhongli District"), viewModel.searchUiState.value.recent.map { it.name })
    }

    @Test
    fun `picking another place while one is loading shows only the last one`() = runTest(testDispatcher) {
        val loading = place("Loading", "TW", Coordinates(latitude = 1.0, longitude = 1.0))
        val saved = place("Saved", "TW", Coordinates(latitude = 2.0, longitude = 2.0))
        weatherRepository.save(saved.coordinates, FakeWeatherRepository.currentConditions(), emptyList())
        weatherRepository.currentConditionsFetchFails = true
        weatherRepository.refreshDelayMs = 1_000
        collectUiStates()

        viewModel.onResultClick(loading)
        viewModel.onResultClick(saved)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertEquals("Saved, TW", state.data?.getLocationName(Locale.UK))
        assertFalse(state.isWeatherUnavailable)
    }

    // --- Choosing the current location in search ---

    @Test
    fun `choosing the current location after a picked place shows the weather where the user is`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.onResultClick(place("Zhongli District", "TW", Coordinates(latitude = 1.0, longitude = 1.0)))
        advanceUntilIdle()
        viewModel.enterSearchMode()

        viewModel.onCurrentLocationClick(hasLocationPermission = true)
        advanceUntilIdle()

        assertEquals("London", viewModel.weatherUiState.value.data?.getLocationName(Locale.UK))
        assertFalse(viewModel.isSearchMode.value)
    }

    @Test
    fun `choosing the current location without permission asks for it instead of keeping the place before`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.onResultClick(place("Zhongli District", "TW"))
        advanceUntilIdle()

        viewModel.onCurrentLocationClick(hasLocationPermission = false)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNull(state.data)
        assertEquals(LocationStatus.PermissionDenied, state.locationStatus)
        assertEquals(0, locationRepository.currentLocationRequests)
    }

    @Test
    fun `granting permission after choosing the current location without it loads the weather where the user is`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.onResultClick(place("Zhongli District", "TW"))
        advanceUntilIdle()
        viewModel.onCurrentLocationClick(hasLocationPermission = false)

        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        assertEquals("London", viewModel.weatherUiState.value.data?.getLocationName(Locale.UK))
    }

    @Test
    fun `choosing the current location while location is off asks to turn it on instead of keeping the place before`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.onResultClick(place("Zhongli District", "TW"))
        advanceUntilIdle()
        locationRepository.locationEnabled = false

        viewModel.onCurrentLocationClick(hasLocationPermission = true)
        advanceUntilIdle()

        val state = viewModel.weatherUiState.value
        assertNull(state.data)
        assertEquals(LocationStatus.LocationOff, state.locationStatus)
    }

    // --- Opening the widget's place ---

    @Test
    fun `tapping the widget shows the widget's place`() = runTest(testDispatcher) {
        widgetPlaceRepository.setWidgetPlace(place("Reading", "GB", Coordinates(latitude = 51.45, longitude = -0.97)))
        collectUiStates()
        viewModel.enterSearchMode()

        viewModel.showWidgetPlace()
        advanceUntilIdle()

        assertEquals("Reading, GB", viewModel.weatherUiState.value.data?.getLocationName(Locale.UK))
        assertFalse(viewModel.isSearchMode.value)
    }

    @Test
    fun `opening the app from the widget never loads the current location`() = runTest(testDispatcher) {
        widgetPlaceRepository.setWidgetPlace(place("Reading", "GB", Coordinates(latitude = 51.45, longitude = -0.97)))
        widgetPlaceRepository.readDelayMs = 20
        collectUiStates()

        viewModel.showWidgetPlace()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        assertEquals("Reading, GB", viewModel.weatherUiState.value.data?.getLocationName(Locale.UK))
        assertEquals(0, locationRepository.currentLocationRequests)
    }

    @Test
    fun `tapping the widget while the weather on screen is updating keeps loading until the widget's place is ready`() = runTest(testDispatcher) {
        widgetPlaceRepository.setWidgetPlace(place("Reading", "GB", Coordinates(latitude = 51.45, longitude = -0.97)))
        widgetPlaceRepository.readDelayMs = 20
        collectUiStates()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()
        weatherRepository.refreshDelayMs = 10

        viewModel.handlePermissionResult(isGranted = true)
        viewModel.showWidgetPlace()
        advanceTimeBy(15.milliseconds)
        assertTrue(viewModel.weatherUiState.value.isLoading)

        advanceUntilIdle()
        assertEquals("Reading, GB", viewModel.weatherUiState.value.data?.getLocationName(Locale.UK))
    }

    @Test
    fun `opening the app from the widget with no chosen place loads the current location`() = runTest(testDispatcher) {
        widgetPlaceRepository.readDelayMs = 20
        collectUiStates()

        viewModel.showWidgetPlace()
        viewModel.handlePermissionResult(isGranted = true)
        advanceUntilIdle()

        assertEquals(1, locationRepository.currentLocationRequests)
        assertFalse(viewModel.weatherUiState.value.isLoading)
    }

    // --- Search typing ---
    // Which text is long enough is the use case's rule, tested in SearchPlacesUseCaseTest

    @Test
    fun `searches only after the user stops typing for 500 ms`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.enterSearchMode()

        viewModel.onSearchTextChange("london")
        advanceTimeBy((SEARCH_DEBOUNCE_MS - 1).milliseconds)
        assertEquals(emptyList<String>(), locationRepository.searchedQueries)

        advanceTimeBy(1.milliseconds)
        runCurrent()
        assertEquals(listOf("london"), locationRepository.searchedQueries)
    }

    @Test
    fun `typing quickly searches only the last text`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.enterSearchMode()

        listOf("lond", "londo", "london").forEach { text ->
            viewModel.onSearchTextChange(text)
            advanceTimeBy(TIME_SHORTER_THAN_SEARCH_DEBOUNCE_MS.milliseconds)
        }
        advanceUntilIdle()

        assertEquals(listOf("london"), locationRepository.searchedQueries)
    }

    @Test
    fun `entering search mode does not search`() = runTest(testDispatcher) {
        collectUiStates()

        viewModel.enterSearchMode()
        advanceUntilIdle()

        assertEquals(emptyList<String>(), locationRepository.searchedQueries)
    }

    @Test
    fun `text too short to search does not search`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.enterSearchMode()

        viewModel.onSearchTextChange("lo")
        advanceUntilIdle()

        assertEquals(emptyList<String>(), locationRepository.searchedQueries)
    }

    @Test
    fun `deleting text below the minimum length clears the results`() = runTest(testDispatcher) {
        locationRepository.searchResult = Result.Success(listOf(place("London", "GB")))
        locationRepository.searchDelayMs = TIME_SHORTER_THAN_SEARCH_DEBOUNCE_MS // the response comes back after the text has changed
        collectUiStates()
        viewModel.enterSearchMode()
        viewModel.onSearchTextChange("london")
        advanceUntilIdle()

        viewModel.onSearchTextChange("lo")
        advanceUntilIdle()

        assertEquals(emptyList<Place>(), viewModel.searchUiState.value.results)
    }

    @Test
    fun `leaving search mode before the debounce ends does not search`() = runTest(testDispatcher) {
        collectUiStates()
        viewModel.enterSearchMode()

        viewModel.onSearchTextChange("london")
        advanceTimeBy(TIME_SHORTER_THAN_SEARCH_DEBOUNCE_MS.milliseconds)
        viewModel.exitSearchMode()
        advanceUntilIdle()

        assertEquals(emptyList<String>(), locationRepository.searchedQueries)
    }

    // --- Helpers ---

    // The UI states use WhileSubscribed, so they only update while something collects them
    private fun TestScope.collectUiStates() {
        backgroundScope.launch { viewModel.weatherUiState.collect {} }
        backgroundScope.launch { viewModel.searchUiState.collect {} }
    }

    private fun place(name: String, country: String, coordinates: Coordinates = Coordinates(latitude = 0.0, longitude = 0.0)) =
        Place(name = name, country = country, coordinates = coordinates)

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 500L
        const val TIME_SHORTER_THAN_SEARCH_DEBOUNCE_MS = 100L
    }
}
