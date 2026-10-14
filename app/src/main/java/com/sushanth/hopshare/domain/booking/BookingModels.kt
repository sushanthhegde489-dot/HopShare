package com.sushanth.hopshare.domain.booking

import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption

enum class BookingState {
    UNAVAILABLE,
    ESTIMATE_AVAILABLE,
    BOOKING_SUPPORTED,
    AWAITING_USER_CONFIRMATION,
    BOOKING_IN_PROGRESS,
    BOOKED,
    FAILED,
    CANCELLED
}

enum class BookingMethodType {
    DIRECT_API_OR_OPEN_NETWORK, // E.g. Namma Yatri via Beckn Protocol
    OFFICIAL_DEEPLINK_HANDOFF,   // E.g. Uber, Ola, Rapido, BluSmart
    OFFICIAL_WEB_PORTAL         // E.g. Shoffr
}

data class ProviderBookingCapability(
    val provider: ProviderType,
    val bookingMethod: BookingMethodType,
    val supportsDirectInAppBooking: Boolean,
    val apiAvailabilityStatus: String,
    val authenticationRequirement: String,
    val cancellationSupported: Boolean,
    val fallbackActionLabel: String
)

data class ActiveBooking(
    val bookingId: String,
    val rideOption: RideOption,
    val state: BookingState,
    val idempotencyToken: String,
    val confirmationPin: String? = null,
    val driverName: String? = null,
    val driverRating: Double? = null,
    val vehiclePlate: String? = null,
    val vehicleModel: String? = null,
    val etaMinutes: Int? = null,
    val failureReason: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
