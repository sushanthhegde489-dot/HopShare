package com.sushanth.hopshare.data.provider

import com.sushanth.hopshare.domain.model.EstimateSource
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class ShoffrAdapter : RideProviderAdapter {
    override val providerType: ProviderType = ProviderType.SHOFFR

    private val supportedCategories = listOf(
        VehicleCategory.LUXURY_EV
    )

    override suspend fun getEstimates(
        origin: LocationPoint,
        destination: LocationPoint,
        pickupPoint: PickupPoint
    ): List<RideOption> {
        return supportedCategories.map { category ->
            val fare = TariffEngine.calculateFare(providerType, category, pickupPoint, destination)
            RideOption(
                id = "shoffr_${category.name.lowercase()}_${pickupPoint.id}",
                provider = providerType,
                vehicleCategory = category,
                pickupPoint = pickupPoint,
                fare = fare,
                capacity = category.maxPassengers,
                estimatedWaitMinutes = 10,
                bookingDeepLink = createBookingIntentUri(pickupPoint.location, destination, category),
                bookingWebFallback = createWebFallbackUrl(pickupPoint.location, destination, category),
                estimateSource = EstimateSource.CALIBRATED_TARIFF,
                caveats = listOf("Premium electric SUV service (BYD Atto 3). Flight tracking & guaranteed booking.")
            )
        }
    }

    override fun createBookingIntentUri(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String {
        return createWebFallbackUrl(origin, destination, category)
    }

    override fun createWebFallbackUrl(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String {
        val originEncoded = URLEncoder.encode(origin.name, StandardCharsets.UTF_8.toString())
        val destEncoded = URLEncoder.encode(destination.name, StandardCharsets.UTF_8.toString())
        return "https://shoffr.in/book?pickup=$originEncoded&destination=$destEncoded"
    }
}
