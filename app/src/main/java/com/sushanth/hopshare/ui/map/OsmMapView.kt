package com.sushanth.hopshare.ui.map

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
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
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sushanth.hopshare.domain.model.LocationPoint
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.events.DelayedMapListener
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private const val PIN_SETTLE_DELAY_MS = 250L
private const val PIN_MODE_ZOOM = 17.0

private val CARTO_POSITRON_TILE_SOURCE = XYTileSource(
    "CartoDBPositron",
    1,
    20,
    256,
    ".png",
    arrayOf(
        "https://a.basemaps.cartocdn.com/light_all/",
        "https://b.basemaps.cartocdn.com/light_all/",
        "https://c.basemaps.cartocdn.com/light_all/",
        "https://d.basemaps.cartocdn.com/light_all/"
    ),
    "© OpenStreetMap, © CARTO"
)

@Composable
fun OsmMapView(
    state: MapOverlayState,
    onCandidateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    onManualLocationPicked: ((LocationPoint) -> Unit)? = null,
    onRecenterClicked: () -> Unit = {},
    onMapCenterChanged: ((LocationPoint) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }
    var hasError by remember { mutableStateOf(false) }
    var lastOrigin by remember { mutableStateOf(state.origin) }

    val currentOnManualLocationPicked by rememberUpdatedState(onManualLocationPicked)
    val currentOnCandidateSelected by rememberUpdatedState(onCandidateSelected)
    val currentOnMapCenterChanged by rememberUpdatedState(onMapCenterChanged)
    val isPinMode by rememberUpdatedState(state.isPinMode)
    // Plain holder (not Compose state): only the map's update block reads it.
    val wasPinMode = remember { AtomicBoolean(false) }

    if (hasError) {
        InteractiveMapCanvas(
            state = state,
            onCandidateSelected = onCandidateSelected,
            onRecenterClicked = onRecenterClicked,
            onManualLocationPicked = onManualLocationPicked,
            modifier = modifier
        )
        return
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                // Configure OSM User-Agent synchronously BEFORE constructing MapView
                // so initial tile requests comply with OSM Foundation Tile Usage Policy.
                try {
                    Configuration.getInstance().apply {
                        userAgentValue = OsmConfig.USER_AGENT
                        // Keep the tile cache in app-private storage (no storage permission needed).
                        osmdroidBasePath = java.io.File(ctx.cacheDir, "osmdroid")
                        osmdroidTileCache = java.io.File(osmdroidBasePath, "tiles")
                    }
                } catch (_: Exception) {
                    hasError = true
                }

                MapView(ctx).apply {
                    try {
                        setTileSource(CARTO_POSITRON_TILE_SOURCE)
                    } catch (_: Exception) {
                        setTileSource(TileSourceFactory.MAPNIK)
                    }
                    setMultiTouchControls(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    minZoomLevel = OsmConfig.MIN_ZOOM
                    maxZoomLevel = OsmConfig.MAX_ZOOM

                    controller.setZoom(OsmConfig.DEFAULT_ZOOM)
                    controller.setCenter(GeoPoint(state.origin.latitude, state.origin.longitude))

                    // Click event receiver for manual pickup selection using rememberUpdatedState
                    val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                            if (isPinMode) {
                                // The pin is fixed at the centre; a tap brings that spot under it.
                                controller.animateTo(p)
                                return true
                            }
                            currentOnManualLocationPicked?.invoke(
                                LocationPoint(
                                    latitude = p.latitude,
                                    longitude = p.longitude,
                                    name = "Selected Pin",
                                    address = String.format(Locale.US, "%.4f, %.4f", p.latitude, p.longitude)
                                )
                            )
                            return true
                        }

                        override fun longPressHelper(p: GeoPoint): Boolean = false
                    })
                    overlays.add(eventsOverlay)

                    // Report the centre once panning/zooming settles, for the fixed centre pin.
                    addMapListener(DelayedMapListener(object : MapListener {
                        override fun onScroll(event: ScrollEvent?): Boolean = reportCenter()
                        override fun onZoom(event: ZoomEvent?): Boolean = reportCenter()

                        private fun reportCenter(): Boolean {
                            if (!isPinMode) return false
                            val center = mapCenter
                            currentOnMapCenterChanged?.invoke(
                                LocationPoint(
                                    latitude = center.latitude,
                                    longitude = center.longitude,
                                    name = "Pinned location",
                                    address = String.format(Locale.US, "%.5f, %.5f", center.latitude, center.longitude)
                                )
                            )
                            return true
                        }
                    }, PIN_SETTLE_DELAY_MS))
                    mapViewInstance = this // the lifecycle observer below resumes it
                }
            },
            update = { mapView ->
                // Skip redundant overlay teardown and re-allocation if state is unchanged
                if (mapView.tag == state) {
                    return@AndroidView
                }
                mapView.tag = state

                // Detach and remove existing markers/polylines except the MapEventsOverlay at index 0
                while (mapView.overlays.size > 1) {
                    val removed = mapView.overlays.removeAt(mapView.overlays.size - 1)
                    removed.onDetach(mapView)
                }

                val originGeo = GeoPoint(state.origin.latitude, state.origin.longitude)
                val destGeo = GeoPoint(state.destination.latitude, state.destination.longitude)

                if (state.isPinMode) {
                    // Fly to the spot being edited once; afterwards the user drives the camera.
                    if (!wasPinMode.getAndSet(true)) {
                        state.pinStart?.let {
                            mapView.controller.setZoom(PIN_MODE_ZOOM)
                            mapView.controller.animateTo(GeoPoint(it.latitude, it.longitude))
                        }
                    }
                    mapView.invalidate()
                    return@AndroidView
                }
                wasPinMode.set(false)

                // Smoothly pan camera when origin changes
                if (lastOrigin != state.origin) {
                    lastOrigin = state.origin
                    mapView.controller.animateTo(originGeo)
                }

                val originMarker = Marker(mapView).apply {
                    position = originGeo
                    title = "Pickup: ${state.origin.name}"
                    snippet = if (state.isManualPickup) "Manually Selected" else "Current Pickup"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }

                // Home screen: only the pickup, like MapLibreMapView.
                if (!state.showRoute) {
                    mapView.overlays.add(originMarker)
                    mapView.invalidate()
                    return@AndroidView
                }

                // 1. Walking radius circle around pickup
                if (state.walkingRadiusMeters > 0) {
                    val circle = Polygon.pointsAsCircle(originGeo, state.walkingRadiusMeters)
                    val polygon = Polygon(mapView).apply {
                        points = circle
                        fillPaint.color = AndroidColor.argb(35, 16, 185, 129)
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

                        val walkLine = Polyline(mapView).apply {
                            addPoint(originGeo)
                            addPoint(candGeo)
                            outlinePaint.color = if (isSelected) {
                                AndroidColor.argb(230, 52, 211, 153)
                            } else {
                                AndroidColor.argb(180, 6, 182, 212)
                            }
                            outlinePaint.strokeWidth = if (isSelected) 7f else 5f
                            outlinePaint.strokeCap = Paint.Cap.ROUND
                        }
                        mapView.overlays.add(walkLine)

                        val candMarker = Marker(mapView).apply {
                            position = candGeo
                            title = candidate.landmarkName
                            snippet = candidate.formattedWalkingDistance
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            setOnMarkerClickListener { _, _ ->
                                currentOnCandidateSelected(candidate.id)
                                true
                            }
                        }
                        mapView.overlays.add(candMarker)
                    }
                }

                // 3. Direct Route Polyline (Outer dark border + Vibrant Rapido Yellow path)
                val routeOutline = Polyline(mapView).apply {
                    addPoint(originGeo)
                    addPoint(destGeo)
                    outlinePaint.color = AndroidColor.argb(240, 15, 23, 42)
                    outlinePaint.strokeWidth = 14f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                }
                mapView.overlays.add(routeOutline)

                val routeLine = Polyline(mapView).apply {
                    addPoint(originGeo)
                    addPoint(destGeo)
                    outlinePaint.color = AndroidColor.argb(255, 255, 184, 0)
                    outlinePaint.strokeWidth = 10f
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                }
                mapView.overlays.add(routeLine)

                // 4. Pickup Marker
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
            },
            onRelease = { mapView ->
                mapView.overlays.forEach { it.onDetach(mapView) }
                mapView.overlays.clear()
                mapView.onPause()
                mapView.onDetach()
            }
        )

        // Visible OpenStreetMap Attribution Chip (Top-Start)
        Surface(
            modifier = Modifier
                // Top-left below the top bar, level with the camera buttons, so the bottom sheet never covers it.
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 132.dp)
                .clickable {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, OsmConfig.ATTRIBUTION_URL.toUri())
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        // Ignore if no browser is installed
                    }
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
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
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

        // Camera controls on the home screen and map picker only, so they never cover the ride list.
        if (!state.showRoute || state.isPinMode) Column(
            modifier = Modifier
                // Below the top bar so the bottom sheet never covers them.
                .align(Alignment.TopEnd)
                .padding(top = 132.dp, end = 16.dp),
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
                modifier = Modifier.size(48.dp),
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
                modifier = Modifier.size(40.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(Icons.Default.Add, contentDescription = "Zoom In", modifier = Modifier.size(18.dp))
            }

            SmallFloatingActionButton(
                onClick = { mapViewInstance?.controller?.zoomOut() },
                modifier = Modifier.size(40.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Zoom Out", modifier = Modifier.size(18.dp))
            }
        }
    }

    // Bind MapView lifecycle to Activity/Fragment lifecycle to pause tile threads and sensors in background
    DisposableEffect(lifecycleOwner, mapViewInstance) {
        val mapView = mapViewInstance
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView?.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView?.onPause()
        }
    }
}
