package com.sushanth.hopshare

import com.sushanth.hopshare.data.local.InMemoryPriceHistoryRepository
import com.sushanth.hopshare.data.location.NoOpLocationService
import com.sushanth.hopshare.data.provider.ProviderManager
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.usecase.CompareRidesUseCase
import com.sushanth.hopshare.ui.components.BottomSheetState
import com.sushanth.hopshare.ui.viewmodel.RideSearchViewModel
import com.sushanth.hopshare.ui.viewmodel.SearchUiState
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RideSearchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var priceHistoryRepo: InMemoryPriceHistoryRepository
    private lateinit var providerManager: ProviderManager
    private lateinit var compareRidesUseCase: CompareRidesUseCase
    private lateinit var viewModel: RideSearchViewModel

    private val hubWhitefield = LocationPoint(12.9830, 77.7500, "Whitefield ITPL Gate")

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        priceHistoryRepo = InMemoryPriceHistoryRepository()
        providerManager = ProviderManager()
        compareRidesUseCase = CompareRidesUseCase(providerManager, priceHistoryRepo)
        viewModel = RideSearchViewModel(compareRidesUseCase)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `test initial state defaults`() {
        assertEquals(BottomSheetState.COLLAPSED, viewModel.sheetState.value)
        assertEquals(1, viewModel.passengers.value)
        assertEquals(300.0, viewModel.maxWalkingDistanceMeters.value, 0.01)
        assertFalse(viewModel.isManualPickup.value)
        assertFalse(viewModel.isGpsActive.value)
        assertTrue(viewModel.candidatePickups.value.isNotEmpty())
        assertEquals(SearchUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `test sheet state transitions between collapsed, expanded and results`() {
        viewModel.setSheetState(BottomSheetState.EXPANDED)
        assertEquals(BottomSheetState.EXPANDED, viewModel.sheetState.value)

        viewModel.setSheetState(BottomSheetState.COLLAPSED)
        assertEquals(BottomSheetState.COLLAPSED, viewModel.sheetState.value)

        viewModel.setSheetState(BottomSheetState.RESULTS)
        assertEquals(BottomSheetState.RESULTS, viewModel.sheetState.value)
    }

    @Test
    fun `test setting origin marks manual pickup and updates candidate points`() {
        viewModel.setOrigin(hubWhitefield)

        assertEquals(hubWhitefield, viewModel.origin.value)
        assertTrue(viewModel.isManualPickup.value)
        assertFalse(viewModel.isGpsActive.value)
        // Original pickup of candidates should match new origin
        val originalCandidate = viewModel.candidatePickups.value.first()
        assertEquals(hubWhitefield.name, originalCandidate.location.name)
    }

    @Test
    fun `test swap origin and destination`() {
        val origBefore = viewModel.origin.value
        val destBefore = viewModel.destination.value

        viewModel.swapOriginAndDestination()

        assertEquals(destBefore, viewModel.origin.value)
        assertEquals(origBefore, viewModel.destination.value)
    }

    @Test
    fun `test passenger count changes and limits to 1 to 6`() {
        viewModel.setPassengers(4)
        assertEquals(4, viewModel.passengers.value)

        viewModel.setPassengers(0)
        assertEquals(1, viewModel.passengers.value)

        viewModel.setPassengers(10)
        assertEquals(6, viewModel.passengers.value)
    }

    @Test
    fun `test raising passengers above vehicle capacity clears the vehicle choice`() {
        viewModel.setPassengers(1)
        viewModel.setSelectedVehicleCategory(com.sushanth.hopshare.domain.model.VehicleCategory.AUTO)

        viewModel.setPassengers(3)
        assertEquals(com.sushanth.hopshare.domain.model.VehicleCategory.AUTO, viewModel.selectedVehicleCategory.value)

        viewModel.setPassengers(4)
        assertEquals(null, viewModel.selectedVehicleCategory.value)
    }

    @Test
    fun `test walking radius change updates candidate pickup list count`() {
        // Zero radius should produce only the doorstep pickup
        viewModel.setWalkingRadius(0.0)
        assertEquals(1, viewModel.candidatePickups.value.size)
        assertTrue(viewModel.candidatePickups.value.first().isOriginalPickup)

        // 800m radius should include multiple candidate points
        viewModel.setWalkingRadius(800.0)
        assertTrue(viewModel.candidatePickups.value.size >= 4)
    }

    @Test
    fun `test compare rides updates UI state to Success and expands sheet to results`() = runTest {
        viewModel.compareRides()
        advanceUntilIdle()

        assertEquals(BottomSheetState.RESULTS, viewModel.sheetState.value)
        assertTrue(viewModel.uiState.value is SearchUiState.Success)

        val successState = viewModel.uiState.value as SearchUiState.Success
        assertNotNull(successState.result.recommendedRide)
        assertTrue(successState.filteredRides.isNotEmpty())
    }

    @Test
    fun `test group size mode lists every vehicle type even with a saved vehicle choice`() = runTest {
        viewModel.setPrimaryPreferenceMode(com.sushanth.hopshare.data.local.RidePreferenceMode.PASSENGER_COUNT)
        viewModel.setSelectedVehicleCategory(com.sushanth.hopshare.domain.model.VehicleCategory.CAB_ECONOMY)
        viewModel.compareRides()
        advanceUntilIdle()

        val state = viewModel.uiState.value as SearchUiState.Success
        assertEquals(null, state.selectedCategory)
        assertTrue(state.filteredRides.map { it.vehicleCategory }.distinct().size > 1)
        assertTrue(state.filteredRides.any { it.id == state.result.recommendedRide?.id })
    }

    @Test
    fun `test shrinking walk radius drops a pickup filter that is now out of range`() = runTest {
        viewModel.setWalkingRadius(800.0)
        val farPickup = viewModel.candidatePickups.value.last { !it.isOriginalPickup }
        viewModel.selectCandidate(farPickup.id)

        viewModel.setWalkingRadius(0.0)
        assertEquals(null, viewModel.selectedCandidateId.value)
    }

    @Test
    fun `test selecting alternative pickup candidate filters ride options`() = runTest {
        viewModel.compareRides()
        advanceUntilIdle()

        val successState = viewModel.uiState.value as SearchUiState.Success
        val candidate = successState.result.candidatePickups.firstOrNull { !it.isOriginalPickup }

        if (candidate != null) {
            viewModel.selectCandidate(candidate.id)
            val updatedState = viewModel.uiState.value as SearchUiState.Success
            assertEquals(candidate.id, updatedState.selectedPickupId)
            assertTrue(updatedState.filteredRides.all { it.pickupPoint.id == candidate.id })
        }
    }

    @Test
    fun `test location service integration retrieves GPS location`() = runTest {
        val gpsLocation = LocationPoint(12.9279, 77.6271, "Koramangala 4th Block", "GPS Verified")
        val mockLocationService = NoOpLocationService(stubLocation = gpsLocation, hasPermission = true)
        val vmWithLocation = RideSearchViewModel(compareRidesUseCase, mockLocationService)

        vmWithLocation.requestCurrentGpsLocation()
        advanceUntilIdle()

        assertEquals(gpsLocation, vmWithLocation.origin.value)
        assertFalse(vmWithLocation.isManualPickup.value)
        assertTrue(vmWithLocation.isGpsActive.value)
    }

    @Test
    fun `picking a pickup before any drop moves the search on to the drop`() = runTest {
        assertFalse(viewModel.isDestinationChosen.value)
        viewModel.openLocationSearch(isForDestination = false)

        viewModel.selectLocationFromSearch(hubWhitefield, isDestination = false)
        advanceUntilIdle()

        assertEquals(hubWhitefield, viewModel.origin.value)
        assertTrue(viewModel.isLocationSearchOpen.value)
        assertTrue(viewModel.isSearchingDestination.value)
        assertEquals(SearchUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `a pickup in another city shows an error instead of absurd fares`() = runTest {
        // The emulator's default GPS fix (Mountain View) with a Bengaluru drop.
        viewModel.setOrigin(LocationPoint(37.4220, -122.0841, "Vista del Lago Road"))
        viewModel.setDestination(hubWhitefield)

        viewModel.compareRides()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state is SearchUiState.Error)
        assertTrue((state as SearchUiState.Error).message.contains("too far apart"))
    }

    @Test
    fun `picking a drop closes the search and compares rides`() = runTest {
        viewModel.openLocationSearch(isForDestination = true)

        viewModel.selectLocationFromSearch(hubWhitefield, isDestination = true)
        advanceUntilIdle()

        assertTrue(viewModel.isDestinationChosen.value)
        assertFalse(viewModel.isLocationSearchOpen.value)
        assertEquals(BottomSheetState.RESULTS, viewModel.sheetState.value)
        assertTrue(viewModel.uiState.value is SearchUiState.Success)
    }

    @Test
    fun `dropped pin is labelled by the nearest known place`() {
        viewModel.openPinSelectionMode(isForDestination = true)

        // ~200 m from MG Road Metro Station
        viewModel.updatePinSelectedLocation(LocationPoint(12.9734, 77.5946, "Pinned location", "raw"))
        assertEquals("Near MG Road Metro Station", viewModel.pinSelectedLocation.value?.name)

        // Far outside Bengaluru: no place nearby
        viewModel.updatePinSelectedLocation(LocationPoint(15.0, 75.0, "Pinned location", "raw"))
        assertEquals("Pinned location", viewModel.pinSelectedLocation.value?.name)
    }

    @Test
    fun `cancelling the map picker returns to place search for the same field`() {
        viewModel.openLocationSearch(isForDestination = true)
        viewModel.openPinSelectionMode(isForDestination = true)
        assertFalse(viewModel.isLocationSearchOpen.value)

        viewModel.cancelPinSelection()

        assertFalse(viewModel.isPinSelectionMode.value)
        assertTrue(viewModel.isLocationSearchOpen.value)
        assertTrue(viewModel.isSearchingDestination.value)
    }

    @Test
    fun `confirming a pickup pin with no drop yet opens the drop search`() {
        viewModel.openPinSelectionMode(isForDestination = false)
        viewModel.updatePinSelectedLocation(hubWhitefield)

        viewModel.confirmPinSelection()

        assertFalse(viewModel.isPinSelectionMode.value)
        assertTrue(viewModel.isLocationSearchOpen.value)
        assertTrue(viewModel.isSearchingDestination.value)
    }
}
