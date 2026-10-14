package com.sushanth.hopshare.ui.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.sushanth.hopshare.domain.model.LocationPoint

/**
 * Primary Map-First Composable for HopShare.
 *
 * Uses OpenStreetMap (OsmMapView) as the primary map-data source,
 * complying with OSM tile usage policy and attribution rules.
 * Seamlessly falls back to the gesture-driven InteractiveMapCanvas if needed.
 */
@Composable
fun HopShareMapView(
    state: MapOverlayState,
    onCandidateSelected: (String) -> Unit,
    onRecenterClicked: () -> Unit,
    modifier: Modifier = Modifier,
    onManualLocationPicked: ((LocationPoint) -> Unit)? = null,
    useVectorFallback: Boolean = false
) {
    Box(modifier = modifier.fillMaxSize()) {
        if (useVectorFallback) {
            InteractiveMapCanvas(
                state = state,
                onCandidateSelected = onCandidateSelected,
                onRecenterClicked = onRecenterClicked,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            OsmMapView(
                state = state,
                onCandidateSelected = onCandidateSelected,
                onManualLocationPicked = onManualLocationPicked,
                onRecenterClicked = onRecenterClicked,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
