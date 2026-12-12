package com.sushanth.hopshare.ui.map

import android.graphics.Color as AndroidColor
import android.view.Gravity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sushanth.hopshare.domain.model.LocationPoint
import org.maplibre.android.MapLibre
import android.graphics.RectF
import org.maplibre.android.camera.CameraPosition
import kotlin.math.log2
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.cos
import kotlin.math.sin

private const val STYLE_LIGHT = "https://tiles.openfreemap.org/styles/positron"
private const val STYLE_DARK = "https://tiles.openfreemap.org/styles/dark"

private const val INITIAL_ZOOM = 14.0
private const val RECENTER_ZOOM = 15.0
private const val PIN_MODE_ZOOM = 16.5
private const val CIRCLE_POINTS = 64
private const val MIN_BOUNDS_DISTANCE_METERS = 100.0

// Share of the map height covered by the bottom sheet on the home screen and on the ride list.
private const val HOME_SHEET_FRACTION = 0.45
private const val RIDE_SHEET_FRACTION = 0.70f
private val NO_PADDING = doubleArrayOf(0.0, 0.0, 0.0, 0.0)

/**
 * Ease to [target] with explicit camera padding. MapLibre keeps padding on the camera, so every move
 * that matters sets it: the target then lands in the middle of the un-padded area.
 */
private fun MapLibreMap.easeTo(target: LatLng, zoom: Double, padding: DoubleArray, onDone: () -> Unit = {}) {
    easeCamera(
        CameraUpdateFactory.newCameraPosition(
            CameraPosition.Builder().target(target).zoom(zoom).padding(padding).build()
        ),
        600,
        object : MapLibreMap.CancelableCallback {
            override fun onCancel() {}
            override fun onFinish() = onDone()
        }
    )
}

/**
 * Padded fits land a little off on screen, so check where [points] actually ended up and, if needed,
 * zoom out and shift until they sit inside [strip] (the map area not covered by the top card and sheet).
 */
private fun MapLibreMap.nudgeIntoStrip(points: List<LatLng>, strip: RectF) {
    fun bounds(): RectF {
        val px = points.map { projection.toScreenLocation(it) }
        return RectF(px.minOf { it.x }, px.minOf { it.y }, px.maxOf { it.x }, px.maxOf { it.y })
    }
    // A tiny or zero-height strip (landscape, split screen) would make log2() NaN or -Infinity.
    if (points.isEmpty() || strip.width() <= 1f || strip.height() <= 1f) return
    val first = bounds()
    val scale = minOf(strip.width() / maxOf(first.width(), 1f), strip.height() / maxOf(first.height(), 1f))
    if (scale > 0f && scale < 1f) moveCamera(CameraUpdateFactory.zoomBy(log2(scale.toDouble())))
    val fitted = bounds()
    scrollBy(strip.centerX() - fitted.centerX(), strip.centerY() - fitted.centerY())
}

private const val SOURCE_WALK_RADIUS = "hs-walk-radius-source"
private const val SOURCE_ROUTE = "hs-route-source"
private const val SOURCE_WALK_LINES = "hs-walk-lines-source"
private const val SOURCE_CANDIDATES = "hs-candidates-source"
private const val SOURCE_PICKUP = "hs-pickup-source"
private const val SOURCE_DROP = "hs-drop-source"

private const val LAYER_WALK_RADIUS_FILL = "hs-walk-radius-fill"
private const val LAYER_WALK_RADIUS_LINE = "hs-walk-radius-line"
private const val LAYER_ROUTE = "hs-route-layer"
private const val LAYER_WALK_LINES = "hs-walk-lines-layer"
private const val LAYER_CANDIDATES = "hs-candidates-layer"
private const val LAYER_PICKUP = "hs-pickup-layer"
private const val LAYER_DROP = "hs-drop-layer"

private val HS_LAYER_IDS = listOf(
    LAYER_WALK_RADIUS_FILL,
    LAYER_WALK_RADIUS_LINE,
    LAYER_ROUTE,
    LAYER_WALK_LINES,
    LAYER_CANDIDATES,
    LAYER_PICKUP,
    LAYER_DROP
)

