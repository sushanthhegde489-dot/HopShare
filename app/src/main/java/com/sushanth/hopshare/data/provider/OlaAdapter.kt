package com.sushanth.hopshare.data.provider

import com.sushanth.hopshare.domain.model.EstimateSource
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class OlaAdapter : RideProviderAdapter {
    override val providerType: ProviderType = ProviderType.OLA

    private val supportedCategories = listOf(
        VehicleCategory.AUTO,
        VehicleCategory.CAB_ECONOMY,
        VehicleCategory.CAB_SEDAN,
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
                VehicleCategory.AUTO -> 3
                VehicleCategory.CAB_ECONOMY -> 4
                VehicleCategory.CAB_SEDAN -> 6
                VehicleCategory.CAB_XL -> 8
                else -> 5
            }
            RideOption(
                id = "ola_${category.name.lowercase()}_${pickupPoint.id}",
                provider = providerType,
                vehicleCategory = category,
                pickupPoint = pickupPoint,
                fare = fare,
                capacity = category.maxPassengers,
                estimatedWaitMinutes = waitMins,
                bookingDeepLink = createBookingIntentUri(pickupPoint.location, destination, category),
                bookingWebFallback = createWebFallbackUrl(pickupPoint.location, destination, category),
                estimateSource = EstimateSource.CALIBRATED_TARIFF,
                caveats = listOf("Toll charges extra if route passes through highway")
            )
        }
    }

    override fun createBookingIntentUri(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String {
        return "olacabs://app/launch?lat=${origin.latitude}&lng=${origin.longitude}" +
                "&drop_lat=${destination.latitude}&drop_lng=${destination.longitude}"
    }

    override fun createWebFallbackUrl(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String {
        val destName = URLEncoder.encode(destination.name, StandardCharsets.UTF_8.toString())
        return "https://book.olacabs.com/?pickup_lat=${origin.latitude}&pickup_lng=${origin.longitude}&drop_lat=${destination.latitude}&drop_lng=${destination.longitude}&drop_name=$destName"
    }
}
