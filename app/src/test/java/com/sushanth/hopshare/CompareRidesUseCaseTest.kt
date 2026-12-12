package com.sushanth.hopshare

import com.sushanth.hopshare.data.local.InMemoryPriceHistoryRepository
import com.sushanth.hopshare.data.provider.ProviderManager
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.VehicleCategory
import com.sushanth.hopshare.domain.usecase.CompareRidesUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CompareRidesUseCaseTest {

    private lateinit var priceHistoryRepo: InMemoryPriceHistoryRepository
    private lateinit var providerManager: ProviderManager
    private lateinit var compareRidesUseCase: CompareRidesUseCase

    private val origin = LocationPoint(12.9716, 77.5946, "MG Road Metro")
    private val destination = LocationPoint(12.9352, 77.6245, "Koramangala Sony World")

    @Before
    fun setUp() {
        priceHistoryRepo = InMemoryPriceHistoryRepository()
        providerManager = ProviderManager()
        compareRidesUseCase = CompareRidesUseCase(providerManager, priceHistoryRepo)
    }

    @Test
    fun `test end-to-end compare rides execution for single passenger`() = runBlocking {
        val result = compareRidesUseCase.execute(
            origin = origin,
            destination = destination,
            passengers = 1,
            maxWalkingDistanceMeters = 300.0
        )

        assertNotNull(result.recommendedRide)
        assertTrue(result.allEligibleRides.isNotEmpty())
        assertTrue(result.candidatePickups.size >= 2)
        // Bike or Auto should be eligible for 1 passenger
        assertTrue(result.allEligibleRides.any { it.vehicleCategory == VehicleCategory.BIKE || it.vehicleCategory == VehicleCategory.AUTO })
        // Observations should be recorded
        assertTrue(priceHistoryRepo.getAllObservations().isNotEmpty())
    }

    @Test
    fun `test compare rides for family of 4 strictly filters out autos and bikes`() = runBlocking {
        val result = compareRidesUseCase.execute(
            origin = origin,
            destination = destination,
            passengers = 4,
            maxWalkingDistanceMeters = 300.0
        )

        assertNotNull(result.recommendedRide)
        assertTrue(result.allEligibleRides.all { it.capacity >= 4 })
        assertTrue(result.allEligibleRides.none { it.vehicleCategory == VehicleCategory.BIKE })
        assertTrue(result.allEligibleRides.none { it.vehicleCategory == VehicleCategory.AUTO })
    }

    @Test
    fun `test zero walking radius compares only original doorstep pickup`() = runBlocking {
        val result = compareRidesUseCase.execute(
            origin = origin,
            destination = destination,
            passengers = 2,
            maxWalkingDistanceMeters = 0.0
        )

        assertEquals(1, result.candidatePickups.size)
        assertTrue(result.candidatePickups.first().isOriginalPickup)
        assertTrue(result.allEligibleRides.all { it.pickupPoint.isOriginalPickup })
    }
}
