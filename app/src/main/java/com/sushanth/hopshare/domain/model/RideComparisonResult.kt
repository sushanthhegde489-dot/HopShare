package com.sushanth.hopshare.domain.model

/**
 * Encapsulates the complete result of a comparative ride search across providers and pickup points.
 */
data class RideComparisonResult(
    val origin: LocationPoint,
    val destination: LocationPoint,
    val passengers: Int,
    val maxWalkingDistanceMeters: Double,
    val recommendedRide: RideOption?,
    val allEligibleRides: List<RideOption>,
    val candidatePickups: List<PickupPoint>,
    val providerStatuses: Map<ProviderType, String>,
    val maxSavingsAmount: Double = recommendedRide?.savingsAgainstOriginalPickup ?: 0.0,
    val searchTimestampMillis: Long = System.currentTimeMillis()
) {
    val totalRidesCount: Int
        get() = allEligibleRides.size

    val hasAlternativePickupSavings: Boolean
        get() = recommendedRide != null && recommendedRide.savingsAgainstOriginalPickup > 0.0 && !recommendedRide.pickupPoint.isOriginalPickup
}
