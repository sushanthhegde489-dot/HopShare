package com.sushanth.hopshare.data.provider

import com.sushanth.hopshare.domain.model.EstimateSource
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory

class NammaYatriAdapter : RideProviderAdapter {
    override val providerType: ProviderType = ProviderType.NAMMA_YATRI

    private val supportedCategories = listOf(
        VehicleCategory.AUTO,
        VehicleCategory.CAB_ECONOMY,
        VehicleCategory.CAB_SEDAN
    )

    override suspend fun getEstimates(
        origin: LocationPoint,
        destination: LocationPoint,
        pickupPoint: PickupPoint
    ): List<RideOption> {
        return supportedCategories.map { category ->
            val fare = TariffEngine.calculateFare(providerType, category, pickupPoint, destination)
            val waitMins = when (category) {
                VehicleCategory.AUTO -> 2
                VehicleCategory.CAB_ECONOMY -> 4
                VehicleCategory.CAB_SEDAN -> 6
                else -> 4
            }
            RideOption(
                id = "nammayatri_${category.name.lowercase()}_${pickupPoint.id}",
                provider = providerType,
                vehicleCategory = category,
                pickupPoint = pickupPoint,
                fare = fare,
                capacity = category.maxPassengers,
                estimatedWaitMinutes = waitMins,
                bookingDeepLink = createBookingIntentUri(pickupPoint.location, destination, category),
                bookingWebFallback = createWebFallbackUrl(pickupPoint.location, destination, category),
                estimateSource = EstimateSource.CALIBRATED_TARIFF,
                caveats = listOf("100% direct driver pay via Beckn Open Protocol. Zero platform commission.")
            )
        }
    }

    override fun createBookingIntentUri(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String {
        return "nammayatri://booking?pick_lat=${origin.latitude}&pick_lng=${origin.longitude}" +
                "&drop_lat=${destination.latitude}&drop_lng=${destination.longitude}"
    }

    override fun createWebFallbackUrl(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String {
        return "https://nammayatri.in/"
    }
}
