package com.sushanth.hopshare

import com.sushanth.hopshare.data.provider.BluSmartAdapter
import com.sushanth.hopshare.data.provider.NammaYatriAdapter
import com.sushanth.hopshare.data.provider.OlaAdapter
import com.sushanth.hopshare.data.provider.ProviderManager
import com.sushanth.hopshare.data.provider.RapidoAdapter
import com.sushanth.hopshare.data.provider.RideProviderAdapter
import com.sushanth.hopshare.data.provider.ShoffrAdapter
import com.sushanth.hopshare.data.provider.UberAdapter
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderAdapterTest {

    private val origin = LocationPoint(12.9716, 77.5946, "MG Road Metro")
    private val destination = LocationPoint(12.9352, 77.6245, "Koramangala Sony World")
    private val pickup = PickupPoint("orig_1", origin, 0.0, 0, true)

    @Test
    fun `test Uber adapter generates valid estimates and official deep link`() = runBlocking {
        val adapter = UberAdapter()
        val estimates = adapter.getEstimates(origin, destination, pickup)

        assertTrue(estimates.isNotEmpty())
        assertTrue(estimates.any { it.vehicleCategory == VehicleCategory.CAB_ECONOMY })
        val deepLink = adapter.createBookingIntentUri(origin, destination, VehicleCategory.CAB_ECONOMY)
        assertTrue(deepLink.startsWith("https://m.uber.com/ul/?action=setPickup"))
        assertTrue(deepLink.contains("pickup%5Blatitude%5D=12.9716") || deepLink.contains("pickup[latitude]=12.9716"))
    }

    @Test
    fun `test Ola adapter generates valid olacabs deep link`() = runBlocking {
        val adapter = OlaAdapter()
        val estimates = adapter.getEstimates(origin, destination, pickup)

        assertTrue(estimates.isNotEmpty())
        val deepLink = adapter.createBookingIntentUri(origin, destination, VehicleCategory.CAB_SEDAN)
        assertTrue(deepLink.startsWith("olacabs://app/launch"))
        assertTrue(deepLink.contains("lat=12.9716"))
        assertTrue(deepLink.contains("drop_lat=12.9352"))
    }

    @Test
    fun `test Rapido adapter includes bike with capacity 1 and auto`() = runBlocking {
        val adapter = RapidoAdapter()
        val estimates = adapter.getEstimates(origin, destination, pickup)

        val bikeOption = estimates.find { it.vehicleCategory == VehicleCategory.BIKE }
        assertNotNull(bikeOption)
        assertEquals(1, bikeOption?.capacity)
        val deepLink = adapter.createBookingIntentUri(origin, destination, VehicleCategory.BIKE)
        assertTrue(deepLink.startsWith("rapido://ride"))
    }

    @Test
    fun `test Namma Yatri adapter highlights zero commission`() = runBlocking {
        val adapter = NammaYatriAdapter()
        val estimates = adapter.getEstimates(origin, destination, pickup)

        assertTrue(estimates.isNotEmpty())
        val autoOption = estimates.find { it.vehicleCategory == VehicleCategory.AUTO }
        assertNotNull(autoOption)
        assertTrue(autoOption?.caveats?.any { it.contains("Zero platform commission") } == true)
    }

    @Test
    fun `test BluSmart adapter guarantees zero surge and electric fleet`() = runBlocking {
        val adapter = BluSmartAdapter()
        val estimates = adapter.getEstimates(origin, destination, pickup)

        assertTrue(estimates.isNotEmpty())
        estimates.forEach { option ->
            assertEquals(1.0, option.fare.surgeMultiplier, 0.01)
        }
    }

    @Test
    fun `test Shoffr adapter generates luxury EV booking url`() = runBlocking {
        val adapter = ShoffrAdapter()
        val estimates = adapter.getEstimates(origin, destination, pickup)

        assertTrue(estimates.isNotEmpty())
        val luxury = estimates.first()
        assertEquals(VehicleCategory.LUXURY_EV, luxury.vehicleCategory)
        assertTrue(luxury.bookingWebFallback.contains("https://shoffr.in/book"))
    }

    @Test
    fun `test ProviderManager partial failure isolation and timeouts`() = runBlocking {
        // Create a failing adapter and a timing-out adapter
        val healthyAdapter = object : RideProviderAdapter {
            override val providerType = ProviderType.UBER
            override suspend fun getEstimates(origin: LocationPoint, destination: LocationPoint, pickupPoint: PickupPoint): List<RideOption> {
                return UberAdapter().getEstimates(origin, destination, pickupPoint)
            }
            override fun createBookingIntentUri(origin: LocationPoint, destination: LocationPoint, category: VehicleCategory) = ""
            override fun createWebFallbackUrl(origin: LocationPoint, destination: LocationPoint, category: VehicleCategory) = ""
        }

        val failingAdapter = object : RideProviderAdapter {
            override val providerType = ProviderType.OLA
            override suspend fun getEstimates(origin: LocationPoint, destination: LocationPoint, pickupPoint: PickupPoint): List<RideOption> {
                throw RuntimeException("Network connection reset")
            }
            override fun createBookingIntentUri(origin: LocationPoint, destination: LocationPoint, category: VehicleCategory) = ""
            override fun createWebFallbackUrl(origin: LocationPoint, destination: LocationPoint, category: VehicleCategory) = ""
        }

        val timeoutAdapter = object : RideProviderAdapter {
            override val providerType = ProviderType.BLUSMART
            override suspend fun getEstimates(origin: LocationPoint, destination: LocationPoint, pickupPoint: PickupPoint): List<RideOption> {
                delay(6000L) // Exceeds timeout
                return emptyList()
            }
            override fun createBookingIntentUri(origin: LocationPoint, destination: LocationPoint, category: VehicleCategory) = ""
            override fun createWebFallbackUrl(origin: LocationPoint, destination: LocationPoint, category: VehicleCategory) = ""
        }

        val manager = ProviderManager(adapters = listOf(healthyAdapter, failingAdapter, timeoutAdapter))
        val result = manager.fetchAllEstimates(origin, destination, pickup, timeoutMillis = 500L)

        // Must not crash, healthy adapter's options must be preserved
        assertTrue(result.rideOptions.isNotEmpty())
        assertEquals("Unavailable or timed out", result.providerStatuses[ProviderType.OLA])
        assertEquals("Unavailable or timed out", result.providerStatuses[ProviderType.BLUSMART])
        assertTrue(result.providerStatuses[ProviderType.UBER]?.startsWith("Available") == true)
    }
}
