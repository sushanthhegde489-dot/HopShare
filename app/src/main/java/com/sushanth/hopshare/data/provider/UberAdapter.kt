package com.sushanth.hopshare.data.provider

import com.sushanth.hopshare.domain.model.EstimateSource
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * @param affiliateClientId optional Uber developer/affiliate client id. When set it is added to the
 * ride-request link as `client_id`, which is how Uber attributes referred riders.
 */
class UberAdapter(private val affiliateClientId: String = "") : RideProviderAdapter {
    override val providerType: ProviderType = ProviderType.UBER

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
                VehicleCategory.CAB_SEDAN -> 5
                VehicleCategory.CAB_XL -> 7
                else -> 4
            }
            RideOption(
                id = "uber_${category.name.lowercase()}_${pickupPoint.id}",
                provider = providerType,
                vehicleCategory = category,
                pickupPoint = pickupPoint,
                fare = fare,
                capacity = category.maxPassengers,
                estimatedWaitMinutes = waitMins,
                bookingDeepLink = createBookingIntentUri(pickupPoint.location, destination, category),
                bookingWebFallback = createWebFallbackUrl(pickupPoint.location, destination, category),
                estimateSource = EstimateSource.CALIBRATED_TARIFF,
                caveats = listOf("Final price confirmed in Uber app before dispatch")
            )
        }
    }

    override fun createBookingIntentUri(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String {
        val originName = URLEncoder.encode(origin.name, StandardCharsets.UTF_8.toString())
        val destName = URLEncoder.encode(destination.name, StandardCharsets.UTF_8.toString())
        return "https://m.uber.com/ul/?action=setPickup" +
                "&pickup[latitude]=${origin.latitude}&pickup[longitude]=${origin.longitude}&pickup[nickname]=$originName" +
                "&dropoff[latitude]=${destination.latitude}&dropoff[longitude]=${destination.longitude}&dropoff[nickname]=$destName" +
                affiliateParam()
    }

    private fun affiliateParam(): String =
        if (affiliateClientId.isBlank()) "" else "&client_id=" + URLEncoder.encode(affiliateClientId.trim(), StandardCharsets.UTF_8.toString())

    override fun createWebFallbackUrl(
        origin: LocationPoint,
        destination: LocationPoint,
        category: VehicleCategory
    ): String {
        return createBookingIntentUri(origin, destination, category)
    }
}
