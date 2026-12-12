package com.sushanth.hopshare

import com.sushanth.hopshare.data.billing.OwnedProduct
import com.sushanth.hopshare.data.billing.ProEntitlement
import com.sushanth.hopshare.data.provider.UberAdapter
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.VehicleCategory
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonetizationTest {

    private val pro = "hopshare_pro"

    @Test
    fun `completed purchase of the pro product unlocks pro`() {
        val owned = listOf(OwnedProduct(listOf(pro), isPurchased = true, isAcknowledged = true))
        assertTrue(ProEntitlement.ownsPro(owned, pro))
    }

    @Test
    fun `pending purchase does not unlock pro`() {
        val owned = listOf(OwnedProduct(listOf(pro), isPurchased = false, isAcknowledged = false))
        assertFalse(ProEntitlement.ownsPro(owned, pro))
    }

    @Test
    fun `other products and no purchases do not unlock pro`() {
        assertFalse(ProEntitlement.ownsPro(emptyList(), pro))
        val other = listOf(OwnedProduct(listOf("tip_jar"), isPurchased = true, isAcknowledged = true))
        assertFalse(ProEntitlement.ownsPro(other, pro))
    }

    @Test
    fun `only completed unacknowledged purchases need acknowledging`() {
        assertTrue(ProEntitlement.needsAcknowledge(OwnedProduct(listOf(pro), isPurchased = true, isAcknowledged = false)))
        assertFalse(ProEntitlement.needsAcknowledge(OwnedProduct(listOf(pro), isPurchased = true, isAcknowledged = true)))
        assertFalse(ProEntitlement.needsAcknowledge(OwnedProduct(listOf(pro), isPurchased = false, isAcknowledged = false)))
    }

    private val origin = LocationPoint(12.9716, 77.5946, "MG Road")
    private val destination = LocationPoint(12.9352, 77.6245, "Koramangala")

    @Test
    fun `uber link has no client id by default`() {
        val link = UberAdapter().createBookingIntentUri(origin, destination, VehicleCategory.CAB_ECONOMY)
        assertFalse(link.contains("client_id"))
    }

    @Test
    fun `uber link carries encoded affiliate client id when configured`() {
        val link = UberAdapter(" abc 123 ").createBookingIntentUri(origin, destination, VehicleCategory.CAB_ECONOMY)
        assertTrue(link.endsWith("&client_id=abc+123"))
    }
}
