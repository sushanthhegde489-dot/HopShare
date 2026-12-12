package com.sushanth.hopshare.domain.model

import kotlin.math.roundToLong

/**
 * Origin of the fare estimate to guarantee strict transparency to the user.
 */
enum class EstimateSource(val label: String) {
    LIVE_API("Live Provider API"),
    CALIBRATED_TARIFF("Calibrated Tariff"),
    DEEP_LINK_ONLY("Deep Link Handoff"),
    HISTORICAL_OBSERVATION("Historical Average")
}

/**
 * A normalized, comparable ride option across any provider.
 */
data class RideOption(
    val id: String,
    val provider: ProviderType,
    val vehicleCategory: VehicleCategory,
    val pickupPoint: PickupPoint,
    val fare: FareEstimate,
    val capacity: Int = vehicleCategory.maxPassengers,
    val estimatedWaitMinutes: Int = 3,
    val bookingDeepLink: String,
    val bookingWebFallback: String,
    val estimateSource: EstimateSource = EstimateSource.CALIBRATED_TARIFF,
    val savingsAgainstOriginalPickup: Double = 0.0,
    val isCheapestEligible: Boolean = false,
    val recommendationReason: String? = null,
    val caveats: List<String> = emptyList()
) {
    val totalFare: Double
        get() = fare.totalFare

    /** Savings that round to at least ₹1; smaller ones would read as "Save ₹0". */
    val hasMeaningfulSavings: Boolean
        get() = savingsAgainstOriginalPickup.roundToLong() >= 1L

    val isWalkingRecommended: Boolean
        get() = hasMeaningfulSavings && !pickupPoint.isOriginalPickup

    val formattedSavings: String
        get() = if (hasMeaningfulSavings) {
            "Save ₹${savingsAgainstOriginalPickup.roundToLong()}"
        } else {
            ""
        }
}
