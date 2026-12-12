package com.sushanth.hopshare.ui.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import com.sushanth.hopshare.domain.model.LocationPoint

/**
 * Primary Map-First Composable for HopShare.
 *
 * Uses GoogleMapsCanvas if a valid Google Maps API key is configured and requested,
 * otherwise uses OpenStreetMap (OsmMapView) as the primary open map-data source,
 * and seamlessly falls back to the gesture-driven InteractiveMapCanvas if needed.
 */
@Composable
fun HopShareMapView(
    state: MapOverlayState,
    onCandidateSelected: (String) -> Unit,
    onRecenterClicked: () -> Unit,
    modifier: Modifier = Modifier,
    onManualLocationPicked: ((LocationPoint) -> Unit)? = null,
    onMapCenterChanged: ((LocationPoint) -> Unit)? = null,
    useVectorFallback: Boolean = false,
    useOsmFallback: Boolean = false,
    preferGoogleMapsIfConfigured: Boolean = false
) {
    val context = LocalContext.current
    val hasValidGoogleKey = remember(context) {
        MapCredentialsHelper.hasValidGoogleMapsKey(context)
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            useVectorFallback -> {
                InteractiveMapCanvas(
                    state = state,
                    onCandidateSelected = onCandidateSelected,
                    onRecenterClicked = onRecenterClicked,
                    onManualLocationPicked = onManualLocationPicked,
                    modifier = Modifier.fillMaxSize()
                )
            }
            preferGoogleMapsIfConfigured && hasValidGoogleKey -> {
                GoogleMapsCanvas(
                    state = state,
                    onCandidateSelected = onCandidateSelected,
                    onManualLocationPicked = onManualLocationPicked,
                    modifier = Modifier.fillMaxSize()
                )
            }
            useOsmFallback -> {
                OsmMapView(
                    state = state,
                    onCandidateSelected = onCandidateSelected,
                    onManualLocationPicked = onManualLocationPicked,
                    onMapCenterChanged = onMapCenterChanged,
                    onRecenterClicked = onRecenterClicked,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                MapLibreMapView(
                    state = state,
                    onCandidateSelected = onCandidateSelected,
                    onManualLocationPicked = onManualLocationPicked,
                    onMapCenterChanged = onMapCenterChanged,
                    onRecenterClicked = onRecenterClicked,
                    // Follow the app's theme setting, not just the system one.
                    darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