@Composable
fun MapLibreMapView(
    state: MapOverlayState,
    onCandidateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    onManualLocationPicked: ((LocationPoint) -> Unit)? = null,
    onRecenterClicked: () -> Unit = {},
    onMapCenterChanged: ((LocationPoint) -> Unit)? = null,
    darkTheme: Boolean = isSystemInDarkTheme()
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }
    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    var hasError by remember { mutableStateOf(false) }

    var lastOrigin by remember { mutableStateOf(state.origin) }
    var lastFittedPair by remember { mutableStateOf<Pair<LocationPoint, LocationPoint>?>(null) }
    var appliedStyleUrl by remember { mutableStateOf<String?>(null) }

    val currentState by rememberUpdatedState(state)
    val currentOnManualLocationPicked by rememberUpdatedState(onManualLocationPicked)
    val currentOnCandidateSelected by rememberUpdatedState(onCandidateSelected)
    val currentOnMapCenterChanged by rememberUpdatedState(onMapCenterChanged)
    val currentIsPinMode by rememberUpdatedState(state.isPinMode)

    val wasPinMode = remember { AtomicBoolean(false) }
    val wasShowingRoute = remember { AtomicBoolean(false) }
    val isDestroyed = remember { AtomicBoolean(false) }

    if (hasError) {
        OsmMapView(
            state = state,
            onCandidateSelected = onCandidateSelected,
            modifier = modifier,
            onManualLocationPicked = onManualLocationPicked,
            onRecenterClicked = onRecenterClicked,
            onMapCenterChanged = onMapCenterChanged
        )
        return
    }

    val targetStyleUrl = if (darkTheme) STYLE_DARK else STYLE_LIGHT

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                try {
                    MapLibre.getInstance(ctx.applicationContext)
                } catch (_: Throwable) {
                    hasError = true
                }

                // TextureView mode: clips and layers correctly under Compose overlays (and renders on emulators).
                MapView(ctx, MapLibreMapOptions.createFromAttributes(ctx).textureMode(true)).apply {
                    try {
                        onCreate(null) // start/resume come from the lifecycle observer below
                    } catch (_: Throwable) {
                        hasError = true
                    }

                    addOnDidFailLoadingMapListener {
                        hasError = true
                    }

                    getMapAsync { map ->
                        mapInstance = map
                        val density = ctx.resources.displayMetrics.density
                        map.uiSettings.apply {
                            isCompassEnabled = false
                            isLogoEnabled = false
                            isAttributionEnabled = true
                            // Top-left, level with the camera buttons: the bottom sheet would cover the
                            // required OSM/OpenFreeMap credit at the bottom.
                            attributionGravity = Gravity.TOP or Gravity.START
                            setAttributionMargins((12f * density).toInt(), (132f * density).toInt(), 0, 0)
                        }

                        val initialOrigin = currentState.origin
                        map.moveCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                LatLng(initialOrigin.latitude, initialOrigin.longitude),
                                INITIAL_ZOOM
                            )
                        )

                        map.addOnMapClickListener { latLng ->
                            if (currentIsPinMode) {
                                map.easeCamera(CameraUpdateFactory.newLatLng(latLng))
                                return@addOnMapClickListener true
                            }

                            val style = map.style
                            if (style != null && style.isFullyLoaded) {
                                val screenPoint = map.projection.toScreenLocation(latLng)
                                val features = map.queryRenderedFeatures(screenPoint, LAYER_CANDIDATES)
                                val candidateId = features.firstOrNull()?.getStringProperty("id")
                                if (candidateId != null) {
                                    currentOnCandidateSelected(candidateId)
                                    return@addOnMapClickListener true
                                }
                            }

                            currentOnManualLocationPicked?.invoke(
                                LocationPoint(
                                    latitude = latLng.latitude,
                                    longitude = latLng.longitude,
                                    name = "Selected Pin",
                                    address = String.format(
                                        Locale.US,
                                        "%.4f, %.4f",
                                        latLng.latitude,
                                        latLng.longitude
                                    )
                                )
                            )
                            true
                        }

                        map.addOnCameraIdleListener {
                            if (currentIsPinMode) {
                                val target = map.cameraPosition.target
                                if (target != null) {
                                    currentOnMapCenterChanged?.invoke(
                                        LocationPoint(
                                            latitude = target.latitude,
                                            longitude = target.longitude,
                                            name = "Pinned location",
                                            address = String.format(
                                                Locale.US,
                                                "%.5f, %.5f",
                                                target.latitude,
                                                target.longitude
                                            )
                                        )
                                    )
                                }
                            }
                        }

                        appliedStyleUrl = targetStyleUrl
                        loadStyleAndInitOverlays(
                            map = map,
                            styleUrl = targetStyleUrl,
                            stateProvider = { currentState },
                            onError = { hasError = true }
                        )
                    }

                    mapViewInstance = this
                }
            },
            update = { mapView ->
                val map = mapInstance ?: return@AndroidView

                if (appliedStyleUrl != targetStyleUrl) {
                    appliedStyleUrl = targetStyleUrl
                    loadStyleAndInitOverlays(
                        map = map,
                        styleUrl = targetStyleUrl,
                        stateProvider = { currentState },
                        onError = { hasError = true }
                    )
                } else {
                    val style = map.style
                    if (style != null && style.isFullyLoaded) {
                        updateOverlaySources(style, state)
                    }
                }

                // Camera state transitions
                if (state.isPinMode) {
                    if (!wasPinMode.getAndSet(true)) {
                        val pinTarget = state.pinStart ?: state.origin
                        // No padding: the camera target must sit exactly under the fixed centre pin.
                        map.easeTo(LatLng(pinTarget.latitude, pinTarget.longitude), PIN_MODE_ZOOM, NO_PADDING)
                    }
                    return@AndroidView
                }
                wasPinMode.set(false)

                val originChanged = lastOrigin != state.origin
                lastOrigin = state.origin

                if (!state.showRoute) {
                    // Back on the home screen: drop the route framing and return to the pickup.
                    lastFittedPair = null
                    if (wasShowingRoute.getAndSet(false) || originChanged) {
                        // Keep the pickup in the visible strip above the home sheet.
                        val homePadding = doubleArrayOf(0.0, 0.0, 0.0, mapView.height * HOME_SHEET_FRACTION)
                        map.easeTo(LatLng(state.origin.latitude, state.origin.longitude), RECENTER_ZOOM, homePadding)
                    }
                    return@AndroidView
                }
                wasShowingRoute.set(true)

                val distMeters = state.origin.distanceToMeters(state.destination)
                val currentPair = state.origin to state.destination
                if (distMeters > MIN_BOUNDS_DISTANCE_METERS && lastFittedPair != currentPair) {
                    lastFittedPair = currentPair
                    val bounds = LatLngBounds.Builder()
                        .include(LatLng(state.origin.latitude, state.origin.longitude))
                        .include(LatLng(state.destination.latitude, state.destination.longitude))
                        .build()
                    mapView.post {
                        try {
                            // Frame the route in the strip between the top route card and the ride sheet.
                            val density = mapView.resources.displayMetrics.density
                            val side = (56 * density).toInt()
                            val top = (140 * density).toInt()
                            val bottom = (mapView.height * RIDE_SHEET_FRACTION).toInt()
                            val padding = intArrayOf(side, top, side, bottom)
                            val zoom = map.getCameraForLatLngBounds(bounds, padding)?.zoom ?: RECENTER_ZOOM
                            val strip = RectF(
                                side.toFloat(), top.toFloat(),
                                (mapView.width - side).toFloat(), (mapView.height - bottom).toFloat()
                            )
                            val ends = listOf(
                                LatLng(state.origin.latitude, state.origin.longitude),
                                LatLng(state.destination.latitude, state.destination.longitude)
                            )
                            map.easeTo(bounds.center, zoom, padding.map { it.toDouble() }.toDoubleArray()) {
                                map.nudgeIntoStrip(ends, strip)
                            }
                        } catch (_: Throwable) {
                        }
                    }
                } else if (originChanged) {
                    map.easeCamera(
                        CameraUpdateFactory.newLatLng(
                            LatLng(state.origin.latitude, state.origin.longitude)
                        )
                    )
                }
            },
            onRelease = { mapView ->
                if (!isDestroyed.getAndSet(true)) {
                    try {
                        mapView.onPause()
                        mapView.onStop()
                        mapView.onDestroy()
                    } catch (_: Throwable) {
                    }
                }
            }
        )

        // Camera controls on the home screen and map picker; the ride list keeps the map clear like Rapido.
        if (!state.showRoute || state.isPinMode) Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 132.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FloatingActionButton(
                onClick = {
                    val map = mapInstance
                    if (map != null) {
                        if (state.isPinMode) {
                            // Back to where the picker started (state.origin may be the moving pin itself).
                            val target = state.pinStart ?: state.origin
                            map.easeTo(LatLng(target.latitude, target.longitude), PIN_MODE_ZOOM, NO_PADDING)
                        } else {
                            // Same framing as returning home: pickup stays above the home sheet.
                            val sheetPx = (mapViewInstance?.height ?: 0) * HOME_SHEET_FRACTION
                            map.easeTo(
                                LatLng(state.origin.latitude, state.origin.longitude),
                                RECENTER_ZOOM,
                                doubleArrayOf(0.0, 0.0, 0.0, sheetPx)
                            )
                        }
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
                onClick = { mapInstance?.easeCamera(CameraUpdateFactory.zoomIn()) },
                modifier = Modifier.size(40.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Zoom In",
                    modifier = Modifier.size(18.dp)
                )
            }

            SmallFloatingActionButton(
                onClick = { mapInstance?.easeCamera(CameraUpdateFactory.zoomOut()) },
                modifier = Modifier.size(40.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Zoom Out",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    // Bind MapView lifecycle to Activity/Fragment lifecycle
    DisposableEffect(lifecycleOwner, mapViewInstance) {
        val mapView = mapViewInstance
        val observer = LifecycleEventObserver { _, event ->
            if (isDestroyed.get()) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_START -> mapView?.onStart()
                Lifecycle.Event.ON_RESUME -> mapView?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView?.onPause()
                Lifecycle.Event.ON_STOP -> mapView?.onStop()
                Lifecycle.Event.ON_DESTROY -> {
                    if (!isDestroyed.getAndSet(true)) {
                        mapView?.onDestroy()
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        // Only unhook here. This effect re-runs when the MapView is first stored, so destroying the map in
        // onDispose killed it before it was ready; AndroidView's onRelease handles the real teardown.
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

private fun loadStyleAndInitOverlays(
    map: MapLibreMap,
    styleUrl: String,
    stateProvider: () -> MapOverlayState,
    onError: () -> Unit
) {
    try {
        map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            // Hide POI clutter layers
            for (layer in style.layers) {
                if (layer.id.contains("poi", ignoreCase = true)) {
                    layer.setProperties(PropertyFactory.visibility(Property.NONE))
                }
            }

            setupOverlayLayers(style)
            updateOverlaySources(style, stateProvider())
        }
    } catch (_: Throwable) {
        onError()
    }
}

private fun setupOverlayLayers(style: Style) {
    // 1. Walking radius circle
    style.addSource(GeoJsonSource(SOURCE_WALK_RADIUS))
    style.addLayer(
        FillLayer(LAYER_WALK_RADIUS_FILL, SOURCE_WALK_RADIUS).withProperties(
            PropertyFactory.fillColor(AndroidColor.parseColor("#10B981")),
            PropertyFactory.fillOpacity(0.12f)
        )
    )
    style.addLayer(
        LineLayer(LAYER_WALK_RADIUS_LINE, SOURCE_WALK_RADIUS).withProperties(
            PropertyFactory.lineColor(AndroidColor.parseColor("#34D399")),
            PropertyFactory.lineWidth(1.5f)
        )
    )

    // 2. Route line (origin -> destination)
    style.addSource(GeoJsonSource(SOURCE_ROUTE))
    style.addLayer(
        LineLayer(LAYER_ROUTE, SOURCE_ROUTE).withProperties(
            PropertyFactory.lineColor(AndroidColor.parseColor("#C94F70")),
            PropertyFactory.lineWidth(5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )

    // 3. Walk lines (origin -> each non-original candidate)
    val isSelectedExpr = Expression.eq(Expression.get("selected"), Expression.literal(true))
    style.addSource(GeoJsonSource(SOURCE_WALK_LINES))
    style.addLayer(
        LineLayer(LAYER_WALK_LINES, SOURCE_WALK_LINES).withProperties(
            PropertyFactory.lineColor(
                Expression.switchCase(
                    isSelectedExpr,
                    Expression.color(AndroidColor.parseColor("#34D399")),
                    Expression.color(AndroidColor.parseColor("#06B6D4"))
                )
            ),
            PropertyFactory.lineWidth(
                Expression.switchCase(
                    isSelectedExpr,
                    Expression.literal(4f),
                    Expression.literal(3f)
                )
            ),
            PropertyFactory.lineDasharray(arrayOf(1.5f, 1.5f)),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )

    // 4. Candidate pickup points
    style.addSource(GeoJsonSource(SOURCE_CANDIDATES))
    style.addLayer(
        CircleLayer(LAYER_CANDIDATES, SOURCE_CANDIDATES).withProperties(
            PropertyFactory.circleRadius(6f),
            PropertyFactory.circleColor(
                Expression.switchCase(
                    isSelectedExpr,
                    Expression.color(AndroidColor.parseColor("#10B981")),
                    Expression.color(AndroidColor.parseColor("#06B6D4"))
                )
            ),
            PropertyFactory.circleStrokeColor(AndroidColor.WHITE),
            PropertyFactory.circleStrokeWidth(2f)
        )
    )

    // 5. Pickup point
    style.addSource(GeoJsonSource(SOURCE_PICKUP))
    style.addLayer(
        CircleLayer(LAYER_PICKUP, SOURCE_PICKUP).withProperties(
            PropertyFactory.circleRadius(8f),
            PropertyFactory.circleColor(AndroidColor.parseColor("#1FAA59")),
            PropertyFactory.circleStrokeColor(AndroidColor.WHITE),
            PropertyFactory.circleStrokeWidth(3f)
        )
    )

    // 6. Drop point
    style.addSource(GeoJsonSource(SOURCE_DROP))
    style.addLayer(
        CircleLayer(LAYER_DROP, SOURCE_DROP).withProperties(
            PropertyFactory.circleRadius(8f),
            PropertyFactory.circleColor(AndroidColor.parseColor("#E5484D")),
            PropertyFactory.circleStrokeColor(AndroidColor.WHITE),
            PropertyFactory.circleStrokeWidth(3f)
        )
    )
}

private fun updateOverlaySources(style: Style, state: MapOverlayState) {
    val visibility = if (state.isPinMode) Property.NONE else Property.VISIBLE
    for (layerId in HS_LAYER_IDS) {
        // Home screen keeps just the pickup dot.
        val shown = visibility == Property.VISIBLE && (state.showRoute || layerId == LAYER_PICKUP)
        style.getLayer(layerId)?.setProperties(PropertyFactory.visibility(if (shown) Property.VISIBLE else Property.NONE))
    }
    if (state.isPinMode) return

    val originPt = Point.fromLngLat(state.origin.longitude, state.origin.latitude)
    val destPt = Point.fromLngLat(state.destination.longitude, state.destination.latitude)

    // Walking radius polygon
    style.getSourceAs<GeoJsonSource>(SOURCE_WALK_RADIUS)?.let { source ->
        if (state.walkingRadiusMeters > 0.0) {
            val polygon = buildCirclePolygon(
                center = state.origin,
                radiusMeters = state.walkingRadiusMeters
            )
            source.setGeoJson(FeatureCollection.fromFeature(Feature.fromGeometry(polygon)))
        } else {
            source.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
        }
    }

    // Route line
    style.getSourceAs<GeoJsonSource>(SOURCE_ROUTE)?.setGeoJson(
        FeatureCollection.fromFeature(
            Feature.fromGeometry(LineString.fromLngLats(listOf(originPt, destPt)))
        )
    )

    // Walk lines and candidate markers (non-original candidates only)
    val nonOriginalCandidates = state.candidates.filter { !it.isOriginalPickup }

    val walkLineFeatures = nonOriginalCandidates.map { candidate ->
        val candPt = Point.fromLngLat(candidate.location.longitude, candidate.location.latitude)
        Feature.fromGeometry(LineString.fromLngLats(listOf(originPt, candPt))).apply {
            addStringProperty("id", candidate.id)
            addBooleanProperty("selected", candidate.id == state.selectedCandidateId)
        }
    }
    style.getSourceAs<GeoJsonSource>(SOURCE_WALK_LINES)?.setGeoJson(
        FeatureCollection.fromFeatures(walkLineFeatures)
    )

    val candidateFeatures = nonOriginalCandidates.map { candidate ->
        val candPt = Point.fromLngLat(candidate.location.longitude, candidate.location.latitude)
        Feature.fromGeometry(candPt).apply {
            addStringProperty("id", candidate.id)
            addBooleanProperty("selected", candidate.id == state.selectedCandidateId)
        }
    }
    style.getSourceAs<GeoJsonSource>(SOURCE_CANDIDATES)?.setGeoJson(
        FeatureCollection.fromFeatures(candidateFeatures)
    )

    // Pickup and drop points
    style.getSourceAs<GeoJsonSource>(SOURCE_PICKUP)?.setGeoJson(
        FeatureCollection.fromFeature(Feature.fromGeometry(originPt))
    )
    style.getSourceAs<GeoJsonSource>(SOURCE_DROP)?.setGeoJson(
        FeatureCollection.fromFeature(Feature.fromGeometry(destPt))
    )
}

private fun buildCirclePolygon(center: LocationPoint, radiusMeters: Double): Polygon {
    val metersPerDegLat = 111_320.0
    val metersPerDegLon = (111_320.0 * cos(Math.toRadians(center.latitude))).coerceAtLeast(1e-6)
    val dLat = radiusMeters / metersPerDegLat
    val dLon = radiusMeters / metersPerDegLon

    val ring = ArrayList<Point>(CIRCLE_POINTS + 1)
    for (i in 0..CIRCLE_POINTS) {
        val angle = 2.0 * Math.PI * (i % CIRCLE_POINTS) / CIRCLE_POINTS
        val lat = center.latitude + dLat * sin(angle)
        val lon = center.longitude + dLon * cos(angle)
        ring.add(Point.fromLngLat(lon, lat))
    }
    return Polygon.fromLngLats(listOf(ring))
}
