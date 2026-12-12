package com.sushanth.hopshare

import com.sushanth.hopshare.domain.fare.FareEngine
import com.sushanth.hopshare.domain.model.EstimateSource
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

class FareEngineTest {

    private val originPoint = LocationPoint(12.9716, 77.5946, "MG Road Metro")
    private val altPickupPoint = LocationPoint(12.9720, 77.5950, "Brigade Cross")

    private val originalPickup = PickupPoint(
        id = "orig_1",
        location = originPoint,
        walkingDistanceMeters = 0.0,
        estimatedWalkingMinutes = 0,
        isOriginalPickup = true
    )

    private val nearbyPickup120m = PickupPoint(
        id = "alt_120m",
        location = altPickupPoint,
        walkingDistanceMeters = 120.0,
        estimatedWalkingMinutes = 2,
        isOriginalPickup = false
    )

    private val farPickup450m = PickupPoint(
        id = "alt_450m",
        location = altPickupPoint,
        walkingDistanceMeters = 450.0,
        estimatedWalkingMinutes = 6,
        isOriginalPickup = false
    )

    private fun createOption(
        id: String,
        provider: ProviderType,
        vehicle: VehicleCategory,
        pickup: PickupPoint,
        fareAmount: Double,
        waitMins: Int = 3
    ): RideOption {
        return RideOption(
            id = id,
            provider = provider,
            vehicleCategory = vehicle,
            pickupPoint = pickup,
            fare = FareEstimate(
                baseFare = 50.0,
                distanceFare = fareAmount - 60.0,
                timeFare = 10.0,
                taxesAndFees = 0.0,
                totalFare = fareAmount
            ),
            capacity = vehicle.maxPassengers,
            estimatedWaitMinutes = waitMins,
            bookingDeepLink = "test://book",
            bookingWebFallback = "https://hopshare.test",
            estimateSource = EstimateSource.CALIBRATED_TARIFF
        )
    }

    @Test
    fun `test sorting fares strictly by lowest total price`() {
        val optionA = createOption("1", ProviderType.UBER, VehicleCategory.CAB_SEDAN, originalPickup, 250.0)
        val optionB = createOption("2", ProviderType.OLA, VehicleCategory.CAB_SEDAN, originalPickup, 210.0)
        val optionC = createOption("3", ProviderType.RAPIDO, VehicleCategory.CAB_SEDAN, originalPickup, 230.0)

        val (best, ranked) = FareEngine.rankAndRecommend(
            rawOptions = listOf(optionA, optionB, optionC),
            requiredPassengers = 2,
            maxWalkingDistanceMeters = 300.0
        )

        assertNotNull(best)
        assertEquals("2", best?.id)
        assertEquals(210.0, best?.totalFare ?: 0.0, 0.001)
        assertEquals(listOf("2", "3", "1"), ranked.map { it.id })
    }

    @Test
    fun `test capacity filtering excludes vehicles that cannot legally fit group size`() {
        val bike = createOption("bike", ProviderType.RAPIDO, VehicleCategory.BIKE, originalPickup, 80.0)
        val auto = createOption("auto", ProviderType.OLA, VehicleCategory.AUTO, originalPickup, 140.0)
        val cab = createOption("cab", ProviderType.UBER, VehicleCategory.CAB_ECONOMY, originalPickup, 220.0)
        val xl = createOption("xl", ProviderType.UBER, VehicleCategory.CAB_XL, originalPickup, 380.0)

        val all = listOf(bike, auto, cab, xl)

        // 1 passenger: all eligible
        val (best1, ranked1) = FareEngine.rankAndRecommend(all, 1, 300.0)
        assertEquals("bike", best1?.id)
        assertEquals(4, ranked1.size)

        // 3 passengers: auto, cab, xl eligible; bike excluded
        val (best3, ranked3) = FareEngine.rankAndRecommend(all, 3, 300.0)
        assertEquals("auto", best3?.id)
        assertEquals(3, ranked3.size)
        assertFalse(ranked3.any { it.vehicleCategory == VehicleCategory.BIKE })

        // 4 passengers: cab, xl eligible; bike and auto excluded
        val (best4, ranked4) = FareEngine.rankAndRecommend(all, 4, 300.0)
        assertEquals("cab", best4?.id)
        assertEquals(2, ranked4.size)
        assertFalse(ranked4.any { it.vehicleCategory == VehicleCategory.AUTO })

        // 6 passengers: only XL eligible
        val (best6, ranked6) = FareEngine.rankAndRecommend(all, 6, 300.0)
        assertEquals("xl", best6?.id)
        assertEquals(1, ranked6.size)
    }

