package com.sushanth.hopshare.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.ui.theme.DropRed
import com.sushanth.hopshare.ui.theme.PickupGreen

private val PIN_SIZE = 48.dp

/**
 * Rapido-style "Select on map": the pin stays fixed at the map centre while the user pans the map
 * underneath; the card below shows the place under the pin and confirms it.
 */
@Composable
fun InteractivePinDropOverlay(
    isDestination: Boolean,
    selectedLocation: LocationPoint?,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pinColor = if (isDestination) DropRed else PickupGreen
    BackHandler(onBack = onCancel)

    // Each time the map settles on a new spot the pin hops up and drops back, so the user sees it "land".
    val hop = remember { Animatable(0f) }
    LaunchedEffect(selectedLocation?.latitude, selectedLocation?.longitude) {
        hop.snapTo(-14f)
        hop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Back button and hint
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 4.dp) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.inverseSurface, shadowElevation = 4.dp) {
                Text(
                    text = "Move the map to place the pin",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        // Centre pin: its tip sits exactly on the map centre, with a small shadow dot beneath.
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(6.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.35f))
        )
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = pinColor,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -PIN_SIZE / 2 + 4.dp + hop.value.dp)
                .size(PIN_SIZE)
        )

        // Confirmation card
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = if (isDestination) "Select drop location" else "Select pickup location",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isDestination) DropDot(size = 14.dp) else PickupDot(size = 14.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedLocation?.name ?: "Locating…",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!selectedLocation?.address.isNullOrBlank()) {
                            Text(
                                text = selectedLocation!!.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onConfirm,
                    enabled = selectedLocation != null,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(
                        text = if (isDestination) "Confirm Drop" else "Confirm Pickup",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
