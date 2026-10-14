package com.sushanth.hopshare.ui.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.sushanth.hopshare.ui.theme.CyanAccent
import com.sushanth.hopshare.ui.theme.EmeraldLight
import com.sushanth.hopshare.ui.theme.EmeraldPrimary

/**
 * Production Google Maps Compose implementation activated when a verified Maps API key is configured.
 */
@Composable
fun GoogleMapsCanvas(
    state: MapOverlayState,
    onCandidateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val originLatLng = LatLng(state.origin.latitude, state.origin.longitude)
    val destLatLng = LatLng(state.destination.latitude, state.destination.longitude)

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(originLatLng, 13.5f)
    }

    // Auto-fit camera bounds to include origin and destination
    LaunchedEffect(state.origin, state.destination) {
        try {
            val bounds = LatLngBounds.builder()
                .include(originLatLng)
                .include(destLatLng)
                .build()
            cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 150))
        } catch (e: Exception) {
            // Bounds calculation fallback
        }
    }

    GoogleMap(
        modifier = modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            isMyLocationEnabled = state.hasLocationPermission,
            mapStyleOptions = MapStyleOptions(DARK_MAP_JSON_STYLE)
        ),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false
        )
    ) {
        // 1. Origin Marker
        Marker(
            state = MarkerState(position = originLatLng),
            title = "Pickup: ${state.origin.name}",
            snippet = if (state.isManualPickup) "Manually Selected" else "Current Pickup",
            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
        )

        // 2. Destination Marker
        Marker(
            state = MarkerState(position = destLatLng),
            title = "Destination: ${state.destination.name}",
            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_CYAN)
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
                val candLatLng = LatLng(candidate.location.latitude, candidate.location.longitude)
                val isSelected = candidate.id == state.selectedCandidateId

                Marker(
                    state = MarkerState(position = candLatLng),
                    title = candidate.landmarkName,
                    snippet = candidate.formattedWalkingDistance,
                    icon = BitmapDescriptorFactory.defaultMarker(
                        if (isSelected) BitmapDescriptorFactory.HUE_GREEN else BitmapDescriptorFactory.HUE_YELLOW
                    ),
                    onClick = {
                        onCandidateSelected(candidate.id)
                        false
                    }
                )

                // Dotted walking line from pickup to candidate
                Polyline(
                    points = listOf(originLatLng, candLatLng),
                    color = EmeraldLight.copy(alpha = 0.6f),
                    width = 6f
                )
            }
        }

        // 5. Direct Route Polyline
        Polyline(
            points = listOf(originLatLng, destLatLng),
            color = CyanAccent,
            width = 10f
        )
    }
}

private const val DARK_MAP_JSON_STYLE = """
[
  { "elementType": "geometry", "stylers": [ { "color": "#111827" } ] },
  { "elementType": "labels.text.fill", "stylers": [ { "color": "#9ca3af" } ] },
  { "elementType": "labels.text.stroke", "stylers": [ { "color": "#111827" } ] },
  { "featureType": "road", "elementType": "geometry", "stylers": [ { "color": "#1f2937" } ] },
  { "featureType": "road", "elementType": "geometry.stroke", "stylers": [ { "color": "#374151" } ] },
  { "featureType": "water", "elementType": "geometry", "stylers": [ { "color": "#030712" } ] }
]
"""
