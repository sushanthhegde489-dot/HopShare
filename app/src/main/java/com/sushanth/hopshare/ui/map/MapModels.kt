package com.sushanth.hopshare.ui.map

import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint

/**
 * Encapsulates spatial rendering data for HopShare map layers.
 */
data class MapOverlayState(
    val origin: LocationPoint,
    val destination: LocationPoint,
    val candidates: List<PickupPoint> = emptyList(),
    val selectedCandidateId: String? = null,
    val walkingRadiusMeters: Double = 300.0,
    val isManualPickup: Boolean = false,
    val userLocation: LocationPoint? = null,
    val isGpsActive: Boolean = false,
    val hasLocationPermission: Boolean = false,
    /** "Select on map": the map pans under a fixed centre pin, so route overlays are hidden. */
    val isPinMode: Boolean = false,
    /** Where the camera should fly to when pin mode starts. */
    val pinStart: LocationPoint? = null,
    /** False on the home screen: only the pickup is drawn, no route, drop or walking spots. */
    val showRoute: Boolean = true
)
