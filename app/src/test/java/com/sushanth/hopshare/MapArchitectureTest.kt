package com.sushanth.hopshare

import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.ui.map.CanvasProjection
import com.sushanth.hopshare.ui.map.MapOverlayState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapArchitectureTest {

    private val origin = LocationPoint(12.9784, 77.6408, "Indiranagar 100ft Rd")
    private val destination = LocationPoint(12.9352, 77.6245, "Koramangala Sony World")

    @Test
    fun `test CanvasProjection maps coordinates deterministically`() {
        val projection = CanvasProjection(
            centerLat = 12.9568,
            centerLon = 77.6326,
            scalePixelsPerDegreeLat = 10000f,
            scalePixelsPerDegreeLon = 10000f,
            canvasCenterX = 500f,
            canvasCenterY = 500f,
            panX = 0f,
            panY = 0f,
            zoom = 1.0f
        )

        val originOffset = projection.project(origin)
        val destOffset = projection.project(destination)

        assertNotNull(originOffset)
        assertNotNull(destOffset)

        // Indiranagar is north of Koramangala, so Y should be smaller (higher on screen)
        assertTrue(originOffset.y < destOffset.y)
        // Indiranagar is east of Koramangala, so X should be larger
        assertTrue(originOffset.x > destOffset.x)
    }

    @Test
    fun `test CanvasProjection meters to pixels scale`() {
        val projection = CanvasProjection(
            centerLat = 12.9568,
            centerLon = 77.6326,
            scalePixelsPerDegreeLat = 111139f, // 1 pixel per meter at zoom 1.0
            scalePixelsPerDegreeLon = 111139f,
            canvasCenterX = 500f,
            canvasCenterY = 500f,
            panX = 0f,
            panY = 0f,
            zoom = 1.0f
        )

        val pixelsFor300m = projection.metersToPixels(300.0)
        assertEquals(300f, pixelsFor300m, 1.0f)
    }

    @Test
    fun `test MapOverlayState construction and defaults`() {
        val state = MapOverlayState(
            origin = origin,
            destination = destination,
            candidates = listOf(
                PickupPoint("orig", origin, 0.0, 0, true)
            ),
            walkingRadiusMeters = 300.0
        )

        assertEquals(origin, state.origin)
        assertEquals(destination, state.destination)
        assertEquals(1, state.candidates.size)
        assertEquals(300.0, state.walkingRadiusMeters, 0.001)
        assertFalse(state.isManualPickup)
        assertFalse(state.isGpsActive)
    }
}
