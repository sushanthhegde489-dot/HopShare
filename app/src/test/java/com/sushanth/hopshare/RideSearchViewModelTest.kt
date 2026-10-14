package com.sushanth.hopshare

import com.sushanth.hopshare.data.local.InMemoryPriceHistoryRepository
import com.sushanth.hopshare.data.location.NoOpLocationService
import com.sushanth.hopshare.data.provider.ProviderManager
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.VehicleCategory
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
import org.junit.Assert.assertNull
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

    private val hubIndiranagar = LocationPoint(12.9784, 77.6408, "Indiranagar 100ft Rd")
    private val hubKoramangala = LocationPoint(12.9352, 77.6245, "Koramangala Sony World")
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
}
