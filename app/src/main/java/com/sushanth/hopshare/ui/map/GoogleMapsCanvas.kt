package com.sushanth.hopshare.ui.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.ui.theme.EmeraldLight
import java.util.Locale

import com.google.maps.android.compose.MapType

/**
 * Production Google Maps Compose implementation activated when a verified Maps API key is configured.
 */
@Composable
fun GoogleMapsCanvas(
    state: MapOverlayState,
    onCandidateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    onManualLocationPicked: ((LocationPoint) -> Unit)? = null
) {
    val originLatLng = remember(state.origin.latitude, state.origin.longitude) {
        LatLng(state.origin.latitude, state.origin.longitude)
    }
    val destLatLng = remember(state.destination.latitude, state.destination.longitude) {
        LatLng(state.destination.latitude, state.destination.longitude)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(originLatLng, 13.5f)
    }

    val uiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false
        )
    }

    val originMarkerState = rememberMarkerState(position = originLatLng)
    LaunchedEffect(originLatLng) {
        originMarkerState.position = originLatLng
    }

    val destMarkerState = rememberMarkerState(position = destLatLng)
    LaunchedEffect(destLatLng) {
        destMarkerState.position = destLatLng
    }

    // Auto-fit camera bounds to include origin and destination
    LaunchedEffect(originLatLng, destLatLng) {
        try {
            if (originLatLng == destLatLng) {
                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(originLatLng, 15f))
            } else {
                val bounds = LatLngBounds.builder()
                    .include(originLatLng)
                    .include(destLatLng)
                    .build()
                cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 150))
            }
        } catch (_: Exception) {
            // Bounds calculation fallback before map layout completes
        }
    }

    GoogleMap(
        modifier = modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            mapType = MapType.NORMAL,
            isMyLocationEnabled = state.hasLocationPermission
        ),
        uiSettings = uiSettings,
        onMapClick = { latLng ->
            onManualLocationPicked?.invoke(
                LocationPoint(
                    latitude = latLng.latitude,
                    longitude = latLng.longitude,
                    name = "Selected Pin",
                    address = String.format(Locale.US, "%.4f, %.4f", latLng.latitude, latLng.longitude)
                )
            )
        }
    ) {
        // 1. Origin Marker
        Marker(
            state = originMarkerState,
            title = "Pickup: ${state.origin.name}",
            snippet = if (state.isManualPickup) "Manually Selected" else "Current Pickup",
            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
        )

        // 2. Destination Marker
        Marker(
            state = destMarkerState,
            title = "Destination: ${state.destination.name}",
            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
        )

        // 3. Walking Radius Circle around Pickup
        if (state.walkingRadiusMeters > 0) {
            Circle(
                center = originLatLng,
                radius = state.walkingRadiusMeters,
                fillColor = Color(0x1A10B981),
                strokeColor = Color(0x8034D399),
                strokeWidth = 4f
            )
        }

        // 4. Candidate Pickup Markers
        for (candidate in state.candidates) {
            if (!candidate.isOriginalPickup) {
                key(candidate.id) {
                    val candLatLng = remember(candidate.location.latitude, candidate.location.longitude) {
                        LatLng(candidate.location.latitude, candidate.location.longitude)
                    }
                    val candMarkerState = rememberMarkerState(position = candLatLng)
                    LaunchedEffect(candLatLng) {
                        candMarkerState.position = candLatLng
                    }
                    val isSelected = candidate.id == state.selectedCandidateId

                    Marker(
                        state = candMarkerState,
                        title = candidate.landmarkName,
                        snippet = candidate.formattedWalkingDistance,
                        icon = BitmapDescriptorFactory.defaultMarker(
                            if (isSelected) BitmapDescriptorFactory.HUE_GREEN else BitmapDescriptorFactory.HUE_ORANGE
                        ),
                        onClick = {
                            onCandidateSelected(candidate.id)
                            false
                        }
                    )

                    Polyline(
                        points = listOf(originLatLng, candLatLng),
                        color = EmeraldLight.copy(alpha = 0.6f),
                        width = 6f
                    )
                }
            }
        }

        // 5. Direct Route Polyline (Vibrant Rapido Yellow)
        Polyline(
            points = listOf(originLatLng, destLatLng),
            color = Color(0xFFFFB800),
            width = 12f
        )
    }
}
