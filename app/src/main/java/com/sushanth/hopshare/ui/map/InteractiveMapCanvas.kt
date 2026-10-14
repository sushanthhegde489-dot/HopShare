package com.sushanth.hopshare.ui.map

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
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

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
    modifier: Modifier = Modifier
) {
    var panOffsetX by remember { mutableFloatStateOf(0f) }
    var panOffsetY by remember { mutableFloatStateOf(0f) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var showSdkInfoDialog by remember { mutableStateOf(false) }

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
            .background(Slate950)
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
                .pointerInput(state.candidates, panOffsetX, panOffsetY, zoomScale) {
                    detectTapGestures { tapOffset ->
                        // Hit-test candidate markers
                        val projection = calculateProjection(
                            origin = state.origin,
                            destination = state.destination,
                            canvasWidth = size.width.toFloat(),
                            canvasHeight = size.height.toFloat(),
                            panX = panOffsetX,
                            panY = panOffsetY,
                            zoom = zoomScale
                        )

                        for (candidate in state.candidates) {
                            val candidatePixel = projection.project(candidate.location)
                            val distance = (candidatePixel - tapOffset).getDistance()
                            if (distance < 50f) {
                                onCandidateSelected(candidate.id)
                                break
                            }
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
            drawRoadGridBackground(projection, panOffsetX, panOffsetY, zoomScale)

            // 2. Draw Walking Radius Circle around Pickup
            val originPixel = projection.project(state.origin)
            val radiusMeters = state.walkingRadiusMeters
            val radiusPixels = projection.metersToPixels(radiusMeters)

            if (radiusPixels > 5f) {
                // Outer glow & fill
                drawCircle(
                    color = EmeraldPrimary.copy(alpha = 0.07f),
                    radius = radiusPixels,
                    center = originPixel
                )
                // Dashed border
                drawCircle(
                    color = EmeraldLight.copy(alpha = 0.45f),
                    radius = radiusPixels,
                    center = originPixel,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                    )
                )
            }

            // 3. Draw Route Polyline connecting Origin and Destination
            val destPixel = projection.project(state.destination)
            drawRouteConnector(originPixel, destPixel)

            // 4. Draw Walking Paths from Origin to Candidates
            for (candidate in state.candidates) {
                if (!candidate.isOriginalPickup) {
                    val candPixel = projection.project(candidate.location)
                    val isSelected = candidate.id == state.selectedCandidateId

                    drawLine(
                        color = if (isSelected) EmeraldLight else EmeraldPrimary.copy(alpha = 0.45f),
                        start = originPixel,
                        end = candPixel,
                        strokeWidth = if (isSelected) 3.dp.toPx() else 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                        cap = StrokeCap.Round
                    )
                }
            }

            // 5. Draw Candidate Pickup Markers
            for (candidate in state.candidates) {
                if (!candidate.isOriginalPickup) {
                    val candPixel = projection.project(candidate.location)
                    val isSelected = candidate.id == state.selectedCandidateId
                    drawCandidateMarker(candPixel, candidate, isSelected)
                }
            }

            // 6. Draw Origin / Pickup Marker (with pulsating ring)
            drawCircle(
                color = EmeraldPrimary.copy(alpha = pulseAlpha),
                radius = pulseRadius * density,
                center = originPixel
            )
            drawPickupMarker(originPixel, state.origin.name, state.isManualPickup)

            // 7. Draw Destination Marker
            drawDestinationMarker(destPixel, state.destination.name)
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
    projection: CanvasProjection,
    panX: Float,
    panY: Float,
    zoom: Float
) {
    val gridSpacing = 60.dp.toPx() * zoom.coerceIn(0.7f, 1.5f)
    val startX = (panX % gridSpacing)
    val startY = (panY % gridSpacing)

    var x = startX
    while (x < size.width) {
        drawLine(
            color = Slate900.copy(alpha = 0.45f),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 1f
        )
        x += gridSpacing
    }

    var y = startY
    while (y < size.height) {
        drawLine(
            color = Slate900.copy(alpha = 0.45f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 1f
        )
        y += gridSpacing
    }

    // Arterial road accents
    val roadColor = Slate800.copy(alpha = 0.5f)
    drawLine(
        color = roadColor,
        start = Offset(0f, size.height * 0.35f + panY * 0.5f),
        end = Offset(size.width, size.height * 0.45f + panY * 0.5f),
        strokeWidth = 4.dp.toPx()
    )
    drawLine(
        color = roadColor,
        start = Offset(size.width * 0.25f + panX * 0.5f, 0f),
        end = Offset(size.width * 0.75f + panX * 0.5f, size.height),
        strokeWidth = 4.dp.toPx()
    )
}

private fun DrawScope.drawRouteConnector(start: Offset, end: Offset) {
    // Outer glow
    drawLine(
        color = CyanAccent.copy(alpha = 0.22f),
        start = start,
        end = end,
        strokeWidth = 12.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Inner bright polyline
    drawLine(
        color = CyanAccent,
        start = start,
        end = end,
        strokeWidth = 3.5.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Direction mid-point indicator
    val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
    drawCircle(
        color = White,
        radius = 4.dp.toPx(),
        center = mid
    )
}

private fun DrawScope.drawPickupMarker(pos: Offset, name: String, isManual: Boolean) {
    // Outer emerald circle
    drawCircle(
        color = EmeraldPrimary,
        radius = 10.dp.toPx(),
        center = pos
    )
    // Inner white dot
    drawCircle(
        color = White,
        radius = 4.5.dp.toPx(),
        center = pos
    )

    // Label pill
    val shortName = if (name.length > 20) name.take(18) + "…" else name
    val label = if (isManual) "MANUAL: $shortName" else "PICKUP: $shortName"

    drawMarkerLabel(
        text = label,
        center = Offset(pos.x, pos.y - 20.dp.toPx()),
        bgColor = Slate900,
        textColor = EmeraldLight
    )
}

private fun DrawScope.drawDestinationMarker(pos: Offset, name: String) {
    // Outer cyan circle
    drawCircle(
        color = CyanAccent,
        radius = 10.dp.toPx(),
        center = pos
    )
    // Inner white dot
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
        textColor = CyanAccent
    )
}

private fun DrawScope.drawCandidateMarker(pos: Offset, candidate: PickupPoint, isSelected: Boolean) {
    val color = if (isSelected) EmeraldLight else CyanAccent

    // Outer ring
    drawCircle(
        color = color.copy(alpha = if (isSelected) 0.9f else 0.6f),
        radius = if (isSelected) 10.dp.toPx() else 7.dp.toPx(),
        center = pos,
        style = Stroke(width = 2.dp.toPx())
    )
    // Center point
    drawCircle(
        color = color,
        radius = if (isSelected) 5.dp.toPx() else 3.5.dp.toPx(),
        center = pos
    )

    // Distance label
    val label = "${Math.round(candidate.walkingDistanceMeters)}m walk"
    drawMarkerLabel(
        text = label,
        center = Offset(pos.x, pos.y + 16.dp.toPx()),
        bgColor = if (isSelected) EmeraldPrimary else Slate900,
        textColor = if (isSelected) Slate950 else White
    )
}

private fun DrawScope.drawMarkerLabel(
    text: String,
    center: Offset,
    bgColor: Color,
    textColor: Color
) {
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        textSize = 10.sp.toPx()
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        textAlign = android.graphics.Paint.Align.CENTER
    }

    val bounds = android.graphics.Rect()
    paint.getTextBounds(text, 0, text.length, bounds)

    val paddingH = 16f
    val paddingV = 8f
    val rectLeft = center.x - (bounds.width() / 2f) - paddingH
    val rectTop = center.y - (bounds.height() / 2f) - paddingV
    val rectRight = center.x + (bounds.width() / 2f) + paddingH
    val rectBottom = center.y + (bounds.height() / 2f) + paddingV

    // Background pill
    drawRoundRect(
        color = bgColor,
        topLeft = Offset(rectLeft, rectTop),
        size = androidx.compose.ui.geometry.Size(rectRight - rectLeft, rectBottom - rectTop),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
    )

    // Border
    drawRoundRect(
        color = Slate700,
        topLeft = Offset(rectLeft, rectTop),
        size = androidx.compose.ui.geometry.Size(rectRight - rectLeft, rectBottom - rectTop),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
        style = Stroke(width = 1f)
    )

    // Text
    paint.color = textColor.hashCode()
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
        val dLon = (point.longitude - centerLon)
        val dLat = (point.latitude - centerLat)

        val px = canvasCenterX + (dLon * scalePixelsPerDegreeLon * zoom).toFloat() + panX
        val py = canvasCenterY - (dLat * scalePixelsPerDegreeLat * zoom).toFloat() + panY

        return Offset(px, py)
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

    // Target visible area: 60% of viewport width and 45% of viewport height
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
