package com.sushanth.hopshare.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.AddRoad
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sushanth.hopshare.data.location.SearchResultItem
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.ui.components.DottedConnector
import com.sushanth.hopshare.ui.components.DropDot
import com.sushanth.hopshare.ui.components.PickupDot
import com.sushanth.hopshare.ui.components.formatDistance

/**
 * Rapido-style place search: stacked pickup/drop fields joined by a dotted line, quick chips
 * (select on map, current location, saved places) and a flat list of recent and suggested places.
 */
@Composable
fun LocationSelectionScreen(
    currentPickup: LocationPoint,
    currentDestination: LocationPoint,
    isSelectingDestination: Boolean,
    onPickupSelected: (LocationPoint) -> Unit,
    onDestinationSelected: (LocationPoint) -> Unit,
    onSwapLocations: () -> Unit,
    onSelectOnMapClicked: (isDestination: Boolean) -> Unit,
    onUseCurrentLocationClicked: () -> Unit,
    savedHome: LocationPoint?,
    savedWork: LocationPoint?,
    recentLocations: List<LocationPoint>,
    searchResults: List<SearchResultItem>,
    searchQuery: String,
    onQueryChanged: (String) -> Unit,
    onClearRecentHistory: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    isDestinationChosen: Boolean = true,
    onSearchTargetChanged: (isDestination: Boolean) -> Unit = {},
    isLoading: Boolean = false,
    isOffline: Boolean = false,
    /** Picks a search result; Google results need their coordinates fetched first (see RideSearchViewModel). */
    onSearchResultSelected: ((SearchResultItem, isDestination: Boolean) -> Unit)? = null
) {
    var activeTargetIsDest by remember(isSelectingDestination) { mutableStateOf(isSelectingDestination) }
    val pickupFocusRequester = remember { FocusRequester() }
    val destFocusRequester = remember { FocusRequester() }

    LaunchedEffect(activeTargetIsDest) {
        // requestFocus() throws if the field isn't attached yet; focus is a nicety, not worth a crash.
        runCatching { if (activeTargetIsDest) destFocusRequester.requestFocus() else pickupFocusRequester.requestFocus() }
    }

    BackHandler(onBack = onBack)

    val choose: (LocationPoint) -> Unit = { loc ->
        if (activeTargetIsDest) onDestinationSelected(loc) else onPickupSelected(loc)
    }
    val chooseResult: (SearchResultItem) -> Unit = { item ->
        if (onSearchResultSelected != null) onSearchResultSelected(item, activeTargetIsDest) else choose(item.location)
    }
    val switchTarget: (Boolean) -> Unit = { toDest ->
        if (activeTargetIsDest != toDest) {
            activeTargetIsDest = toDest
            onSearchTargetChanged(toDest)
        }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = if (activeTargetIsDest) "Drop" else "Pickup",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Route card: pickup and drop fields
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PickupDot()
                        DottedConnector(height = 30.dp, modifier = Modifier.padding(vertical = 3.dp))
                        DropDot()
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        RouteField(
                            value = if (activeTargetIsDest) currentPickup.name else searchQuery,
                            placeholder = "Search pickup location",
                            isActive = !activeTargetIsDest,
                            focusRequester = pickupFocusRequester,
                            onFocused = { switchTarget(false) },
                            onValueChange = {
                                switchTarget(false)
                                onQueryChanged(it)
                            },
                            onClear = { onQueryChanged("") },
                            onSearchAction = { searchResults.firstOrNull()?.let(chooseResult) }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        RouteField(
                            value = if (activeTargetIsDest) searchQuery else if (isDestinationChosen) currentDestination.name else "",
                            placeholder = "Where are you going?",
                            isActive = activeTargetIsDest,
                            focusRequester = destFocusRequester,
                            onFocused = { switchTarget(true) },
                            onValueChange = {
                                switchTarget(true)
                                onQueryChanged(it)
                            },
                            onClear = { onQueryChanged("") },
                            onSearchAction = { searchResults.firstOrNull()?.let(chooseResult) }
                        )
                    }
                    IconButton(onClick = onSwapLocations, enabled = isDestinationChosen) {
                        Icon(
                            Icons.Default.SwapVert,
                            contentDescription = "Swap pickup and drop",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Thin progress line while online results load (keeps layout steady when idle).
            Box(modifier = Modifier.fillMaxWidth().height(2.dp).padding(horizontal = 24.dp)) {
                if (isLoading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                }
            }

            // Quick chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                item(key = "map") {
                    QuickChip("Select on map", Icons.Default.Map) { onSelectOnMapClicked(activeTargetIsDest) }
                }
                if (!activeTargetIsDest) {
                    item(key = "gps") {
                        QuickChip("Current location", Icons.Default.MyLocation, onClick = onUseCurrentLocationClicked)
                    }
                }
                if (savedHome != null) {
                    item(key = "home") { QuickChip("Home", Icons.Default.Home) { choose(savedHome) } }
                }
                if (savedWork != null) {
                    item(key = "work") { QuickChip("Work", Icons.Default.Work) { choose(savedWork) } }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Pad the end of the list by the keyboard height so the last rows can scroll above it.
            // (imePadding() would also subtract the bottom bar the parent already pads for.)
            val keyboardHeight = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp + keyboardHeight)
            ) {
                if (searchQuery.isBlank()) {
                    // Hide the place already used by the other field (the default drop doesn't count until chosen).
                    val otherName = if (activeTargetIsDest) currentPickup.name else currentDestination.name.takeIf { isDestinationChosen }
                    val recents = recentLocations.filterNot { it.name == otherName }
                    if (recents.isNotEmpty()) {
                        item(key = "header_recent") {
                            SectionHeader("Recent", actionLabel = "Clear", onAction = onClearRecentHistory)
                        }
                        items(recents, key = { "recent_${it.name}" }) { recent ->
                            PlaceRow(
                                title = recent.name,
                                subtitle = recent.address,
                                icon = Icons.Default.History,
                                distance = formatDistance(currentPickup.distanceToMeters(recent)),
                                onClick = { choose(recent) }
                            )
                        }
                    }
                    item(key = "header_popular") { SectionHeader("Popular places") }
                } else {
                    if (isOffline) {
                        item(key = "offline") {
                            Text(
                                text = "Can't reach search right now. Check your connection, or set the spot on the map.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)
                            )
                        }
                    }
                    if (searchResults.isEmpty() && !isLoading) {
                        item(key = "empty") {
                            NotFound(query = searchQuery, onSelectOnMap = { onSelectOnMapClicked(activeTargetIsDest) })
                        }
                    }
                }

                // LazyColumn crashes on duplicate keys, and a source can return the same place twice.
                items(
                    searchResults.distinctBy(::resultKey),
                    key = ::resultKey
                ) { result ->
                    PlaceRow(
                        title = result.location.name,
                        subtitle = result.location.address,
                        icon = categoryIcon(result.categoryLabel),
                        distance = (result.distanceMeters ?: currentPickup.distanceToMeters(result.location))
                            .takeUnless { it.isNaN() }?.let(::formatDistance).orEmpty(),
                        highlight = searchQuery,
                        onClick = { chooseResult(result) }
                    )
                }

                // Rapido-style escape hatch under the results.
                if (searchQuery.isNotBlank() && searchResults.isNotEmpty()) {
                    item(key = "map_footer") {
                        PlaceRow(
                            title = "Can't find it? Set location on map",
                            subtitle = "Drag the map to the exact spot",
                            icon = Icons.Default.Map,
                            distance = "",
                            onClick = { onSelectOnMapClicked(activeTargetIsDest) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteField(
    value: String,
    placeholder: String,
    isActive: Boolean,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    onSearchAction: () -> Unit = {}
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(shape)
            .background(if (isActive) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface)
            .then(
                if (isActive) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, shape) else Modifier
            )
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (isActive) FontWeight.Normal else FontWeight.Medium
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchAction() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { if (it.isFocused) onFocused() }
            )
        }
        if (isActive && value.isNotEmpty()) {
            IconButton(onClick = onClear, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Clear",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }
    }
}

@Composable
private fun QuickChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 14.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
private fun PlaceRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    distance: String,
    onClick: () -> Unit,
    highlight: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(52.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = distance,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = highlightMatches(title, highlight, MaterialTheme.colorScheme.primary),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        modifier = Modifier.padding(start = 78.dp)
    )
}

private fun categoryIcon(categoryLabel: String): ImageVector = when {
    categoryLabel.equals("Bus Stop", ignoreCase = true) -> Icons.Default.DirectionsBus
    categoryLabel.equals("Hospital", ignoreCase = true) -> Icons.Default.LocalHospital
    categoryLabel.equals("Food", ignoreCase = true) -> Icons.Default.Restaurant
    categoryLabel.equals("Park", ignoreCase = true) -> Icons.Default.Park
    categoryLabel.equals("Area", ignoreCase = true) -> Icons.Default.LocationCity
    categoryLabel.equals("Street", ignoreCase = true) -> Icons.Default.AddRoad
    categoryLabel.contains("Metro", ignoreCase = true) -> Icons.Default.Train
    categoryLabel.contains("Railway", ignoreCase = true) -> Icons.Default.Train
    categoryLabel.contains("Airport", ignoreCase = true) -> Icons.Default.Flight
    categoryLabel.contains("Bus", ignoreCase = true) || categoryLabel.contains("Transit", ignoreCase = true) -> Icons.Default.DirectionsBus
    categoryLabel.contains("Tech", ignoreCase = true) || categoryLabel.contains("Commercial", ignoreCase = true) -> Icons.Default.Business
    categoryLabel.contains("Shopping", ignoreCase = true) || categoryLabel.contains("Mall", ignoreCase = true) -> Icons.Default.ShoppingBag
    else -> Icons.Default.LocationOn
}

/** Bold, accent-coloured spans wherever a word of [query] appears in [text] (case-insensitive). */
private fun highlightMatches(text: String, query: String, color: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    query.split(" ").filter { it.length >= 2 }.forEach { word ->
        var start = text.indexOf(word, ignoreCase = true)
        while (start >= 0) {
            addStyle(SpanStyle(fontWeight = FontWeight.Bold, color = color), start, start + word.length)
            start = text.indexOf(word, start + word.length, ignoreCase = true)
        }
    }
}

@Composable
private fun NotFound(query: String, onSelectOnMap: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Default.SearchOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "No places found for \"$query\"",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Check the spelling, try a nearby landmark, or drop a pin on the map.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        OutlinedButton(onClick = onSelectOnMap, shape = RoundedCornerShape(50)) {
            Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Set location on map")
        }
    }
}

private fun resultKey(item: SearchResultItem): String =
    item.placeId?.let { "gplace_$it" }
        ?: "place_${item.location.name}_${item.location.latitude}_${item.location.longitude}"
