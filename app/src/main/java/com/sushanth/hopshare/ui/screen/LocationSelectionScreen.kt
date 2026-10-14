package com.sushanth.hopshare.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sushanth.hopshare.data.location.SearchResultItem
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.ui.theme.EmeraldPrimary
import com.sushanth.hopshare.ui.theme.MaroonPrimary
import com.sushanth.hopshare.ui.theme.PeachAccent
import com.sushanth.hopshare.ui.theme.RoseAccent

@Composable
fun LocationSelectionScreen(
    currentPickup: LocationPoint,
    currentDestination: LocationPoint,
    isSelectingDestination: Boolean,
    onPickupSelected: (LocationPoint) -> Unit,
    onDestinationSelected: (LocationPoint) -> Unit,
    onSwapLocations: () -> Unit,
    onSelectOnMapClicked: () -> Unit,
    onUseCurrentLocationClicked: () -> Unit,
    savedHome: LocationPoint?,
    savedWork: LocationPoint?,
    recentLocations: List<LocationPoint>,
    searchResults: List<SearchResultItem>,
    searchQuery: String,
    onQueryChanged: (String) -> Unit,
    onClearRecentHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTargetIsDest by remember { mutableStateOf(isSelectingDestination) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header with Back button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (activeTargetIsDest) "Choose Destination" else "Choose Pickup Location",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Top Search Panel (Pickup, Destination, Route Line, Swap)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Vertical route connector
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(RoseAccent))
                        Box(modifier = Modifier.width(2.dp).height(32.dp).background(MaterialTheme.colorScheme.outlineVariant))
                        Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(PeachAccent))
                    }

                    // Text fields
                    Column(modifier = Modifier.weight(1f)) {
                        // Pickup field
                        OutlinedTextField(
                            value = if (!activeTargetIsDest && searchQuery.isNotEmpty()) searchQuery else currentPickup.name,
                            onValueChange = {
                                if (!activeTargetIsDest) onQueryChanged(it)
                            },
                            label = { Text("Pickup", fontSize = 11.sp, color = RoseAccent) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    activeTargetIsDest = false
                                    onQueryChanged("")
                                },
                            singleLine = true,
                            trailingIcon = {
                                if (!activeTargetIsDest && searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onQueryChanged("") }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoseAccent,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Destination field
                        OutlinedTextField(
                            value = if (activeTargetIsDest && searchQuery.isNotEmpty()) searchQuery else currentDestination.name,
                            onValueChange = {
                                if (activeTargetIsDest) onQueryChanged(it)
                            },
                            label = { Text("Destination", fontSize = 11.sp, color = PeachAccent) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    activeTargetIsDest = true
                                    onQueryChanged("")
                                },
                            singleLine = true,
                            trailingIcon = {
                                if (activeTargetIsDest && searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onQueryChanged("") }) {
                                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                                    }
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PeachAccent,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Swap Button
                    IconButton(
                        onClick = onSwapLocations,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Icon(Icons.Default.SwapVert, contentDescription = "Swap Locations", tint = MaroonPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Action Buttons (Current Location & Map Pin Drop)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onUseCurrentLocationClicked() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Current GPS",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectOnMapClicked() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null, tint = RoseAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Choose on Map",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Suggestions, Saved Places, and Recent History
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                // If query is empty, show Saved Home/Work and Recents
                if (searchQuery.isBlank()) {
                    if (savedHome != null || savedWork != null) {
                        item {
                            Text(
                                text = "SAVED PLACES",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = RoseAccent,
                                    letterSpacing = 1.sp
                                ),
                                modifier = Modifier.padding(vertical = 6.dp)
                            )
                        }

                        if (savedHome != null) {
                            item {
                                LocationRowItem(
                                    title = "Home",
                                    subtitle = savedHome.address,
                                    icon = Icons.Default.Home,
                                    onClick = {
                                        if (activeTargetIsDest) onDestinationSelected(savedHome)
                                        else onPickupSelected(savedHome)
                                    }
                                )
                            }
                        }

                        if (savedWork != null) {
                            item {
                                LocationRowItem(
                                    title = "Work",
                                    subtitle = savedWork.address,
                                    icon = Icons.Default.Work,
                                    onClick = {
                                        if (activeTargetIsDest) onDestinationSelected(savedWork)
                                        else onPickupSelected(savedWork)
                                    }
                                )
                            }
                        }
                    }

                    if (recentLocations.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 14.dp, bottom = 4.dp),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "RECENT SEARCHES",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        letterSpacing = 1.sp
                                    )
                                )

                                TextButton(onClick = onClearRecentHistory) {
                                    Text("Clear History", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        items(recentLocations) { recent ->
                            LocationRowItem(
                                title = recent.name,
                                subtitle = recent.address,
                                icon = Icons.Default.History,
                                onClick = {
                                    if (activeTargetIsDest) onDestinationSelected(recent)
                                    else onPickupSelected(recent)
                                }
                            )
                        }
                    }

                    item {
                        Text(
                            text = "POPULAR TRANSIT HUBS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary,
                                letterSpacing = 1.sp
                            ),
                            modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)
                        )
                    }

                    items(searchResults) { hub ->
                        LocationRowItem(
                            title = hub.location.name,
                            subtitle = hub.location.address,
                            badge = hub.categoryLabel,
                            icon = Icons.Default.LocationOn,
                            onClick = {
                                if (activeTargetIsDest) onDestinationSelected(hub.location)
                                else onPickupSelected(hub.location)
                            }
                        )
                    }
                } else {
                    // Filtered Search Results
                    item {
                        Text(
                            text = "MATCHING RESULTS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = RoseAccent,
                                letterSpacing = 1.sp
                            ),
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }

                    items(searchResults) { result ->
                        LocationRowItem(
                            title = result.location.name,
                            subtitle = result.location.address,
                            badge = if (!result.isVerifiedPlace) "Unverified Coordinates" else null,
                            icon = Icons.Default.LocationOn,
                            onClick = {
                                if (activeTargetIsDest) onDestinationSelected(result.location)
                                else onPickupSelected(result.location)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LocationRowItem(
    title: String,
    subtitle: String,
    badge: String? = null,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaroonPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (badge != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), thickness = 0.5.dp)
}
