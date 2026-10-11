package com.sushanth.hopshare

import com.sushanth.hopshare.data.local.InMemoryPriceHistoryRepository
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PriceObservation
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.VehicleCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.UUID

class PriceHistoryTest {

    private lateinit var repository: InMemoryPriceHistoryRepository
    private val origin = LocationPoint(12.9800, 77.6400, "Indiranagar 100ft Rd")
    private val destination = LocationPoint(12.9300, 77.6200, "Koramangala 5th Block")

    @Before
    fun setUp() {
        repository = InMemoryPriceHistoryRepository()
    }

    @Test
    fun `test repository calculates min median max accurately`() {
        // Clear seeded data for a controlled test
        repository.clearAllHistory()

        val fares = listOf(100.0, 150.0, 200.0, 250.0, 300.0)
        fares.forEach { fare ->
            repository.recordObservation(
                PriceObservation(
                    id = UUID.randomUUID().toString(),
                    provider = ProviderType.UBER,
                    originAreaHash = origin.toPrivacyAreaHash(),
                    destAreaHash = destination.toPrivacyAreaHash(),
                    vehicleCategory = VehicleCategory.CAB_ECONOMY,
                    fareAmount = fare,
                    currency = "INR",
                    distanceKm = 6.0
                )
            )
        }

        val summary = repository.getSummaryForRoute(origin, destination)
        assertNotNull(summary)
        assertEquals(100.0, summary?.minObservedFare ?: 0.0, 0.01)
        assertEquals(200.0, summary?.medianObservedFare ?: 0.0, 0.01)
        assertEquals(300.0, summary?.maxObservedFare ?: 0.0, 0.01)
        assertEquals(5, summary?.sampleCount)
    }

    @Test
    fun `test provider breakdown calculation`() {
        repository.clearAllHistory()

        repository.recordObservation(
            PriceObservation(
                id = "1",
                provider = ProviderType.UBER,
                originAreaHash = origin.toPrivacyAreaHash(),
                destAreaHash = destination.toPrivacyAreaHash(),
                vehicleCategory = VehicleCategory.CAB_ECONOMY,
                fareAmount = 200.0,
                distanceKm = 6.0
            )
        )
        repository.recordObservation(
            PriceObservation(
                id = "2",
                provider = ProviderType.OLA,
                originAreaHash = origin.toPrivacyAreaHash(),
                destAreaHash = destination.toPrivacyAreaHash(),
                vehicleCategory = VehicleCategory.CAB_ECONOMY,
                fareAmount = 180.0,
                distanceKm = 6.0
            )
        )

        val summary = repository.getSummaryForRoute(origin, destination)
        assertNotNull(summary)
        assertEquals(200.0, summary?.providerBreakdowns?.get(ProviderType.UBER) ?: 0.0, 0.01)
        assertEquals(180.0, summary?.providerBreakdowns?.get(ProviderType.OLA) ?: 0.0, 0.01)
    }

    @Test
    fun `test clearing all history empties observations`() {
        assertTrue(repository.getAllObservations().isNotEmpty())
        repository.clearAllHistory()
        assertTrue(repository.getAllObservations().isEmpty())
    }

    @Test
    fun `test purging observations older than days`() {
        repository.clearAllHistory()
        val oldTimestamp = System.currentTimeMillis() - (100L * 24 * 60 * 60 * 1000) // 100 days ago
        val recentTimestamp = System.currentTimeMillis()

        repository.recordObservation(
            PriceObservation(
                id = "old",
                provider = ProviderType.UBER,
                originAreaHash = origin.toPrivacyAreaHash(),
                destAreaHash = destination.toPrivacyAreaHash(),
                vehicleCategory = VehicleCategory.CAB_ECONOMY,
                fareAmount = 150.0,
                distanceKm = 5.0,
                timestampMillis = oldTimestamp
            )
        )
        repository.recordObservation(
            PriceObservation(
                id = "recent",
                provider = ProviderType.UBER,
                originAreaHash = origin.toPrivacyAreaHash(),
                destAreaHash = destination.toPrivacyAreaHash(),
                vehicleCategory = VehicleCategory.CAB_ECONOMY,
                fareAmount = 180.0,
                distanceKm = 5.0,
                timestampMillis = recentTimestamp
            )
        )

        repository.purgeObservationsOlderThan(90)
        val remaining = repository.getAllObservations()
        assertEquals(1, remaining.size)
        assertEquals("recent", remaining.first().id)
    }
}
