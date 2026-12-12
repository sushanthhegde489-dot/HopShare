package com.sushanth.hopshare.domain.usecase

import com.sushanth.hopshare.data.local.PriceHistoryRepository
import com.sushanth.hopshare.data.local.RidePreferenceMode
import com.sushanth.hopshare.data.location.PickupCandidateGenerator
import com.sushanth.hopshare.data.provider.ProviderManager
import com.sushanth.hopshare.domain.fare.FareEngine
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PriceObservation
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideComparisonResult
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.UUID

/**
 * Core use case that orchestrates nearby candidate discovery, multi-provider fare queries,
 * capacity & walking filtering, deterministic recommendation ranking, and historical recording.
 */
class CompareRidesUseCase(
    private val providerManager: ProviderManager,
    private val priceHistoryRepository: PriceHistoryRepository
) {

    suspend fun execute(
        origin: LocationPoint,
        destination: LocationPoint,
        passengers: Int,
        maxWalkingDistanceMeters: Double,
        primaryMode: RidePreferenceMode = RidePreferenceMode.PASSENGER_COUNT,
        preferredVehicleCategory: VehicleCategory? = null
    ): RideComparisonResult = coroutineScope {
        // 1. Discover plausible pickup points within user's walking tolerance
        val candidates = PickupCandidateGenerator.generateCandidates(origin, maxWalkingDistanceMeters)

        // 2. Concurrently fetch estimates across providers for all candidate pickup points
        val candidateEstimatesDeferred = candidates.map { candidate ->
            async {
                providerManager.fetchAllEstimates(origin, destination, candidate)
            }
        }

        val queryResults = candidateEstimatesDeferred.awaitAll()
        val allRawOptions = ArrayList<RideOption>(queryResults.sumOf { it.rideOptions.size })
        val optionCountsByProvider = LinkedHashMap<ProviderType, Int>()

        for (result in queryResults) {
            allRawOptions.addAll(result.rideOptions)
            for (option in result.rideOptions) {
                optionCountsByProvider[option.provider] = (optionCountsByProvider[option.provider] ?: 0) + 1
            }
            for ((provider, _) in result.providerStatuses) {
                optionCountsByProvider.putIfAbsent(provider, 0)
            }
        }

        val aggregatedStatuses = optionCountsByProvider.mapValues { (_, count) ->
            if (count > 0) "Available ($count options)" else "Unavailable or timed out"
        }

        // 3. Normalization, capacity filtering, walking radius enforcement, and ranking
        val (recommended, rankedRides) = FareEngine.rankAndRecommendWithPreference(
            rawOptions = allRawOptions,
            requiredPassengers = passengers,
            maxWalkingDistanceMeters = maxWalkingDistanceMeters,
            primaryMode = primaryMode,
            preferredVehicleCategory = preferredVehicleCategory
        )

        // 4. Record anonymized observations for historical trend analysis
        // Deduplicate by (provider, vehicleCategory) preferring baseline pickup so multi-candidate searches
        // do not inflate historical observation counts or skew corridor medians.
        val distanceKm = origin.distanceToMeters(destination) / 1000.0
        val originHash = origin.toPrivacyAreaHash()
        val destHash = destination.toPrivacyAreaHash()
        val nowMillis = System.currentTimeMillis()

        val representativeRides = rankedRides
            .sortedByDescending { it.pickupPoint.isOriginalPickup }
            .distinctBy { it.provider to it.vehicleCategory }

        val observations = representativeRides.map { ride ->
            PriceObservation(
                id = UUID.randomUUID().toString(),
                provider = ride.provider,
                originAreaHash = originHash,
                destAreaHash = destHash,
                vehicleCategory = ride.vehicleCategory,
                fareAmount = ride.totalFare,
                currency = ride.fare.currency,
                distanceKm = distanceKm,
                timestampMillis = nowMillis,
                surgeMultiplier = ride.fare.surgeMultiplier
            )
        }
        priceHistoryRepository.recordMultiple(observations)

        // 5. Construct final comparison result
        RideComparisonResult(
            origin = origin,
            destination = destination,
            passengers = passengers,
            maxWalkingDistanceMeters = maxWalkingDistanceMeters,
            recommendedRide = recommended,
            allEligibleRides = rankedRides,
            candidatePickups = candidates,
            providerStatuses = aggregatedStatuses,
            maxSavingsAmount = recommended?.savingsAgainstOriginalPickup ?: 0.0
        )
    }
}
