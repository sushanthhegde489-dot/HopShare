package com.sushanth.hopshare.data.provider

import com.sushanth.hopshare.domain.model.EstimateSource
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory

class RapidoAdapter : RideProviderAdapter {
    override val providerType: ProviderType = ProviderType.RAPIDO

    private val supportedCategories = listOf(
        VehicleCategory.BIKE,
        VehicleCategory.AUTO,
        VehicleCategory.CAB_ECONOMY
    )

    override suspend fun getEstimates(
        origin: LocationPoint,
        destination: LocationPoint,
        pickupPoint: PickupPoint
    ): List<RideOption> {
        return supportedCategories.map { category ->
            val fare = TariffEngine.calculateFare(providerType, category, pickupPoint, destination)
            val waitMins = when (category) {
                VehicleCategory.BIKE -> 2
                VehicleCategory.AUTO -> 3
                VehicleCategory.CAB_ECONOMY -> 5
                else -> 4
            }
            RideOption(
                id = "rapido_${category.name.lowercase()}_${pickupPoint.id}",
                provider = providerType,
                vehicleCategory = category,
                pickupPoint = pickupPoint,
                fare = fare,
                capacity = category.maxPassengers,
                estimatedWaitMinutes = waitMins,
                bookingDeepLink = createBookingIntentUri(pickupPoint.location, destination, category),
                bookingWebFallback = createWebFallbackUrl(pickupPoint.location, destination, category),
                estimateSource = EstimateSource.CALIBRATED_TARIFF,
                caveats = if (category == VehicleCategory.BIKE) {
                    listOf("Single passenger only. Helmet mandatory by law.")
                } else {
                    emptyList()
                }
            )
        }
    }

    override fun createBookingIntentUri(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String {
        return "rapido://ride?pickup_lat=${origin.latitude}&pickup_lng=${origin.longitude}" +
                "&drop_lat=${destination.latitude}&drop_lng=${destination.longitude}"
    }

    override fun createWebFallbackUrl(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String {
        return "https://www.rapido.bike/"
    }
}
