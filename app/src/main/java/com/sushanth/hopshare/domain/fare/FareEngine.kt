package com.sushanth.hopshare.domain.fare

import com.sushanth.hopshare.data.local.RidePreferenceMode
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import kotlin.math.roundToLong

/**
 * Deterministic fare calculation, capacity filtering, walking radius enforcement,
 * savings calculation, and multi-criteria recommendation ranking engine.
 */
object FareEngine {

    private val RIDE_OPTION_COMPARATOR = compareBy<RideOption> { it.totalFare }
        .thenBy { it.pickupPoint.walkingDistanceMeters }
        .thenBy { it.estimatedWaitMinutes }
        .thenBy { it.provider.name }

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
     * Computes savings for alternative pickup locations against the cheapest ride of the
     * same vehicle category at the user's original pickup. Comparing against the same category
     * keeps a cheap doorstep bike from zeroing out the walking savings shown on every cab.
     */
    fun computeSavings(
        options: List<RideOption>
    ): List<RideOption> {
        val doorstepCheapestByCategory = HashMap<VehicleCategory, Double>()
        for (option in options) {
            if (option.pickupPoint.isOriginalPickup) {
                val current = doorstepCheapestByCategory[option.vehicleCategory]
                if (current == null || option.totalFare < current) {
                    doorstepCheapestByCategory[option.vehicleCategory] = option.totalFare
                }
            }
        }

        return options.map { option ->
            val baseline = doorstepCheapestByCategory[option.vehicleCategory]
            val savings = if (option.pickupPoint.isOriginalPickup || baseline == null) {
                0.0
            } else {
                (baseline - option.totalFare).coerceAtLeast(0.0)
            }
            if (savings == option.savingsAgainstOriginalPickup) option else option.copy(savingsAgainstOriginalPickup = savings)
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
        return rankAndRecommendWithPreference(
            rawOptions = rawOptions,
            requiredPassengers = requiredPassengers,
            maxWalkingDistanceMeters = maxWalkingDistanceMeters,
            primaryMode = RidePreferenceMode.PASSENGER_COUNT,
            preferredVehicleCategory = null
        )
    }

    /**
     * Enhanced pipeline incorporating primary preference modes:
     * - Mode 1 (RIDE_TYPE): strictly checks passenger capacity safety before recommending.
     *   Never recommends an undersized vehicle (e.g. 2+ passengers on a Bike).
     * - Mode 2 (PASSENGER_COUNT): filters all providers by verified group capacity.
     */
    fun rankAndRecommendWithPreference(
        rawOptions: List<RideOption>,
        requiredPassengers: Int,
        maxWalkingDistanceMeters: Double,
        primaryMode: RidePreferenceMode,
        preferredVehicleCategory: VehicleCategory?
    ): Pair<RideOption?, List<RideOption>> {
        require(requiredPassengers >= 1) { "Passenger count must be at least 1, received $requiredPassengers" }
        require(maxWalkingDistanceMeters >= 0.0) { "Walking distance cannot be negative" }

        if (primaryMode == RidePreferenceMode.RIDE_TYPE &&
            preferredVehicleCategory != null &&
            requiredPassengers > preferredVehicleCategory.maxPassengers
        ) {
            return Pair(null, emptyList())
        }

        // Single-pass filter combining preference mode, passenger capacity, and walking distance
        val eligibleFiltered = rawOptions.filter { option ->
            val matchesCategory = primaryMode != RidePreferenceMode.RIDE_TYPE ||
                    preferredVehicleCategory == null ||
                    option.vehicleCategory == preferredVehicleCategory
            val fitsCapacity = option.capacity >= requiredPassengers
            val withinWalkLimit = option.pickupPoint.isOriginalPickup ||
                    option.pickupPoint.walkingDistanceMeters <= maxWalkingDistanceMeters
            matchesCategory && fitsCapacity && withinWalkLimit
        }

        if (eligibleFiltered.isEmpty()) {
            return Pair(null, emptyList())
        }

        val withSavings = computeSavings(eligibleFiltered)
        val sortedOptions = withSavings.sortedWith(RIDE_OPTION_COMPARATOR)

        val bestOption = sortedOptions.first()
        val recommendationReason = buildRecommendationReason(bestOption)

        val updatedOptions = sortedOptions.mapIndexed { index, option ->
            if (index == 0) {
                option.copy(
                    isCheapestEligible = true,
                    recommendationReason = recommendationReason
                )
            } else if (option.isCheapestEligible || option.recommendationReason != null) {
                option.copy(isCheapestEligible = false, recommendationReason = null)
            } else {
                option
            }
        }

        return Pair(updatedOptions.first(), updatedOptions)
    }

    private fun buildRecommendationReason(option: RideOption): String {
        return if (option.hasMeaningfulSavings && !option.pickupPoint.isOriginalPickup) {
            "Walk ${option.pickupPoint.walkingDistanceMeters.roundToLong()}m to save ₹${option.savingsAgainstOriginalPickup.roundToLong()} with ${option.provider.displayName} ${option.vehicleCategory.displayName}"
        } else {
            "Cheapest ride right at your pickup location with ${option.provider.displayName} ${option.vehicleCategory.displayName}"
        }
    }
}
