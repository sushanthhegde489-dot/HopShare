package com.sushanth.hopshare.data.local

import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PriceObservation
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RoutePriceSummary
import com.sushanth.hopshare.domain.model.VehicleCategory
import kotlin.math.abs
import kotlin.math.roundToLong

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
 * In-memory thread-safe implementation with bounded capacity and seed data for urban corridors.
 */
class InMemoryPriceHistoryRepository(
    seedSampleData: Boolean = true
) : PriceHistoryRepository {

    companion object {
        private const val MAX_OBSERVATIONS_CAPACITY = 500
        private const val DEFAULT_RETENTION_DAYS = 90
    }

    private val observations = ArrayDeque<PriceObservation>(MAX_OBSERVATIONS_CAPACITY)

    init {
        if (seedSampleData) seedSampleCorridorData()
    }

    @Synchronized
    override fun recordObservation(observation: PriceObservation) {
        if (observations.size >= MAX_OBSERVATIONS_CAPACITY) {
            observations.removeFirst()
        }
        observations.addLast(observation)
    }

    @Synchronized
    override fun recordMultiple(observations: List<PriceObservation>) {
        if (observations.isEmpty()) return
        purgeObservationsOlderThan(DEFAULT_RETENTION_DAYS)
        for (obs in observations) {
            if (this.observations.size >= MAX_OBSERVATIONS_CAPACITY) {
                this.observations.removeFirst()
            }
            this.observations.addLast(obs)
        }
    }

    @Synchronized
    override fun getSummaryForRoute(origin: LocationPoint, destination: LocationPoint): RoutePriceSummary? {
        if (observations.isEmpty()) return null

        val origHash = origin.toPrivacyAreaHash()
        val destHash = destination.toPrivacyAreaHash()

        // Prefer exact spatial corridor match first; only fall back to distance similarity if corridor has no samples
        val exactMatches = observations.filter { obs ->
            obs.originAreaHash == origHash && obs.destAreaHash == destHash
        }

        val matching = exactMatches.ifEmpty {
            val routeDistanceKm = origin.distanceToMeters(destination) / 1000.0
            observations.filter { obs ->
                abs(obs.distanceKm - routeDistanceKm) < 2.0
            }
        }

        if (matching.isEmpty()) {
            return null
        }

        val sortedFares = matching.map { it.fareAmount }.sorted()
        val minFare = sortedFares.first()
        val maxFare = sortedFares.last()
        val midIndex = sortedFares.size / 2
        val medianFare = if (sortedFares.size % 2 == 1) {
            sortedFares[midIndex]
        } else {
            (sortedFares[midIndex - 1] + sortedFares[midIndex]) / 2.0
        }

        val providerAverages = matching.groupBy { it.provider }
            .mapValues { entry ->
                (entry.value.sumOf { it.fareAmount } / entry.value.size * 10.0).roundToLong() / 10.0
            }

        val latestTimestamp = matching.maxOf { it.timestampMillis }

        return RoutePriceSummary(
            originAreaHash = origHash,
            destAreaHash = destHash,
            minObservedFare = (minFare * 10.0).roundToLong() / 10.0,
            medianObservedFare = (medianFare * 10.0).roundToLong() / 10.0,
            maxObservedFare = (maxFare * 10.0).roundToLong() / 10.0,
            sampleCount = matching.size,
            currency = "INR",
            lastObservedTimestampMillis = latestTimestamp,
            providerBreakdowns = providerAverages,
            isExactCorridorMatch = exactMatches.isNotEmpty()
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

        var seedIndex = 0
        for (i in 0..2) {
            val timeOffset = now - (i * dayMillis)
            val variance = ((i % 3) - 1) * 15.0
            for ((provider, category, baseFare) in pairs) {
                seedIndex++
                observations.addLast(
                    PriceObservation(
                        id = "seed_$seedIndex",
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
