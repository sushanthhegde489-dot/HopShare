package com.sushanth.hopshare.ui.map

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.net.Uri
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.ui.theme.CyanAccent
import com.sushanth.hopshare.ui.theme.EmeraldPrimary
import com.sushanth.hopshare.ui.theme.MaroonPrimary
import com.sushanth.hopshare.ui.theme.RoseAccent
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline

@Composable
fun OsmMapView(
    state: MapOverlayState,
    onCandidateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    onManualLocationPicked: ((LocationPoint) -> Unit)? = null,
    onRecenterClicked: () -> Unit = {}
) {
    val context = LocalContext.current
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }
    var hasError by remember { mutableStateOf(false) }

    // Ensure OSM configuration is initialized with custom User-Agent policy
    LaunchedEffect(Unit) {
        try {
            Configuration.getInstance().userAgentValue = OsmConfig.USER_AGENT
        } catch (_: Exception) {
            hasError = true
        }
    }

    if (hasError) {
        // Fallback to high-contrast InteractiveMapCanvas
        InteractiveMapCanvas(
            state = state,
            onCandidateSelected = onCandidateSelected,
            onRecenterClicked = onRecenterClicked,
            modifier = modifier
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    minZoomLevel = OsmConfig.MIN_ZOOM
                    maxZoomLevel = OsmConfig.MAX_ZOOM

                    val controller = controller
                    controller.setZoom(OsmConfig.DEFAULT_ZOOM)
                    val originGeo = GeoPoint(state.origin.latitude, state.origin.longitude)
                    controller.setCenter(originGeo)

                    // Click event receiver for manual pickup selection
                    val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                            onManualLocationPicked?.invoke(
                                LocationPoint(
                                    latitude = p.latitude,
                                    longitude = p.longitude,
                                    name = "Selected Pin",
                                    address = "${"%.4f".format(p.latitude)}, ${"%.4f".format(p.longitude)}"
                                )
                            )
                            return true
                        }

                        override fun longPressHelper(p: GeoPoint): Boolean = false
                    })
                    overlays.add(eventsOverlay)

                    mapViewInstance = this
                }
            },
            update = { mapView ->
                // Clear existing markers/polylines except the MapEventsOverlay at index 0
                while (mapView.overlays.size > 1) {
                    mapView.overlays.removeAt(mapView.overlays.size - 1)
                }

                val originGeo = GeoPoint(state.origin.latitude, state.origin.longitude)
                val destGeo = GeoPoint(state.destination.latitude, state.destination.longitude)

                // 1. Walking radius circle around pickup
                if (state.walkingRadiusMeters > 0) {
                    val circle = Polygon.pointsAsCircle(originGeo, state.walkingRadiusMeters)
                    val polygon = Polygon(mapView).apply {
                        points = circle
                        fillPaint.color = AndroidColor.argb(35, 16, 185, 129) // Emerald transparent
                        outlinePaint.color = AndroidColor.argb(160, 52, 211, 153)
                        outlinePaint.strokeWidth = 3f
                    }
                    mapView.overlays.add(polygon)
                }

                // 2. Candidate Alternative Pickup Markers
                for (candidate in state.candidates) {
                    if (!candidate.isOriginalPickup) {
                        val candGeo = GeoPoint(candidate.location.latitude, candidate.location.longitude)
                        val isSelected = candidate.id == state.selectedCandidateId

                        // Connecting dotted line from pickup to candidate
                        val walkLine = Polyline(mapView).apply {
                            addPoint(originGeo)
                            addPoint(candGeo)
                            outlinePaint.color = AndroidColor.argb(180, 6, 182, 212) // CyanAccent
                            outlinePaint.strokeWidth = 5f
                            outlinePaint.strokeCap = Paint.Cap.ROUND
                        }
                        mapView.overlays.add(walkLine)

                        val candMarker = Marker(mapView).apply {
                            position = candGeo
                            title = candidate.landmarkName
                            snippet = candidate.formattedWalkingDistance
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            setOnMarkerClickListener { _, _ ->
                                onCandidateSelected(candidate.id)
                                true
                            }
                        }
                        mapView.overlays.add(candMarker)
                    }
                }

                // 3. Direct Route Polyline
                val routeLine = Polyline(mapView).apply {
                    addPoint(originGeo)
                    addPoint(destGeo)
                    outlinePaint.color = AndroidColor.argb(220, 201, 79, 112) // RoseAccent
                    outlinePaint.strokeWidth = 10f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                }
                mapView.overlays.add(routeLine)

                // 4. Pickup Marker
                val originMarker = Marker(mapView).apply {
                    position = originGeo
                    title = "Pickup: ${state.origin.name}"
                    snippet = if (state.isManualPickup) "Manually Selected" else "Current Pickup"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                mapView.overlays.add(originMarker)

                // 5. Destination Marker
                val destMarker = Marker(mapView).apply {
                    position = destGeo
                    title = "Destination: ${state.destination.name}"
                    snippet = state.destination.address
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                mapView.overlays.add(destMarker)

                mapView.invalidate()
            }
        )

        // Visible OpenStreetMap Attribution Chip (Top-Start)
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 16.dp, top = 64.dp)
                .clickable {
                    val intent = Intent(Intent.ACTION_VIEW, OsmConfig.ATTRIBUTION_URL.toUri())
                    context.startActivity(intent)
                },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
            tonalElevation = 4.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(EmeraldPrimary, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = OsmConfig.ATTRIBUTION_TEXT,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
            }
        }

        // Floating Camera Controls (Recenter, Zoom In, Zoom Out)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FloatingActionButton(
                onClick = {
                    mapViewInstance?.let { mv ->
                        val originGeo = GeoPoint(state.origin.latitude, state.origin.longitude)
                        mv.controller.animateTo(originGeo)
                        mv.controller.setZoom(OsmConfig.DEFAULT_ZOOM)
                    }
                    onRecenterClicked()
                },
                modifier = Modifier.size(44.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Recenter",
                    modifier = Modifier.size(20.dp)
                )
            }

            SmallFloatingActionButton(
                onClick = { mapViewInstance?.controller?.zoomIn() },
                modifier = Modifier.size(36.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(Icons.Default.Add, contentDescription = "Zoom In", modifier = Modifier.size(18.dp))
            }

            SmallFloatingActionButton(
                onClick = { mapViewInstance?.controller?.zoomOut() },
                modifier = Modifier.size(36.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom Out", modifier = Modifier.size(18.dp))
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mapViewInstance?.onDetach()
        }
    }
}
