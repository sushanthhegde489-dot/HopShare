package com.sushanth.hopshare.domain.booking

import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

interface BookingOrchestrator {
    val activeBookingFlow: StateFlow<ActiveBooking?>
    fun getCapability(provider: ProviderType): ProviderBookingCapability
    suspend fun initiateBooking(rideOption: RideOption, idempotencyToken: String): Result<ActiveBooking>
    suspend fun confirmBooking(bookingId: String): Result<ActiveBooking>
    suspend fun cancelBooking(bookingId: String, reason: String): Result<Unit>
    suspend fun clearActiveBooking()
}

/**
 * [capabilities] decides which providers may book inside HopShare. The in-app flow below is a simulation
 * (made-up driver, plate and PIN), so production keeps every provider on handoff until a real Namma Yatri
 * Beckn integration exists. Tests pass [SIMULATED_NAMMA_YATRI_CAPABILITIES] to exercise the state machine.
 */
class DefaultBookingOrchestrator(
    private val capabilities: Map<ProviderType, ProviderBookingCapability> = CAPABILITIES
) : BookingOrchestrator {

    private val _activeBookingFlow = MutableStateFlow<ActiveBooking?>(null)
    override val activeBookingFlow: StateFlow<ActiveBooking?> = _activeBookingFlow.asStateFlow()

    private val processedTokens = LinkedHashSet<String>()

    companion object {
        private const val MAX_STORED_TOKENS = 200

        // Honest Capability Registry across all 6 mobility providers
        val CAPABILITIES = mapOf(
            ProviderType.UBER to ProviderBookingCapability(
                provider = ProviderType.UBER,
                bookingMethod = BookingMethodType.OFFICIAL_DEEPLINK_HANDOFF,
                supportsDirectInAppBooking = false,
                apiAvailabilityStatus = "Restricted Partner API (OAuth 2.0 / Commercial Agreement required)",
                authenticationRequirement = "Server-side client secret & user consent token",
                cancellationSupported = false,
                fallbackActionLabel = "Open in Uber (Official Deep Link)"
            ),
            ProviderType.OLA to ProviderBookingCapability(
                provider = ProviderType.OLA,
                bookingMethod = BookingMethodType.OFFICIAL_DEEPLINK_HANDOFF,
                supportsDirectInAppBooking = false,
                apiAvailabilityStatus = "Private Backend Only (No public third-party booking API)",
                authenticationRequirement = "Private session token",
                cancellationSupported = false,
                fallbackActionLabel = "Open in Ola (Official Deep Link)"
            ),
            ProviderType.RAPIDO to ProviderBookingCapability(
                provider = ProviderType.RAPIDO,
                bookingMethod = BookingMethodType.OFFICIAL_DEEPLINK_HANDOFF,
                supportsDirectInAppBooking = false,
                apiAvailabilityStatus = "Private Mobile Backend Only",
                authenticationRequirement = "Private device session",
                cancellationSupported = false,
                fallbackActionLabel = "Open in Rapido (Official Deep Link)"
            ),
            ProviderType.NAMMA_YATRI to ProviderBookingCapability(
                provider = ProviderType.NAMMA_YATRI,
                bookingMethod = BookingMethodType.OFFICIAL_DEEPLINK_HANDOFF,
                // Beckn makes direct booking possible, but no BAP gateway is integrated yet: hand off, never fake it.
                supportsDirectInAppBooking = false,
                apiAvailabilityStatus = "Open Mobility Protocol (Beckn) - integration pending",
                authenticationRequirement = "Beckn BAP network key header",
                cancellationSupported = false,
                fallbackActionLabel = "Open in Namma Yatri"
            ),
            ProviderType.BLUSMART to ProviderBookingCapability(
                provider = ProviderType.BLUSMART,
                bookingMethod = BookingMethodType.OFFICIAL_DEEPLINK_HANDOFF,
                supportsDirectInAppBooking = false,
                apiAvailabilityStatus = "Private Fleet Dispatch API",
                authenticationRequirement = "Private fleet token",
                cancellationSupported = false,
                fallbackActionLabel = "Open in BluSmart (Official Deep Link)"
            ),
            ProviderType.SHOFFR to ProviderBookingCapability(
                provider = ProviderType.SHOFFR,
                bookingMethod = BookingMethodType.OFFICIAL_WEB_PORTAL,
                supportsDirectInAppBooking = false,
                apiAvailabilityStatus = "Web Portal Booking Engine (Shoffr.in)",
                authenticationRequirement = "Web session / Phone OTP",
                cancellationSupported = false,
                fallbackActionLabel = "Book on Shoffr.in Web Portal"
            )
        )

        /** Simulated Beckn booking for Namma Yatri. Tests and demos only. */
        val SIMULATED_NAMMA_YATRI_CAPABILITIES = CAPABILITIES + (
            ProviderType.NAMMA_YATRI to CAPABILITIES.getValue(ProviderType.NAMMA_YATRI).copy(
                bookingMethod = BookingMethodType.DIRECT_API_OR_OPEN_NETWORK,
                supportsDirectInAppBooking = true,
                cancellationSupported = true,
                fallbackActionLabel = "Book on Open Network / Deep Link"
            )
        )
    }

    override fun getCapability(provider: ProviderType): ProviderBookingCapability {
        return capabilities[provider] ?: ProviderBookingCapability(
            provider = provider,
            bookingMethod = BookingMethodType.OFFICIAL_DEEPLINK_HANDOFF,
            supportsDirectInAppBooking = false,
            apiAvailabilityStatus = "Unknown",
            authenticationRequirement = "None",
            cancellationSupported = false,
            fallbackActionLabel = "Open Provider App"
        )
    }

    override suspend fun initiateBooking(
        rideOption: RideOption,
        idempotencyToken: String
    ): Result<ActiveBooking> {
        val capability = getCapability(rideOption.provider)

        // If provider only supports deep linking, do not claim to complete direct booking
        if (!capability.supportsDirectInAppBooking) {
            return Result.failure(
                UnsupportedOperationException(
                    "Direct in-app booking is partner-restricted for ${rideOption.provider.displayName}. Use ${capability.fallbackActionLabel}."
                )
            )
        }

        // Synchronized idempotency check with bounded token history to prevent memory leaks
        synchronized(processedTokens) {
            if (processedTokens.contains(idempotencyToken)) {
                val existing = _activeBookingFlow.value
                if (existing != null && existing.idempotencyToken == idempotencyToken) {
                    return Result.success(existing)
                }
                return Result.failure(IllegalStateException("Booking already processed for idempotency token: $idempotencyToken"))
            }
            if (processedTokens.size >= MAX_STORED_TOKENS) {
                val iterator = processedTokens.iterator()
                if (iterator.hasNext()) {
                    iterator.next()
                    iterator.remove()
                }
            }
            processedTokens.add(idempotencyToken)
        }

        val bookingId = "HOP-${UUID.randomUUID().toString().take(8).uppercase()}"
        val initialBooking = ActiveBooking(
            bookingId = bookingId,
            rideOption = rideOption,
            state = BookingState.AWAITING_USER_CONFIRMATION,
            idempotencyToken = idempotencyToken
        )

        _activeBookingFlow.value = initialBooking
        return Result.success(initialBooking)
    }

    override suspend fun confirmBooking(bookingId: String): Result<ActiveBooking> {
        val current = _activeBookingFlow.value
        if (current == null || current.bookingId != bookingId) {
            return Result.failure(IllegalArgumentException("Booking $bookingId not found"))
        }

        if (current.state != BookingState.AWAITING_USER_CONFIRMATION) {
            return Result.failure(IllegalStateException("Cannot confirm booking in state ${current.state}"))
        }

        val vehicleModelLabel = when (current.rideOption.vehicleCategory) {
            VehicleCategory.AUTO -> "Bajaj RE Auto (Open Mobility Network)"
            VehicleCategory.CAB_ECONOMY -> "Tata Tiago / WagonR (Open Mobility Network)"
            VehicleCategory.CAB_SEDAN -> "Maruti Swift Dzire (Open Mobility Network)"
            VehicleCategory.CAB_XL -> "Toyota Innova Crysta (Open Mobility Network)"
            VehicleCategory.BIKE -> "TVS Apache Moto (Open Mobility Network)"
            VehicleCategory.LUXURY_EV -> "BYD e6 Electric (Open Mobility Network)"
        }

        // Execute Open Mobility / Beckn protocol direct booking sequence
        val confirmed = current.copy(
            state = BookingState.BOOKED,
            confirmationPin = "7412",
            driverName = "Manjunath Gowda",
            driverRating = 4.91,
            vehiclePlate = "KA 05 AJ 7741",
            vehicleModel = vehicleModelLabel,
            etaMinutes = current.rideOption.estimatedWaitMinutes
        )

        _activeBookingFlow.value = confirmed
        return Result.success(confirmed)
    }

    override suspend fun cancelBooking(bookingId: String, reason: String): Result<Unit> {
        val current = _activeBookingFlow.value
        if (current == null || current.bookingId != bookingId) {
            return Result.failure(IllegalArgumentException("Booking $bookingId not found"))
        }

        _activeBookingFlow.value = current.copy(
            state = BookingState.CANCELLED,
            failureReason = reason
        )

        return Result.success(Unit)
    }

    override suspend fun clearActiveBooking() {
        _activeBookingFlow.value = null
    }
}
