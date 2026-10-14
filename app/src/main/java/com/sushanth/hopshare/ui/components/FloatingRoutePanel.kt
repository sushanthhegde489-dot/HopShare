package com.sushanth.hopshare.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.ui.theme.CyanAccent
import com.sushanth.hopshare.ui.theme.EmeraldLight
import com.sushanth.hopshare.ui.theme.EmeraldPrimary
import com.sushanth.hopshare.ui.theme.Slate200
import com.sushanth.hopshare.ui.theme.Slate400
import com.sushanth.hopshare.ui.theme.Slate700
import com.sushanth.hopshare.ui.theme.Slate800
import com.sushanth.hopshare.ui.theme.Slate900
import com.sushanth.hopshare.ui.theme.Slate950
import com.sushanth.hopshare.ui.theme.White

/**
 * Uber/Rapido-inspired floating route selection panel with real editable inputs,
 * manual pickup indicator, transit hub shortcuts, and location swap action.
 */
@Composable
fun FloatingRoutePanel(
    origin: LocationPoint,
    destination: LocationPoint,
    isManualPickup: Boolean,
    isGpsActive: Boolean,
    popularHubs: List<LocationPoint>,
    onOriginSelected: (LocationPoint) -> Unit,
    onDestinationSelected: (LocationPoint) -> Unit,
    onSwapClicked: () -> Unit,
    onGpsClicked: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSearch: ((isForDestination: Boolean) -> Unit)? = null
) {
    var editingTarget by remember { mutableStateOf<EditingTarget?>(null) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Slate900.copy(alpha = 0.95f)),
        border = BorderStroke(1.dp, Slate700)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            // Origin Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Pickup Location",
                    tint = EmeraldLight,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            if (onOpenSearch != null) {
                                onOpenSearch(false)
                            } else {
                                editingTarget = EditingTarget.ORIGIN
                            }
                        }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "PICKUP",
                            color = Slate400,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isManualPickup) Slate800 else EmeraldPrimary.copy(alpha = 0.2f),
                            border = BorderStroke(
                                1.dp,
                                if (isManualPickup) Slate700 else EmeraldLight.copy(alpha = 0.6f)
                            )
                        ) {
                            Text(
                                text = if (isManualPickup) "MANUAL" else if (isGpsActive) "GPS LIVE" else "PRESET",
                                color = if (isManualPickup) Slate400 else EmeraldLight,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = origin.name,
                        color = White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onGpsClicked,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Use Live GPS Location",
                        tint = if (isGpsActive) EmeraldLight else Slate400,
                        modifier = Modifier.size(16.dp)
                    )
                }

                IconButton(
                    onClick = {
                        if (onOpenSearch != null) {
                            onOpenSearch(false)
                        } else {
                            editingTarget = EditingTarget.ORIGIN
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Pickup",
                        tint = Slate400,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // Visual Connector + Swap Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Vertical dotted connector
                Column(
                    modifier = Modifier.width(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(modifier = Modifier.size(2.dp).background(Slate700, CircleShape))
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(modifier = Modifier.size(2.dp).background(Slate700, CircleShape))
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.dp)
                        .background(Slate800)
                )

                IconButton(
                    onClick = onSwapClicked,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = "Swap Pickup and Destination",
                        tint = CyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Destination Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = "Destination",
                    tint = CyanAccent,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            if (onOpenSearch != null) {
                                onOpenSearch(true)
                            } else {
                                editingTarget = EditingTarget.DESTINATION
                            }
                        }
                ) {
                    Text(
                        text = "DESTINATION",
                        color = Slate400,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = destination.name,
                        color = White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = {
                        if (onOpenSearch != null) {
                            onOpenSearch(true)
                        } else {
                            editingTarget = EditingTarget.DESTINATION
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Destination",
                        tint = Slate400,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            // Quick Hubs Strip
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(popularHubs) { hub ->
                    val isOrigin = hub.name == origin.name
                    val isDest = hub.name == destination.name
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isOrigin) EmeraldPrimary.copy(alpha = 0.15f)
                        else if (isDest) CyanAccent.copy(alpha = 0.15f)
                        else Slate800,
                        border = BorderStroke(
                            1.dp,
                            if (isOrigin) EmeraldLight
                            else if (isDest) CyanAccent
                            else Slate700
                        ),
                        modifier = Modifier.clickable {
                            if (!isOrigin) {
                                onDestinationSelected(hub)
                            }
                        }
                    ) {
                        Text(
                            text = hub.name.substringBefore("(").trim(),
                            color = if (isOrigin || isDest) White else Slate200,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    // Modal Dialog for typing custom address or picking landmark
    if (editingTarget != null) {
        val target = editingTarget!!
        val isEditingOrigin = target == EditingTarget.ORIGIN
        var inputName by remember {
            mutableStateOf(if (isEditingOrigin) origin.name else destination.name)
        }

        AlertDialog(
            onDismissRequest = { editingTarget = null },
            title = {
                Text(
                    text = if (isEditingOrigin) "Edit Pickup Location" else "Edit Destination",
                    color = White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = if (isEditingOrigin)
                            "Enter custom street name or select a popular transit hub."
                        else
                            "Enter destination landmark or select a transit hub.",
                        color = Slate400,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text(text = "E.g. Indiranagar 100ft Rd", color = Slate400) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (isEditingOrigin) EmeraldLight else CyanAccent,
                            unfocusedBorderColor = Slate700,
                            focusedTextColor = White,
                            unfocusedTextColor = White,
                            cursorColor = EmeraldLight
                        )
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "POPULAR HUBS",
                        color = Slate400,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(popularHubs) { hub ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Slate800,
                                border = BorderStroke(1.dp, Slate700),
                                modifier = Modifier.clickable {
                                    if (isEditingOrigin) {
                                        onOriginSelected(hub)
                                    } else {
                                        onDestinationSelected(hub)
                                    }
                                    editingTarget = null
                                }
                            ) {
                                Text(
                                    text = hub.name.substringBefore("(").trim(),
                                    color = Slate200,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = inputName.trim()
                        if (trimmed.isNotBlank()) {
                            // Find matching hub coordinates or retain reference coordinates with updated label
                            val matchingHub = popularHubs.firstOrNull { it.name.contains(trimmed, ignoreCase = true) }
                            val basePoint = if (isEditingOrigin) origin else destination
                            val updatedLocation = matchingHub ?: basePoint.copy(
                                name = trimmed,
                                address = "Custom manual selection: $trimmed"
                            )

                            if (isEditingOrigin) {
                                onOriginSelected(updatedLocation)
                            } else {
                                onDestinationSelected(updatedLocation)
                            }
                        }
                        editingTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isEditingOrigin) EmeraldPrimary else CyanAccent,
                        contentColor = Slate950
                    )
                ) {
                    Text(text = "Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTarget = null }) {
                    Text(text = "Cancel", color = Slate400)
                }
            },
            containerColor = Slate900
        )
    }
}

private enum class EditingTarget {
    ORIGIN,
    DESTINATION
}
