package com.sushanth.hopshare

import com.sushanth.hopshare.data.local.InMemoryPriceHistoryRepository
import com.sushanth.hopshare.data.location.PlacesSearchService
import com.sushanth.hopshare.data.location.SearchResultItem
import com.sushanth.hopshare.data.provider.ProviderManager
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.usecase.CompareRidesUseCase
import com.sushanth.hopshare.ui.viewmodel.RideSearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/** ViewModel place-search flow: instant local matches, online results merged after the debounce, offline fallback. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlacesSearchFlowTest {

    private val dispatcher = StandardTestDispatcher()
    private val localHit = SearchResultItem(LocationPoint(12.9716, 77.5946, "MG Road Metro Station", "MG Road"), true, "Metro Station")
    private val onlineHit = SearchResultItem(LocationPoint(12.9758, 77.6050, "MG Road Boulevard", "Trinity Circle"), true, "Street")

    private class FakePlaces(
        private val local: List<SearchResultItem>,
        private val online: () -> List<SearchResultItem>
    ) : PlacesSearchService {
        var onlineCalls = 0
        var lastNear: LocationPoint? = null
        override fun searchLocal(query: String) = if (query.isBlank()) emptyList() else local
        override suspend fun searchOnline(query: String, near: LocationPoint?): List<SearchResultItem> {
            onlineCalls++
            lastNear = near
            return online()
        }
        override suspend fun searchPlaces(query: String, categoryFilter: String?, near: LocationPoint?) = local
        override fun getPopularHubs() = emptyList<SearchResultItem>()
        override fun getRecentSearches() = emptyList<LocationPoint>()
        override fun addRecentSearch(location: LocationPoint) {}
        override fun clearRecentSearches() {}
    }

    private fun viewModel(places: PlacesSearchService) = RideSearchViewModel(
        CompareRidesUseCase(ProviderManager(), InMemoryPriceHistoryRepository()),
        placesSearchService = places
    )

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `local matches show instantly and online results merge in after the pause`() = runTest {
        val places = FakePlaces(listOf(localHit)) { listOf(onlineHit) }
        val vm = viewModel(places)
        vm.openLocationSearch(isForDestination = true)

        vm.onPlacesQueryChanged("mg road")
        assertEquals(listOf(localHit), vm.placesSearchResults.value)
        assertTrue(vm.isPlacesSearchLoading.value)

        advanceUntilIdle()
        assertEquals(listOf(localHit, onlineHit), vm.placesSearchResults.value)
        assertFalse(vm.isPlacesSearchLoading.value)
        assertEquals(vm.origin.value, places.lastNear)
    }

    @Test
    fun `fast typing only sends one online lookup`() = runTest {
        val places = FakePlaces(listOf(localHit)) { listOf(onlineHit) }
        val vm = viewModel(places)
        vm.openLocationSearch(isForDestination = true)

        vm.onPlacesQueryChanged("mg r")
        vm.onPlacesQueryChanged("mg ro")
        vm.onPlacesQueryChanged("mg road")
        advanceUntilIdle()

        assertEquals(1, places.onlineCalls)
    }

    @Test
    fun `offline search keeps local matches and flags the screen`() = runTest {
        val places = FakePlaces(listOf(localHit)) { throw IOException("offline") }
        val vm = viewModel(places)
        vm.openLocationSearch(isForDestination = true)

        vm.onPlacesQueryChanged("mg road")
        advanceUntilIdle()

        assertEquals(listOf(localHit), vm.placesSearchResults.value)
        assertTrue(vm.placesSearchOffline.value)
        assertFalse(vm.isPlacesSearchLoading.value)
    }

    @Test
    fun `short queries stay local`() = runTest {
        val places = FakePlaces(listOf(localHit)) { listOf(onlineHit) }
        val vm = viewModel(places)
        vm.openLocationSearch(isForDestination = true)

        vm.onPlacesQueryChanged("mg")
        advanceUntilIdle()

        assertEquals(0, places.onlineCalls)
        assertFalse(vm.isPlacesSearchLoading.value)
    }
}
