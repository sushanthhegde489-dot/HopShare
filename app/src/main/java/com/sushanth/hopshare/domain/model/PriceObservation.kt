package com.sushanth.hopshare.domain.model

/**
 * Anonymized, privacy-preserving observation of historical ride pricing between route areas.
 */
data class PriceObservation(
    val id: String,
    val provider: ProviderType,
    val originAreaHash: String,
    val destAreaHash: String,
    val vehicleCategory: VehicleCategory,
    val fareAmount: Double,
    val currency: String = "INR",
    val distanceKm: Double,
    val timestampMillis: Long = System.currentTimeMillis(),
    val surgeMultiplier: Double = 1.0
)

/**
 * Historical aggregated price summary for a route corridor.
 */
data class RoutePriceSummary(
    val originAreaHash: String,
    val destAreaHash: String,
    val minObservedFare: Double,
    val medianObservedFare: Double,
    val maxObservedFare: Double,
    val sampleCount: Int,
    val currency: String = "INR",
    val lastObservedTimestampMillis: Long,
    val providerBreakdowns: Map<ProviderType, Double> = emptyMap(),
    /** false = no samples for this exact route yet, so the numbers come from trips of similar length. */
    val isExactCorridorMatch: Boolean = true
)
