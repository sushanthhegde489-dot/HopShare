package com.sushanth.hopshare.domain.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Geographic coordinate and name representing a pickup or drop-off point.
 */
data class LocationPoint(
    val latitude: Double,
    val longitude: Double,
    val name: String,
    val address: String = ""
) {
    /**
     * Calculates great-circle distance to another point using the Haversine formula in meters.
     */
    fun distanceToMeters(other: LocationPoint): Double {
        val earthRadiusMeters = 6371000.0
        val dLat = Math.toRadians(other.latitude - latitude)
        val dLon = Math.toRadians(other.longitude - longitude)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(latitude)) * cos(Math.toRadians(other.latitude)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusMeters * c
    }

    /**
     * Privacy-preserving spatial grid identifier (truncating to ~1.1km resolution).
     */
    fun toPrivacyAreaHash(): String {
        val latBucket = String.format(java.util.Locale.US, "%.2f", latitude)
        val lonBucket = String.format(java.util.Locale.US, "%.2f", longitude)
        return "$latBucket,$lonBucket"
    }
}
