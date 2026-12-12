package com.sushanth.hopshare.ui.map

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.ui.theme.CyanAccent
import com.sushanth.hopshare.ui.theme.EmeraldLight
import com.sushanth.hopshare.ui.theme.EmeraldPrimary
import com.sushanth.hopshare.ui.theme.Slate400
import com.sushanth.hopshare.ui.theme.Slate700
import com.sushanth.hopshare.ui.theme.Slate800
import com.sushanth.hopshare.ui.theme.Slate900
import com.sushanth.hopshare.ui.theme.Slate950
import com.sushanth.hopshare.ui.theme.White
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToLong

/**
 * High-contrast, gesture-driven vector map canvas that renders accurate spatial coordinates,
 * walking radius circles, pedestrian walking connectors, and candidate pickup pins.
 *
 * Provides a dependable, zero-dependency map visualization that operates seamlessly
 * regardless of Google Play Services or Maps API key availability.
 */
@Composable
fun InteractiveMapCanvas(
    state: MapOverlayState,
    onCandidateSelected: (String) -> Unit,
    onRecenterClicked: () -> Unit,
    modifier: Modifier = Modifier,
    onManualLocationPicked: ((LocationPoint) -> Unit)? = null
) {
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var showSdkInfoDialog by remember { mutableStateOf(false) }

    val currentOnCandidateSelected by rememberUpdatedState(onCandidateSelected)
    val currentOnManualLocationPicked by rememberUpdatedState(onManualLocationPicked)

    val density = LocalDensity.current
    val labelTextSizePx = with(density) { 10.sp.toPx() }

    // Pre-allocate native drawing objects once per composition instead of 6-8x per 60fps frame
    val labelPaint = remember(labelTextSizePx) {
        Paint().apply {
            isAntiAlias = true
            textSize = labelTextSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }
    val reusableTextBounds = remember { Rect() }
    val radiusDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f) }
    val walkPathDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) }

    // Pulsing animation for active pickup pin
    val infiniteTransition = rememberInfiniteTransition(label = "pulseTransition")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 18f,
        targetValue = 38f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseRadius"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC))
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        panOffsetX += pan.x
                        panOffsetY += pan.y
                        zoomScale = (zoomScale * zoom).coerceIn(0.5f, 6.0f)
                    }
                }
                .pointerInput(state.origin, state.destination, state.candidates, panOffsetX, panOffsetY, zoomScale) {
                    detectTapGestures { tapOffset ->
                        val projection = calculateProjection(
                            origin = state.origin,
                            destination = state.destination,
                            canvasWidth = size.width.toFloat(),
                            canvasHeight = size.height.toFloat(),
                            panX = panOffsetX,
                            panY = panOffsetY,
                            zoom = zoomScale
                        )

                        // Hit-test candidate markers first
                        var hitCandidate = false
                        for (candidate in state.candidates) {
                            val candidatePixel = projection.project(candidate.location)
                            val distance = (candidatePixel - tapOffset).getDistance()
                            if (distance < 50f) {
                                currentOnCandidateSelected(candidate.id)
                                hitCandidate = true
                                break
                            }
                        }

                        // If no candidate marker was tapped, allow manual map pin drop if callback provided
                        if (!hitCandidate) {
                            currentOnManualLocationPicked?.invoke(projection.unproject(tapOffset))
                        }
                    }
                }
        ) {
            val projection = calculateProjection(
                origin = state.origin,
                destination = state.destination,
                canvasWidth = size.width,
                canvasHeight = size.height,
                panX = panOffsetX,
                panY = panOffsetY,
                zoom = zoomScale
            )

            // 1. Draw styled road grid background
            drawRoadGridBackground(panOffsetX, panOffsetY, zoomScale)

            // 2. Draw Walking Radius Circle around Pickup
            val originPixel = projection.project(state.origin)
            val radiusPixels = projection.metersToPixels(state.walkingRadiusMeters)

            // Home screen and map picker: pickup only, no route, walking spots or default drop.
            val drawRoute = state.showRoute && !state.isPinMode

            if (drawRoute && radiusPixels > 5f) {
                drawCircle(
                    color = EmeraldPrimary.copy(alpha = 0.07f),
                    radius = radiusPixels,
                    center = originPixel
                )
                drawCircle(
                    color = EmeraldLight.copy(alpha = 0.45f),
                    radius = radiusPixels,
                    center = originPixel,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = radiusDashEffect
                    )
                )
            }

            // 3. Draw Route Polyline connecting Origin and Destination
            val destPixel = projection.project(state.destination)
            if (drawRoute) drawRouteConnector(originPixel, destPixel)

            // 4. Draw Walking Paths from Origin to Candidates
            if (drawRoute) for (candidate in state.candidates) {
                if (!candidate.isOriginalPickup) {
                    val candPixel = projection.project(candidate.location)
                    val isSelected = candidate.id == state.selectedCandidateId

                    drawLine(
                        color = if (isSelected) EmeraldLight else EmeraldPrimary.copy(alpha = 0.45f),
                        start = originPixel,
                        end = candPixel,
                        strokeWidth = if (isSelected) 3.dp.toPx() else 1.5.dp.toPx(),
                        pathEffect = walkPathDashEffect,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 5. Draw Candidate Pickup Markers
            if (drawRoute) for (candidate in state.candidates) {
                if (!candidate.isOriginalPickup) {
                    val candPixel = projection.project(candidate.location)
                    val isSelected = candidate.id == state.selectedCandidateId
                    drawCandidateMarker(candPixel, candidate, isSelected, labelPaint, reusableTextBounds)
                }
            }

            // 6. Draw Origin / Pickup Marker (with pulsating ring)
            drawCircle(
                color = EmeraldPrimary.copy(alpha = pulseAlpha),
                radius = pulseRadius * this.density,
                center = originPixel
            )
            drawPickupMarker(originPixel, state.origin.name, state.isManualPickup, labelPaint, reusableTextBounds)

            // 7. Draw Destination Marker
            if (drawRoute) drawDestinationMarker(destPixel, state.destination.name, labelPaint, reusableTextBounds)
        }

        // --- Floating Map Controls ---

        // Top Status Capsule (Indicating Vector Map Engine & Key Configuration)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Slate900.copy(alpha = 0.92f),
            border = androidx.compose.foundation.BorderStroke(1.dp, Slate700),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(EmeraldLight, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "HopShare Vector Map Canvas",
                    color = White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = { showSdkInfoDialog = true },
                    modifier = Modifier.size(18.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Map SDK Information",
                        tint = Slate400,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Right-Side Controls: Recenter, Zoom In, Zoom Out
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SmallFloatingActionButton(
                onClick = {
                    panOffsetX = 0f
                    panOffsetY = 0f
                    zoomScale = 1.0f
                    onRecenterClicked()
                },
                containerColor = Slate900,
                contentColor = EmeraldLight,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Recenter Map on Pickup",
                    modifier = Modifier.size(18.dp)
                )
            }

            SmallFloatingActionButton(
                onClick = { zoomScale = (zoomScale * 1.3f).coerceAtMost(6.0f) },
                containerColor = Slate900,
                contentColor = White,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Zoom In",
                    modifier = Modifier.size(18.dp)
                )
            }

            SmallFloatingActionButton(
                onClick = { zoomScale = (zoomScale / 1.3f).coerceAtLeast(0.5f) },
                containerColor = Slate900,
                contentColor = White,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "Zoom Out",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }

    if (showSdkInfoDialog) {
        AlertDialog(
            onDismissRequest = { showSdkInfoDialog = false },
            title = {
                Text(
                    text = "Map Visualization Engine",
                    fontWeight = FontWeight.Bold,
                    color = White
                )
            },
            text = {
                Text(
                    text = "HopShare's high-contrast vector map canvas renders real geographic coordinates, candidate pickup pins, walking radius boundaries, and routes with zero external network dependencies.\n\nTo enable Google Maps satellite and street tiles, supply your Google Maps API key via MAPS_API_KEY in local.properties or your CI environment.",
                    color = Slate400,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showSdkInfoDialog = false }) {
                    Text(text = "Understood", color = EmeraldLight)
                }
            },
            containerColor = Slate900
        )
    }
}

