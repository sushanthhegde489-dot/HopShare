package com.sushanth.hopshare.data.provider

import com.sushanth.hopshare.domain.model.EstimateSource
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory

class BluSmartAdapter : RideProviderAdapter {
    override val providerType: ProviderType = ProviderType.BLUSMART

    private val supportedCategories = listOf(
        VehicleCategory.CAB_SEDAN,
        VehicleCategory.LUXURY_EV,
        VehicleCategory.CAB_XL
    )

    override suspend fun getEstimates(
        origin: LocationPoint,
        destination: LocationPoint,
        pickupPoint: PickupPoint
    ): List<RideOption> {
        return supportedCategories.map { category ->
            val fare = TariffEngine.calculateFare(providerType, category, pickupPoint, destination)
            val waitMins = when (category) {
                VehicleCategory.CAB_SEDAN -> 6
                VehicleCategory.LUXURY_EV -> 5
                VehicleCategory.CAB_XL -> 8
                else -> 6
            }
            RideOption(
                id = "blusmart_${category.name.lowercase()}_${pickupPoint.id}",
                provider = providerType,
                vehicleCategory = category,
                pickupPoint = pickupPoint,
                fare = fare,
                capacity = category.maxPassengers,
                estimatedWaitMinutes = waitMins,
                bookingDeepLink = createBookingIntentUri(pickupPoint.location, destination, category),
                bookingWebFallback = createWebFallbackUrl(pickupPoint.location, destination, category),
                estimateSource = EstimateSource.CALIBRATED_TARIFF,
                caveats = listOf("100% Electric Fleet. Zero surge pricing guaranteed. Scheduled slots available.")
            )
        }
    }

    override fun createBookingIntentUri(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String {
        return "blusmart://book?pickup_lat=${origin.latitude}&pickup_lng=${origin.longitude}" +
                "&dropoff_lat=${destination.latitude}&dropoff_lng=${destination.longitude}"
    }

    override fun createWebFallbackUrl(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String {
        return "https://blu-smart.com/"
    }
}
