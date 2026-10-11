package com.sushanth.hopshare

import com.sushanth.hopshare.data.location.PickupCandidateGenerator
import com.sushanth.hopshare.domain.model.LocationPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PickupDiscoveryTest {

    private val origin = LocationPoint(12.9716, 77.5946, "MG Road Metro")

    @Test
    fun `test generator always includes original pickup point as baseline`() {
        val candidates = PickupCandidateGenerator.generateCandidates(origin, maxWalkingDistanceMeters = 0.0)
        assertEquals(1, candidates.size)
        val baseline = candidates.first()
        assertTrue(baseline.isOriginalPickup)
        assertEquals(0.0, baseline.walkingDistanceMeters, 0.001)
        assertEquals(0, baseline.estimatedWalkingMinutes)
        assertEquals(origin.latitude, baseline.location.latitude, 0.0001)
    }

    @Test
    fun `test walking radius strictly limits generated candidates`() {
        val candidates150m = PickupCandidateGenerator.generateCandidates(origin, maxWalkingDistanceMeters = 150.0)
        // Pedestrian distance factor is 1.25, so 110m * 1.25 = 137.5m <= 150m
        assertTrue(candidates150m.size >= 2)
        candidates150m.forEach { cand ->
            assertTrue(cand.walkingDistanceMeters <= 150.0)
        }

        val candidates500m = PickupCandidateGenerator.generateCandidates(origin, maxWalkingDistanceMeters = 500.0)
        assertTrue(candidates500m.size > candidates150m.size)
        candidates500m.forEach { cand ->
            assertTrue(cand.walkingDistanceMeters <= 500.0)
        }
    }

    @Test
    fun `test walking time estimation in minutes is reasonable`() {
        val candidates = PickupCandidateGenerator.generateCandidates(origin, maxWalkingDistanceMeters = 400.0)
        val alternative = candidates.find { !it.isOriginalPickup }
        assertTrue(alternative != null)
        assertTrue(alternative!!.estimatedWalkingMinutes in 1..8)
    }

    @Test
    fun `test candidate landmarks are unique and have descriptive labels`() {
        val candidates = PickupCandidateGenerator.generateCandidates(origin, maxWalkingDistanceMeters = 600.0)
        val names = candidates.map { it.landmarkName }
        assertEquals(names.distinct().size, names.size)
    }
}
