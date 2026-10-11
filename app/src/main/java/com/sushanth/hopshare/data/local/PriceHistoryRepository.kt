package com.sushanth.hopshare.data.local

import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PriceObservation
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RoutePriceSummary
import com.sushanth.hopshare.domain.model.VehicleCategory
import java.util.UUID

/**
 * Repository interface for managing anonymized historical ride fare observations.
 */
interface PriceHistoryRepository {
    fun recordObservation(observation: PriceObservation)
    fun recordMultiple(observations: List<PriceObservation>)
    fun getSummaryForRoute(origin: LocationPoint, destination: LocationPoint): RoutePriceSummary?
    fun getAllObservations(): List<PriceObservation>
    fun clearAllHistory()
    fun purgeObservationsOlderThan(days: Int)
}

/**
 * In-memory thread-safe implementation with seed data for urban corridors.
 */
class InMemoryPriceHistoryRepository : PriceHistoryRepository {

    private val observations = mutableListOf<PriceObservation>()

    init {
        seedSampleCorridorData()
    }

    @Synchronized
    override fun recordObservation(observation: PriceObservation) {
        observations.add(observation)
    }

    @Synchronized
    override fun recordMultiple(observations: List<PriceObservation>) {
        this.observations.addAll(observations)
    }

    @Synchronized
    override fun getSummaryForRoute(origin: LocationPoint, destination: LocationPoint): RoutePriceSummary? {
        val origHash = origin.toPrivacyAreaHash()
        val destHash = destination.toPrivacyAreaHash()

        val matching = observations.filter { obs ->
            (obs.originAreaHash == origHash && obs.destAreaHash == destHash) ||
                    // Fallback to general distance match within 2km if exact corridor is sparse
                    (Math.abs(obs.distanceKm - (origin.distanceToMeters(destination) / 1000.0)) < 2.0)
        }

        if (matching.isEmpty()) {
            return null
        }

        val sortedFares = matching.map { it.fareAmount }.sorted()
        val minFare = sortedFares.first()
        val maxFare = sortedFares.last()
        val medianFare = if (sortedFares.size % 2 == 1) {
            sortedFares[sortedFares.size / 2]
        } else {
            (sortedFares[(sortedFares.size / 2) - 1] + sortedFares[sortedFares.size / 2]) / 2.0
        }

        val providerAverages = matching.groupBy { it.provider }
            .mapValues { entry ->
                Math.round(entry.value.map { it.fareAmount }.average() * 10.0) / 10.0
            }

        val latestTimestamp = matching.maxOf { it.timestampMillis }

        return RoutePriceSummary(
            originAreaHash = origHash,
            destAreaHash = destHash,
            minObservedFare = Math.round(minFare * 10.0) / 10.0,
            medianObservedFare = Math.round(medianFare * 10.0) / 10.0,
            maxObservedFare = Math.round(maxFare * 10.0) / 10.0,
            sampleCount = matching.size,
            currency = "INR",
            lastObservedTimestampMillis = latestTimestamp,
            providerBreakdowns = providerAverages
        )
    }

    @Synchronized
    override fun getAllObservations(): List<PriceObservation> = observations.toList()

    @Synchronized
    override fun clearAllHistory() {
        observations.clear()
    }

    @Synchronized
    override fun purgeObservationsOlderThan(days: Int) {
        val threshold = System.currentTimeMillis() - (days * 24L * 60 * 60 * 1000)
        observations.removeAll { it.timestampMillis < threshold }
    }

    private fun seedSampleCorridorData() {
        val now = System.currentTimeMillis()
        val dayMillis = 24L * 60 * 60 * 1000

        // Common Bangalore Corridor: Indiranagar (12.98, 77.64) to Koramangala (12.93, 77.62) ~ 6.5 km
        val pairs = listOf(
            Triple(ProviderType.RAPIDO, VehicleCategory.AUTO, 140.0),
            Triple(ProviderType.NAMMA_YATRI, VehicleCategory.AUTO, 135.0),
            Triple(ProviderType.UBER, VehicleCategory.CAB_ECONOMY, 210.0),
            Triple(ProviderType.OLA, VehicleCategory.CAB_ECONOMY, 215.0),
            Triple(ProviderType.BLUSMART, VehicleCategory.CAB_SEDAN, 240.0),
            Triple(ProviderType.UBER, VehicleCategory.CAB_SEDAN, 260.0),
            Triple(ProviderType.OLA, VehicleCategory.CAB_XL, 390.0)
        )

        for (i in 0..2) {
            val timeOffset = now - (i * dayMillis)
            for ((provider, category, baseFare) in pairs) {
                val variance = ((i % 3) - 1) * 15.0
                observations.add(
                    PriceObservation(
                        id = UUID.randomUUID().toString(),
                        provider = provider,
                        originAreaHash = "12.98,77.64",
                        destAreaHash = "12.93,77.62",
                        vehicleCategory = category,
                        fareAmount = baseFare + variance,
                        currency = "INR",
                        distanceKm = 6.5,
                        timestampMillis = timeOffset
                    )
                )
            }
        }
    }
}