// ---------------- Helper Drawing Functions ----------------

private fun DrawScope.drawRoadGridBackground(
    panX: Float,
    panY: Float,
    zoom: Float
) {
    val gridSpacing = 70.dp.toPx() * zoom.coerceIn(0.7f, 1.5f)
    val startX = panX % gridSpacing
    val startY = panY % gridSpacing
    val blockColor = Color(0xFFCBD5E1)

    // Minor local street grid
    var x = startX
    while (x < size.width) {
        drawLine(
            color = blockColor,
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 2.dp.toPx()
        )
        x += gridSpacing
    }

    var y = startY
    while (y < size.height) {
        drawLine(
            color = blockColor,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 2.dp.toPx()
        )
        y += gridSpacing
    }

    // Clean white arterial avenue roads
    val mainRoadColor = Color.White
    val mainRoadBorder = Color(0xFF94A3B8)

    // Horizontal main avenue
    drawLine(
        color = mainRoadBorder,
        start = Offset(0f, size.height * 0.4f + panY * 0.5f),
        end = Offset(size.width, size.height * 0.4f + panY * 0.5f),
        strokeWidth = 10.dp.toPx()
    )
    drawLine(
        color = mainRoadColor,
        start = Offset(0f, size.height * 0.4f + panY * 0.5f),
        end = Offset(size.width, size.height * 0.4f + panY * 0.5f),
        strokeWidth = 7.dp.toPx()
    )

    // Vertical main avenue
    drawLine(
        color = mainRoadBorder,
        start = Offset(size.width * 0.5f + panX * 0.5f, 0f),
        end = Offset(size.width * 0.5f + panX * 0.5f, size.height),
        strokeWidth = 10.dp.toPx()
    )
    drawLine(
        color = mainRoadColor,
        start = Offset(size.width * 0.5f + panX * 0.5f, 0f),
        end = Offset(size.width * 0.5f + panX * 0.5f, size.height),
        strokeWidth = 7.dp.toPx()
    )
}

