package com.sushanth.hopshare

import com.sushanth.hopshare.data.local.InMemoryPriceHistoryRepository
import com.sushanth.hopshare.data.provider.ProviderManager
import com.sushanth.hopshare.domain.model.FareEstimate
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BugFixRegressionTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: RideSearchViewModel

    private val pickup = LocationPoint(12.9716, 77.5946, "MG Road Metro")
    private val drop = LocationPoint(12.9830, 77.7500, "Whitefield ITPL Gate")

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = RideSearchViewModel(CompareRidesUseCase(ProviderManager(), InMemoryPriceHistoryRepository()))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `startup location request runs only once per view model`() {
        assertTrue(viewModel.consumeStartupLocationRequest())
        assertFalse(viewModel.consumeStartupLocationRequest()) // e.g. after a screen rotation
    }

    @Test
    fun `closing preferences opened from the ride list returns to the ride list`() = runTest(testDispatcher) {
        viewModel.setOrigin(pickup)
        viewModel.setDestination(drop)
        viewModel.compareRides()
        advanceUntilIdle()
        assertEquals(BottomSheetState.RESULTS, viewModel.sheetState.value)

        viewModel.setSheetState(BottomSheetState.EXPANDED)
        viewModel.setSheetState(BottomSheetState.COLLAPSED)
        advanceUntilIdle()

        assertEquals(BottomSheetState.RESULTS, viewModel.sheetState.value)
        assertTrue(viewModel.uiState.value is SearchUiState.Success)
    }

    @Test
    fun `closing preferences opened from home goes back home`() {
        viewModel.setSheetState(BottomSheetState.EXPANDED)
        viewModel.setSheetState(BottomSheetState.COLLAPSED)
        assertEquals(BottomSheetState.COLLAPSED, viewModel.sheetState.value)
    }

    @Test
    fun `clearing user data resets results and keeps the passenger setting`() = runTest(testDispatcher) {
        viewModel.setPassengers(3)
        viewModel.setOrigin(pickup)
        viewModel.setDestination(drop)
        viewModel.compareRides()
        advanceUntilIdle()

        viewModel.clearAllUserData()
        advanceUntilIdle()

        assertEquals(SearchUiState.Idle, viewModel.uiState.value)
        assertEquals(BottomSheetState.COLLAPSED, viewModel.sheetState.value)
        assertEquals(3, viewModel.passengers.value)
        assertTrue(viewModel.recentLocations.value.isEmpty())
    }

    private fun rideWithSavings(savings: Double) = RideOption(
        id = "r",
        provider = ProviderType.UBER,
        vehicleCategory = VehicleCategory.CAB_ECONOMY,
        pickupPoint = PickupPoint("cand", pickup, 200.0, 3, false),
        fare = FareEstimate(baseFare = 50.0, distanceFare = 40.0, timeFare = 5.0, taxesAndFees = 5.0, totalFare = 100.0),
        capacity = 4,
        estimatedWaitMinutes = 4,
        bookingDeepLink = "https://example.com",
        bookingWebFallback = "https://example.com",
        savingsAgainstOriginalPickup = savings
    )

    @Test
    fun `savings under half a rupee are not shown as Save 0`() {
        val tiny = rideWithSavings(0.3)
        assertFalse(tiny.isWalkingRecommended)
        assertEquals("", tiny.formattedSavings)

        val real = rideWithSavings(12.4)
        assertTrue(real.isWalkingRecommended)
        assertEquals("Save ₹12", real.formattedSavings)
    }
}
