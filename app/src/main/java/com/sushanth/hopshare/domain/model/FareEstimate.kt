package com.sushanth.hopshare.domain.model

import kotlin.math.roundToLong

/**
 * Normalized fare calculation model with transparent fee breakdowns and uncertainty bounds.
 */
data class FareEstimate(
    val baseFare: Double,
    val distanceFare: Double,
    val timeFare: Double,
    val taxesAndFees: Double,
    val surgeMultiplier: Double = 1.0,
    val totalFare: Double,
    val currency: String = "INR",
    val isExactFare: Boolean = false,
    val confidence: Float = 0.9f,
    val minEstimate: Double? = null,
    val maxEstimate: Double? = null
) {
    init {
        require(totalFare >= 0.0) { "Total fare cannot be negative: $totalFare" }
        require(surgeMultiplier >= 1.0) { "Surge multiplier cannot be less than 1.0: $surgeMultiplier" }
    }

    val hasSurge: Boolean
        get() = surgeMultiplier > 1.05

    val formattedTotal: String
        get() = "₹${totalFare.roundToLong()}"
}
