package com.sushanth.hopshare

import com.sushanth.hopshare.data.local.RidePreferenceMode
import com.sushanth.hopshare.domain.fare.FareEngine
import com.sushanth.hopshare.domain.model.FareEstimate
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FareEnginePreferenceTest {

    private val originPoint = LocationPoint(12.9716, 77.5946, "MG Road Metro")
    private val pickupPoint = PickupPoint(
        id = "orig_1",
        location = originPoint,
        walkingDistanceMeters = 0.0,
        estimatedWalkingMinutes = 0,
        isOriginalPickup = true
    )

    private fun createOption(
        id: String,
        provider: ProviderType,
        vehicle: VehicleCategory,
        fareAmount: Double,
        capacity: Int = vehicle.maxPassengers
    ): RideOption {
        return RideOption(
            id = id,
            provider = provider,
            vehicleCategory = vehicle,
            pickupPoint = pickupPoint,
            fare = FareEstimate(
                baseFare = fareAmount * 0.7,
                distanceFare = fareAmount * 0.2,
                timeFare = fareAmount * 0.1,
                taxesAndFees = 0.0,
                surgeMultiplier = 1.0,
                totalFare = fareAmount
            ),
            estimatedWaitMinutes = 3,
            bookingDeepLink = "hopshare://test",
            bookingWebFallback = "https://hopshare.test",
            capacity = capacity
        )
    }

    @Test
    fun multiPassengerGroup_selectingBikeCategory_isStrictlyRejectedForSafety() {
        val bikeRide = createOption("rapido_bike", ProviderType.RAPIDO, VehicleCategory.BIKE, 45.0, capacity = 1)
        val autoRide = createOption("ola_auto", ProviderType.OLA, VehicleCategory.AUTO, 90.0, capacity = 3)
        val cabRide = createOption("uber_cab", ProviderType.UBER, VehicleCategory.CAB_ECONOMY, 150.0, capacity = 4)

        val rides = listOf(bikeRide, autoRide, cabRide)

        // Group of 3 passengers in RIDE_TYPE mode with BIKE selected:
        // Must be rejected by safety check
        val (recommended, eligible) = FareEngine.rankAndRecommendWithPreference(
            rawOptions = rides,
            requiredPassengers = 3,
            maxWalkingDistanceMeters = 500.0,
            primaryMode = RidePreferenceMode.RIDE_TYPE,
            preferredVehicleCategory = VehicleCategory.BIKE
        )

        assertNull("Selecting Bike for a group of 3 passengers must not produce a recommendation", recommended)
        assertTrue("Eligible rides must not recommend the unsafe bike for group > 1", eligible.none { it.id == "rapido_bike" })
    }

    @Test
    fun singlePassenger_selectingBikeCategory_recommendsBike() {
        val bikeRide = createOption("rapido_bike", ProviderType.RAPIDO, VehicleCategory.BIKE, 45.0, capacity = 1)
        val autoRide = createOption("ola_auto", ProviderType.OLA, VehicleCategory.AUTO, 90.0, capacity = 3)

        val rides = listOf(bikeRide, autoRide)

        val (recommended, eligible) = FareEngine.rankAndRecommendWithPreference(
            rawOptions = rides,
            requiredPassengers = 1,
            maxWalkingDistanceMeters = 500.0,
            primaryMode = RidePreferenceMode.RIDE_TYPE,
            preferredVehicleCategory = VehicleCategory.BIKE
        )

        assertNotNull(recommended)
        assertEquals("rapido_bike", recommended?.id)
        assertEquals(1, eligible.size)
    }

    @Test
    fun passengerCountMode_strictlyFiltersOutVehiclesWithUndersizedCapacity() {
        val bikeRide = createOption("rapido_bike", ProviderType.RAPIDO, VehicleCategory.BIKE, 40.0, capacity = 1)
        val autoRide = createOption("ola_auto", ProviderType.OLA, VehicleCategory.AUTO, 80.0, capacity = 3)
        val cabRide = createOption("uber_go", ProviderType.UBER, VehicleCategory.CAB_ECONOMY, 140.0, capacity = 4)
        val xlRide = createOption("uber_xl", ProviderType.UBER, VehicleCategory.CAB_XL, 220.0, capacity = 6)

        val rides = listOf(bikeRide, autoRide, cabRide, xlRide)

        // 4 Passengers
        val (recommended, eligible) = FareEngine.rankAndRecommendWithPreference(
            rawOptions = rides,
            requiredPassengers = 4,
            maxWalkingDistanceMeters = 500.0,
            primaryMode = RidePreferenceMode.PASSENGER_COUNT,
            preferredVehicleCategory = null
        )

        // Bike (1) and Auto (3) should be filtered out
        assertFalse(eligible.any { it.vehicleCategory == VehicleCategory.BIKE })
        assertFalse(eligible.any { it.vehicleCategory == VehicleCategory.AUTO })
        assertTrue(eligible.any { it.vehicleCategory == VehicleCategory.CAB_ECONOMY })
        assertTrue(eligible.any { it.vehicleCategory == VehicleCategory.CAB_XL })
        assertEquals("uber_go", recommended?.id)
    }

    @Test
    fun familyGroupOfSix_onlyXlIsEligible() {
        val autoRide = createOption("ola_auto", ProviderType.OLA, VehicleCategory.AUTO, 80.0, capacity = 3)
        val cabRide = createOption("uber_go", ProviderType.UBER, VehicleCategory.CAB_ECONOMY, 140.0, capacity = 4)
        val xlRide = createOption("uber_xl", ProviderType.UBER, VehicleCategory.CAB_XL, 220.0, capacity = 6)

        val rides = listOf(autoRide, cabRide, xlRide)

        val (recommended, eligible) = FareEngine.rankAndRecommendWithPreference(
            rawOptions = rides,
            requiredPassengers = 6,
            maxWalkingDistanceMeters = 500.0,
            primaryMode = RidePreferenceMode.PASSENGER_COUNT,
            preferredVehicleCategory = null
        )

        assertEquals(1, eligible.size)
        assertEquals("uber_xl", recommended?.id)
    }
}
