package com.sushanth.hopshare

import com.sushanth.hopshare.domain.booking.BookingMethodType
import com.sushanth.hopshare.domain.booking.BookingState
import com.sushanth.hopshare.domain.booking.DefaultBookingOrchestrator
import com.sushanth.hopshare.domain.model.FareEstimate
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BookingOrchestratorTest {

    private lateinit var orchestrator: DefaultBookingOrchestrator

    private val samplePickup = PickupPoint(
        id = "pickup_1",
        location = LocationPoint(12.9784, 77.6408, "Indiranagar 100ft Rd"),
        walkingDistanceMeters = 0.0,
        estimatedWalkingMinutes = 0,
        isOriginalPickup = true
    )

    private fun buildRideOption(provider: ProviderType, category: VehicleCategory = VehicleCategory.AUTO): RideOption {
        return RideOption(
            id = "ride_${provider.name}_1",
            provider = provider,
            vehicleCategory = category,
            pickupPoint = samplePickup,
            fare = FareEstimate(
                baseFare = 100.0,
                distanceFare = 15.0,
                timeFare = 5.0,
                taxesAndFees = 0.0,
                surgeMultiplier = 1.0,
                totalFare = 120.0
            ),
            estimatedWaitMinutes = 4,
            bookingDeepLink = "hopshare://${provider.name.lowercase()}",
            bookingWebFallback = "https://${provider.name.lowercase()}.com",
            capacity = category.maxPassengers
        )
    }

    @Before
    fun setUp() {
        orchestrator = DefaultBookingOrchestrator(DefaultBookingOrchestrator.SIMULATED_NAMMA_YATRI_CAPABILITIES)
    }

    @Test
    fun productionCapabilities_neverFakeABooking() {
        val production = DefaultBookingOrchestrator()
        ProviderType.entries.forEach { provider ->
            assertFalse("$provider must hand off until a real booking API is integrated",
                production.getCapability(provider).supportsDirectInAppBooking)
        }
    }

    @Test
    fun verifyProviderBookingCapabilities_simulatedNammaYatriSupportsDirectBooking() {
        val nyCap = orchestrator.getCapability(ProviderType.NAMMA_YATRI)
        assertTrue("Namma Yatri must support direct in-app booking via Beckn protocol", nyCap.supportsDirectInAppBooking)
        assertEquals(BookingMethodType.DIRECT_API_OR_OPEN_NETWORK, nyCap.bookingMethod)
    }

    @Test
    fun verifyProviderBookingCapabilities_commercialProvidersAreHonestPartnerHandoff() {
        val uberCap = orchestrator.getCapability(ProviderType.UBER)
        assertFalse("Uber must not be faked as direct booking without OAuth partner credentials", uberCap.supportsDirectInAppBooking)
        assertEquals(BookingMethodType.OFFICIAL_DEEPLINK_HANDOFF, uberCap.bookingMethod)

        val olaCap = orchestrator.getCapability(ProviderType.OLA)
        assertFalse("Ola must be marked as partner handoff", olaCap.supportsDirectInAppBooking)

        val rapidoCap = orchestrator.getCapability(ProviderType.RAPIDO)
        assertFalse("Rapido must be marked as partner handoff", rapidoCap.supportsDirectInAppBooking)

        val bluSmartCap = orchestrator.getCapability(ProviderType.BLUSMART)
        assertFalse("BluSmart must be marked as partner handoff", bluSmartCap.supportsDirectInAppBooking)

        val shoffrCap = orchestrator.getCapability(ProviderType.SHOFFR)
        assertFalse("Shoffr must be marked as web booking portal", shoffrCap.supportsDirectInAppBooking)
        assertEquals(BookingMethodType.OFFICIAL_WEB_PORTAL, shoffrCap.bookingMethod)
    }

    @Test
    fun directBookingLifecycle_advancesToBookedWithOtpAndPlate() = runTest {
        val rideOption = buildRideOption(ProviderType.NAMMA_YATRI, VehicleCategory.AUTO)
        val idempotencyToken = "test_token_12345"

        // 1. Initiate booking
        val initialBooking = orchestrator.initiateBooking(rideOption, idempotencyToken).getOrThrow()
        assertEquals(BookingState.AWAITING_USER_CONFIRMATION, initialBooking.state)
        assertEquals(rideOption.id, initialBooking.rideOption.id)

        // 2. Confirm booking
        val confirmedBooking = orchestrator.confirmBooking(initialBooking.bookingId).getOrThrow()
        assertEquals(BookingState.BOOKED, confirmedBooking.state)
        assertNotNull("Confirmed booking must have a verification PIN/OTP", confirmedBooking.confirmationPin)
        assertNotNull("Confirmed booking must have vehicle license plate", confirmedBooking.vehiclePlate)
        assertNotNull("Confirmed booking must have assigned driver", confirmedBooking.driverName)
    }

    @Test
    fun idempotencyProtection_returnsExistingActiveBooking() = runTest {
        val rideOption = buildRideOption(ProviderType.NAMMA_YATRI, VehicleCategory.AUTO)
        val token = "idempotent_order_999"

        val firstBooking = orchestrator.initiateBooking(rideOption, token).getOrThrow()
        val duplicateBooking = orchestrator.initiateBooking(rideOption, token).getOrThrow()

        assertEquals("Subsequent calls with same token must return identical booking instance", firstBooking.bookingId, duplicateBooking.bookingId)
    }

    @Test
    fun cancelBooking_transitionsToCancelledState() = runTest {
        val rideOption = buildRideOption(ProviderType.NAMMA_YATRI, VehicleCategory.AUTO)
        val booking = orchestrator.initiateBooking(rideOption, "token_cancel_test").getOrThrow()

        orchestrator.cancelBooking(booking.bookingId, "Found faster alternative").getOrThrow()
        val active = orchestrator.activeBookingFlow.value
        assertNotNull(active)
        assertEquals(BookingState.CANCELLED, active?.state)
        assertEquals("Found faster alternative", active?.failureReason)
    }
}