    @Test
    fun `test walking radius filter strictly excludes candidates beyond threshold`() {
        val origCab = createOption("orig", ProviderType.UBER, VehicleCategory.CAB_SEDAN, originalPickup, 300.0)
        val nearCab = createOption("near", ProviderType.OLA, VehicleCategory.CAB_SEDAN, nearbyPickup120m, 240.0)
        val farCab = createOption("far", ProviderType.RAPIDO, VehicleCategory.CAB_SEDAN, farPickup450m, 180.0)

        // With 300m limit, farCab (450m) must be excluded even though it has the cheapest fare
        val (best, ranked) = FareEngine.rankAndRecommend(
            rawOptions = listOf(origCab, nearCab, farCab),
            requiredPassengers = 2,
            maxWalkingDistanceMeters = 300.0
        )

        assertNotNull(best)
        assertEquals("near", best?.id)
        assertEquals(2, ranked.size)
        assertFalse(ranked.any { it.id == "far" })
    }

    @Test
    fun `test walking savings calculation and recommendation reason`() {
        val origCab = createOption("orig", ProviderType.UBER, VehicleCategory.CAB_SEDAN, originalPickup, 280.0)
        val nearCab = createOption("near", ProviderType.OLA, VehicleCategory.CAB_SEDAN, nearbyPickup120m, 210.0)

        val (best, _) = FareEngine.rankAndRecommend(
            rawOptions = listOf(origCab, nearCab),
            requiredPassengers = 2,
            maxWalkingDistanceMeters = 300.0
        )

        assertNotNull(best)
        assertEquals("near", best?.id)
        assertEquals(70.0, best?.savingsAgainstOriginalPickup ?: 0.0, 0.001)
        assertTrue(best?.isWalkingRecommended == true)
        assertTrue(best?.recommendationReason?.contains("Walk 120m to save ₹70") == true)
    }

    @Test
    fun `test walking savings compare against same vehicle type at doorstep`() {
        val doorBike = createOption("door_bike", ProviderType.RAPIDO, VehicleCategory.BIKE, originalPickup, 40.0)
        val doorCab = createOption("door_cab", ProviderType.UBER, VehicleCategory.CAB_SEDAN, originalPickup, 280.0)
        val nearCab = createOption("near_cab", ProviderType.OLA, VehicleCategory.CAB_SEDAN, nearbyPickup120m, 210.0)

        val (_, ranked) = FareEngine.rankAndRecommend(
            rawOptions = listOf(doorBike, doorCab, nearCab),
            requiredPassengers = 1,
            maxWalkingDistanceMeters = 300.0
        )

        assertEquals(70.0, ranked.first { it.id == "near_cab" }.savingsAgainstOriginalPickup, 0.001)
        assertEquals(0.0, ranked.first { it.id == "door_bike" }.savingsAgainstOriginalPickup, 0.001)
    }

    @Test
    fun `test deterministic tie breaker using walking distance and wait time`() {
        // Equal fare (₹200), but near (120m) vs far (200m)
        val pickup200m = PickupPoint("alt_200m", altPickupPoint, 200.0, 3, false)
        val optionA = createOption("optA", ProviderType.UBER, VehicleCategory.CAB_SEDAN, pickup200m, 200.0, waitMins = 2)
        val optionB = createOption("optB", ProviderType.OLA, VehicleCategory.CAB_SEDAN, nearbyPickup120m, 200.0, waitMins = 5)

        val (best, _) = FareEngine.rankAndRecommend(
            rawOptions = listOf(optionA, optionB),
            requiredPassengers = 2,
            maxWalkingDistanceMeters = 300.0
        )

        // Lower walking distance (120m vs 200m) breaks tie
        assertEquals("optB", best?.id)

        // When walking distance is also equal (both at nearbyPickup120m), lower wait time breaks tie
        val optionC = createOption("optC", ProviderType.RAPIDO, VehicleCategory.CAB_SEDAN, nearbyPickup120m, 200.0, waitMins = 1)
        val (bestWithWait, _) = FareEngine.rankAndRecommend(
            rawOptions = listOf(optionB, optionC),
            requiredPassengers = 2,
            maxWalkingDistanceMeters = 300.0
        )
        assertEquals("optC", bestWithWait?.id)
    }

    @Test
    fun `test empty list returned when no options satisfy capacity`() {
        val bike = createOption("bike", ProviderType.RAPIDO, VehicleCategory.BIKE, originalPickup, 80.0)

        val (best, ranked) = FareEngine.rankAndRecommend(
            rawOptions = listOf(bike),
            requiredPassengers = 4,
            maxWalkingDistanceMeters = 500.0
        )

        assertNull(best)
        assertTrue(ranked.isEmpty())
    }
}