private fun DrawScope.drawRouteConnector(start: Offset, end: Offset) {
    // Outer dark outline
    drawLine(
        color = Color(0xFF0F172A).copy(alpha = 0.85f),
        start = start,
        end = end,
        strokeWidth = 10.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Inner bright Rapido Yellow polyline
    drawLine(
        color = Color(0xFFFFB800),
        start = start,
        end = end,
        strokeWidth = 6.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Direction mid-point indicator
    val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
    drawCircle(
        color = Color(0xFF0F172A),
        radius = 5.dp.toPx(),
        center = mid
    )
    drawCircle(
        color = Color(0xFFFFB800),
        radius = 3.dp.toPx(),
        center = mid
    )
}

private fun DrawScope.drawPickupMarker(
    pos: Offset,
    name: String,
    isManual: Boolean,
    labelPaint: Paint,
    bounds: Rect
) {
    drawCircle(
        color = EmeraldPrimary,
        radius = 10.dp.toPx(),
        center = pos
    )
    drawCircle(
        color = White,
        radius = 4.5.dp.toPx(),
        center = pos
    )

    val shortName = if (name.length > 20) name.take(18) + "…" else name
    val label = if (isManual) "MANUAL: $shortName" else "PICKUP: $shortName"

    drawMarkerLabel(
        text = label,
        center = Offset(pos.x, pos.y - 20.dp.toPx()),
        bgColor = Slate900,
        textColor = EmeraldLight,
        paint = labelPaint,
        bounds = bounds
    )
}

private fun DrawScope.drawDestinationMarker(
    pos: Offset,
    name: String,
    labelPaint: Paint,
    bounds: Rect
) {
    drawCircle(
        color = CyanAccent,
        radius = 10.dp.toPx(),
        center = pos
    )
    drawCircle(
        color = White,
        radius = 4.5.dp.toPx(),
        center = pos
    )

    val shortName = if (name.length > 20) name.take(18) + "…" else name
    drawMarkerLabel(
        text = "DROP: $shortName",
        center = Offset(pos.x, pos.y - 20.dp.toPx()),
        bgColor = Slate900,
        textColor = CyanAccent,
        paint = labelPaint,
        bounds = bounds
    )
}

private fun DrawScope.drawCandidateMarker(
    pos: Offset,
    candidate: PickupPoint,
    isSelected: Boolean,
    labelPaint: Paint,
    bounds: Rect
) {
    val color = if (isSelected) EmeraldLight else CyanAccent

    drawCircle(
        color = color.copy(alpha = if (isSelected) 0.9f else 0.6f),
        radius = if (isSelected) 10.dp.toPx() else 7.dp.toPx(),
        center = pos,
        style = Stroke(width = 2.dp.toPx())
    )
    drawCircle(
        color = color,
        radius = if (isSelected) 5.dp.toPx() else 3.5.dp.toPx(),
        center = pos
    )

    val label = "${candidate.walkingDistanceMeters.roundToLong()}m walk"
    drawMarkerLabel(
        text = label,
        center = Offset(pos.x, pos.y + 16.dp.toPx()),
        bgColor = if (isSelected) EmeraldPrimary else Slate900,
        textColor = if (isSelected) Slate950 else White,
        paint = labelPaint,
        bounds = bounds
    )
}

private fun DrawScope.drawMarkerLabel(
    text: String,
    center: Offset,
    bgColor: Color,
    textColor: Color,
    paint: Paint,
    bounds: Rect
) {
    paint.getTextBounds(text, 0, text.length, bounds)

    val paddingH = 16f
    val paddingV = 8f
    val rectLeft = center.x - (bounds.width() / 2f) - paddingH
    val rectTop = center.y - (bounds.height() / 2f) - paddingV
    val rectRight = center.x + (bounds.width() / 2f) + paddingH
    val rectBottom = center.y + (bounds.height() / 2f) + paddingV
    val pillSize = Size(rectRight - rectLeft, rectBottom - rectTop)
    val cornerRadius = CornerRadius(10f, 10f)

    // Background pill
    drawRoundRect(
        color = bgColor,
        topLeft = Offset(rectLeft, rectTop),
        size = pillSize,
        cornerRadius = cornerRadius
    )

    // Border
    drawRoundRect(
        color = Slate700,
        topLeft = Offset(rectLeft, rectTop),
        size = pillSize,
        cornerRadius = cornerRadius,
        style = Stroke(width = 1f)
    )

    // Text (use toArgb() instead of Color.hashCode() which produces corrupted ULong XOR colors)
    paint.color = textColor.toArgb()
    drawContext.canvas.nativeCanvas.drawText(
        text,
        center.x,
        center.y + (bounds.height() / 2f) - 2f,
        paint
    )
}

// ---------------- Canvas Projection Engine ----------------

class CanvasProjection(
    private val centerLat: Double,
    private val centerLon: Double,
    private val scalePixelsPerDegreeLat: Float,
    private val scalePixelsPerDegreeLon: Float,
    private val canvasCenterX: Float,
    private val canvasCenterY: Float,
    private val panX: Float,
    private val panY: Float,
    private val zoom: Float
) {
    fun project(point: LocationPoint): Offset {
        val dLon = point.longitude - centerLon
        val dLat = point.latitude - centerLat

        val px = canvasCenterX + (dLon * scalePixelsPerDegreeLon * zoom).toFloat() + panX
        val py = canvasCenterY - (dLat * scalePixelsPerDegreeLat * zoom).toFloat() + panY

        return Offset(px, py)
    }

    fun unproject(offset: Offset): LocationPoint {
        val safeZoom = zoom.coerceAtLeast(0.1f)
        val dLon = (offset.x - panX - canvasCenterX) / (scalePixelsPerDegreeLon * safeZoom)
        val dLat = (canvasCenterY + panY - offset.y) / (scalePixelsPerDegreeLat * safeZoom)
        val lat = centerLat + dLat
        val lon = centerLon + dLon
        return LocationPoint(
            latitude = lat,
            longitude = lon,
            name = "Selected Pin",
            address = String.format(Locale.US, "%.4f, %.4f", lat, lon)
        )
    }

    fun metersToPixels(meters: Double): Float {
        // ~111,139 meters per degree latitude
        val degrees = meters / 111139.0
        return (degrees * scalePixelsPerDegreeLat * zoom).toFloat()
    }
}

private fun calculateProjection(
    origin: LocationPoint,
    destination: LocationPoint,
    canvasWidth: Float,
    canvasHeight: Float,
    panX: Float,
    panY: Float,
    zoom: Float
): CanvasProjection {
    val centerLat = (origin.latitude + destination.latitude) / 2.0
    val centerLon = (origin.longitude + destination.longitude) / 2.0

    val latSpan = abs(origin.latitude - destination.latitude).coerceAtLeast(0.015)
    val lonSpan = abs(origin.longitude - destination.longitude).coerceAtLeast(0.015)

    // Target visible area: 65% of viewport width and 45% of viewport height
    val targetWidth = canvasWidth * 0.65f
    val targetHeight = canvasHeight * 0.45f

    val scaleLon = (targetWidth / lonSpan).toFloat()
    val cosLat = cos(Math.toRadians(centerLat)).toFloat().coerceAtLeast(0.1f)
    val scaleLat = (targetHeight / latSpan).toFloat().coerceAtMost(scaleLon / cosLat)

    return CanvasProjection(
        centerLat = centerLat,
        centerLon = centerLon,
        scalePixelsPerDegreeLat = scaleLat,
        scalePixelsPerDegreeLon = scaleLon,
        canvasCenterX = canvasWidth / 2f,
        canvasCenterY = canvasHeight * 0.40f, // Center slightly above midpoint to allow room for bottom sheet
        panX = panX,
        panY = panY,
        zoom = zoom
    )
}
