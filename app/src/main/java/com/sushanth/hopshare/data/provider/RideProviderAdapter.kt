package com.sushanth.hopshare.data.provider

import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory

/**
 * Standard contract for mobility provider adapters.
 * Guarantees uniform estimation, deep-link synthesis, and capability declaration.
 */
interface RideProviderAdapter {
    val providerType: ProviderType

    /**
     * Retrieves ride options and fare estimates for a specific pickup and destination.
     */
    suspend fun getEstimates(
        origin: LocationPoint,
        destination: LocationPoint,
        pickupPoint: PickupPoint
    ): List<RideOption>

    /**
     * Synthesizes the official deep link URI to launch the provider app with pre-filled coordinates.
     */
    fun createBookingIntentUri(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String

    /**
     * Fallback web booking URL if the provider app is not installed.
     */
    fun createWebFallbackUrl(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String
}
