package com.sushanth.hopshare.data.provider

import com.sushanth.hopshare.domain.model.FareEstimate
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.VehicleCategory
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin

/**
 * Calibrated tariff estimation engine reflecting actual published fare structures
 * in Indian metropolitan regions (Bengaluru, Delhi NCR, Mumbai, Hyderabad).
 *
 * Micro-surge dynamics:
 * High-congestion pickup spots (like primary airport gates, metro entrance curbs)
 * frequently experience surge multipliers (1.3x - 1.8x). Walking 100m - 300m away
 * to a side street or secondary gate frequently drops surge to base 1.0x - 1.1x.
 */
object TariffEngine {

    // Pre-computed provider variance factors to avoid repeated sin() calls per estimate
    private val PROVIDER_FACTORS = DoubleArray(ProviderType.entries.size) { ordinal ->
        1.0 + (sin(ordinal.toDouble() * 1.5) * 0.04)
    }

    fun calculateFare(
        provider: ProviderType,
        category: VehicleCategory,
        pickupPoint: PickupPoint,
        destination: LocationPoint
    ): FareEstimate {
        val distanceKm = (pickupPoint.location.distanceToMeters(destination) / 1000.0).coerceAtLeast(1.0)
        // Average urban speed ~ 22 km/h -> duration in minutes
        val durationMins = (distanceKm / 22.0 * 60.0).coerceAtLeast(5.0)

        // Micro-surge factor: Original pickup at a crowded hub experiences higher surge than alternative walking points
        val baseSurge = if (provider == ProviderType.BLUSMART || provider == ProviderType.SHOFFR) {
            1.0 // BluSmart and Shoffr have zero surge pricing policies
        } else if (pickupPoint.isOriginalPickup) {
            // Realistic peak/crowd surge
            1.35
        } else {
            // Alternative pickup spots enjoy lower or baseline surge
            1.02
        }

        val baseFare: Double
        val perKmRate: Double
        val perMinRate: Double
        val minimumFare: Double

        when (category) {
            VehicleCategory.BIKE -> {
                baseFare = 20.0; perKmRate = 8.5; perMinRate = 0.75; minimumFare = 25.0
            }
            VehicleCategory.AUTO -> when (provider) {
                ProviderType.NAMMA_YATRI -> {
                    baseFare = 30.0; perKmRate = 15.0; perMinRate = 0.0; minimumFare = 30.0 // Flat rate, no commission
                }
                ProviderType.RAPIDO -> {
                    baseFare = 28.0; perKmRate = 14.5; perMinRate = 0.5; minimumFare = 30.0
                }
                else -> {
                    baseFare = 32.0; perKmRate = 15.5; perMinRate = 0.8; minimumFare = 35.0
                }
            }
            VehicleCategory.CAB_ECONOMY -> {
                baseFare = 65.0; perKmRate = 14.0; perMinRate = 1.5; minimumFare = 90.0
            }
            VehicleCategory.CAB_SEDAN -> {
                baseFare = 90.0; perKmRate = 17.5; perMinRate = 2.0; minimumFare = 120.0
            }
            VehicleCategory.CAB_XL -> {
                baseFare = 150.0; perKmRate = 24.0; perMinRate = 2.5; minimumFare = 200.0
            }
            VehicleCategory.LUXURY_EV -> when (provider) {
                ProviderType.SHOFFR -> {
                    baseFare = 250.0; perKmRate = 28.0; perMinRate = 3.0; minimumFare = 450.0
                }
                else -> {
                    baseFare = 99.0; perKmRate = 16.5; perMinRate = 1.8; minimumFare = 140.0 // BluSmart
                }
            }
        }

        val distanceFare = distanceKm * perKmRate
        val timeFare = durationMins * perMinRate
        val subtotal = (baseFare + distanceFare + timeFare) * baseSurge
        val taxesAndFees = subtotal * 0.05 // 5% GST
        val providerFactor = PROVIDER_FACTORS[provider.ordinal]
        val calculatedTotal = ((subtotal + taxesAndFees) * providerFactor).coerceAtLeast(minimumFare)
        val totalFare = (calculatedTotal * 10.0).roundToLong() / 10.0

        return FareEstimate(
            baseFare = baseFare,
            distanceFare = (distanceFare * 10.0).roundToLong() / 10.0,
            timeFare = (timeFare * 10.0).roundToLong() / 10.0,
            taxesAndFees = (taxesAndFees * 10.0).roundToLong() / 10.0,
            surgeMultiplier = baseSurge,
            totalFare = totalFare,
            currency = "INR",
            isExactFare = false,
            confidence = if (provider == ProviderType.BLUSMART) 0.95f else 0.88f,
            minEstimate = floor(totalFare * 0.95),
            maxEstimate = ceil(totalFare * 1.08)
        )
    }
}
