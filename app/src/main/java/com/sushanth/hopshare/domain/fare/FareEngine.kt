package com.sushanth.hopshare.domain.fare

import com.sushanth.hopshare.domain.model.RideOption

/**
 * Deterministic fare calculation, capacity filtering, walking radius enforcement,
 * savings calculation, and multi-criteria recommendation ranking engine.
 */
object FareEngine {

    /**
     * Filters ride options strictly by passenger count capacity.
     */
    fun filterByCapacity(
        options: List<RideOption>,
        requiredPassengers: Int
    ): List<RideOption> {
        require(requiredPassengers >= 1) { "Passenger count must be at least 1, received $requiredPassengers" }
        return options.filter { option ->
            option.capacity >= requiredPassengers
        }
    }

    /**
     * Filters ride options by maximum acceptable walking distance in meters.
     */
    fun filterByWalkingDistance(
        options: List<RideOption>,
        maxWalkingDistanceMeters: Double
    ): List<RideOption> {
        require(maxWalkingDistanceMeters >= 0.0) { "Walking distance cannot be negative" }
        return options.filter { option ->
            option.pickupPoint.isOriginalPickup || option.pickupPoint.walkingDistanceMeters <= maxWalkingDistanceMeters
        }
    }

    /**
     * Computes net savings for alternative pickup locations against the baseline
     * cheapest eligible option at the user's original pickup location.
     */
    fun computeSavings(
        options: List<RideOption>
    ): List<RideOption> {
        val originalPickupOptions = options.filter { it.pickupPoint.isOriginalPickup }
        val baselineCheapestFare = originalPickupOptions.minOfOrNull { it.totalFare }

        return options.map { option ->
            if (option.pickupPoint.isOriginalPickup || baselineCheapestFare == null) {
                option.copy(savingsAgainstOriginalPickup = 0.0)
            } else {
                val savings = (baselineCheapestFare - option.totalFare).coerceAtLeast(0.0)
                option.copy(savingsAgainstOriginalPickup = savings)
            }
        }
    }

    /**
     * Full pipeline: filters by capacity and walking limit, calculates savings,
     * and deterministically ranks options.
     *
     * Tie-breaking rules:
     * 1. Lowest total fare
     * 2. Lowest walking distance (meters)
     * 3. Lowest wait time (minutes)
     * 4. Alphanumeric provider stability
     */
    fun rankAndRecommend(
        rawOptions: List<RideOption>,
        requiredPassengers: Int,
        maxWalkingDistanceMeters: Double
    ): Pair<RideOption?, List<RideOption>> {
        val capacityFiltered = filterByCapacity(rawOptions, requiredPassengers)
        val distanceFiltered = filterByWalkingDistance(capacityFiltered, maxWalkingDistanceMeters)

        if (distanceFiltered.isEmpty()) {
            return Pair(null, emptyList())
        }

        val withSavings = computeSavings(distanceFiltered)

        val sortedOptions = withSavings.sortedWith(
            compareBy<RideOption> { it.totalFare }
                .thenBy { it.pickupPoint.walkingDistanceMeters }
                .thenBy { it.estimatedWaitMinutes }
                .thenBy { it.provider.name }
        )

        val bestOption = sortedOptions.first()
        val recommendationReason = buildRecommendationReason(bestOption)

        val updatedOptions = sortedOptions.mapIndexed { index, option ->
            if (index == 0) {
                option.copy(
                    isCheapestEligible = true,
                    recommendationReason = recommendationReason
                )
            } else {
                option.copy(isCheapestEligible = false, recommendationReason = null)
            }
        }

        return Pair(updatedOptions.first(), updatedOptions)
    }

    private fun buildRecommendationReason(option: RideOption): String {
        return if (option.savingsAgainstOriginalPickup > 0.0 && !option.pickupPoint.isOriginalPickup) {
            "Walk ${Math.round(option.pickupPoint.walkingDistanceMeters)}m to save ₹${Math.round(option.savingsAgainstOriginalPickup)} with ${option.provider.displayName} ${option.vehicleCategory.displayName}"
        } else {
            "Cheapest ride right at your pickup location with ${option.provider.displayName} ${option.vehicleCategory.displayName}"
        }
    }
}
