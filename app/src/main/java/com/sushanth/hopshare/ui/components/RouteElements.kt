package com.sushanth.hopshare.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirportShuttle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricCar
import androidx.compose.material.icons.filled.ElectricRickshaw
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sushanth.hopshare.domain.model.VehicleCategory
import com.sushanth.hopshare.ui.theme.DropRed
import com.sushanth.hopshare.ui.theme.PickupGreen
import java.util.Locale
import kotlin.math.roundToInt

/** Green ringed dot marking a pickup, as in Rapido's route fields. */
@Composable
fun PickupDot(modifier: Modifier = Modifier, size: Dp = 12.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(PickupGreen.copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.55f)
                .clip(CircleShape)
                .background(PickupGreen)
        )
    }
}

/** Red square-ish dot marking a drop. */
@Composable
fun DropDot(modifier: Modifier = Modifier, size: Dp = 12.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(3.dp))
            .background(DropRed.copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.55f)
                .clip(RoundedCornerShape(2.dp))
                .background(DropRed)
        )
    }
}

/** Vertical dotted line joining the pickup and drop dots. */
@Composable
fun DottedConnector(height: Dp, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.outline
    Canvas(modifier = modifier.size(width = 2.dp, height = height)) {
        drawLine(
            color = color,
            start = Offset(size.width / 2, 0f),
            end = Offset(size.width / 2, size.height),
            strokeWidth = size.width,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
        )
    }
}

fun VehicleCategory.icon(): ImageVector = when (iconKey) {
    "two_wheeler" -> Icons.Default.TwoWheeler
    "electric_rickshaw" -> Icons.Default.ElectricRickshaw
    "local_taxi" -> Icons.Default.LocalTaxi
    "airport_shuttle" -> Icons.Default.AirportShuttle
    "electric_car" -> Icons.Default.ElectricCar
    else -> Icons.Default.DirectionsCar
}

/** "450 m" under a kilometre, "2.4 km" above, "18 km" from 10 km. */
fun formatDistance(meters: Double): String = when {
    meters < 1000 -> "${(meters / 10).roundToInt() * 10} m"
    meters < 10_000 -> String.format(Locale.US, "%.1f km", meters / 1000)
    else -> "${(meters / 1000).roundToInt()} km"
}
