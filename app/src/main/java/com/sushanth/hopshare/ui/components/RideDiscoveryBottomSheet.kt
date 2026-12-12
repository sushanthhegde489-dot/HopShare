package com.sushanth.hopshare.ui.components

import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.sushanth.hopshare.ui.theme.walkText
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sushanth.hopshare.data.local.RidePreferenceMode
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import com.sushanth.hopshare.ui.theme.CyanAccent
import com.sushanth.hopshare.ui.theme.RoseAlert
import com.sushanth.hopshare.ui.viewmodel.SearchUiState
import kotlin.math.roundToLong

enum class BottomSheetState {
    /** Home: "Where are you going?" and recent places. */
    COLLAPSED,
    /** Ride preferences: group size / vehicle, walking radius, pickup spots. */
    EXPANDED,
    /** Ride list for the chosen route. */
    RESULTS
}

private val WALKING_RADIUS_OPTIONS = listOf(
    0.0 to "Curb",
    150.0 to "150 m",
    300.0 to "300 m",
    500.0 to "500 m",
    800.0 to "800 m"
)

private const val HOME_RECENT_LIMIT = 3

private enum class RideSort(val label: String) { CHEAPEST("Cheapest"), FASTEST("Fastest") }

/**
 * Rides to show. With "Any pickup" each app + vehicle appears once, at its cheapest pickup, so the
 * list reads like Rapido's instead of repeating the same ride for every walking spot.
 */
private fun SearchUiState.Success.displayRides(sort: RideSort): List<RideOption> {
    val comparator = when (sort) {
        RideSort.CHEAPEST -> compareBy<RideOption>({ it.totalFare }, { it.estimatedWaitMinutes + it.pickupPoint.estimatedWalkingMinutes })
        RideSort.FASTEST -> compareBy<RideOption>({ it.estimatedWaitMinutes + it.pickupPoint.estimatedWalkingMinutes }, { it.totalFare })
    }
    // Pick each app + vehicle's representative with the active sort, so "Fastest" keeps the no-walk pickup.
    val base = if (selectedPickupId == null) {
        filteredRides.groupBy { it.provider to it.vehicleCategory }.values.map { group -> group.minWith(comparator) }
    } else {
        filteredRides
    }
    return base.sortedWith(comparator)
}

/**
 * Rapido-style bottom sheet: home search entry, ride preferences, and the ride list with a sticky Book button.
 */
@Composable
fun RideDiscoveryBottomSheet(
    sheetState: BottomSheetState,
    uiState: SearchUiState,
    origin: LocationPoint,
    destination: LocationPoint,
    passengers: Int,
    walkingRadiusMeters: Double,
    candidatePickups: List<PickupPoint>,
    selectedCandidateId: String?,
    onSheetStateChange: (BottomSheetState) -> Unit,
    onPassengersChange: (Int) -> Unit,
    onWalkingRadiusChange: (Double) -> Unit,
    onCandidateSelected: (String) -> Unit,
    onCategoryFilterSelected: (VehicleCategory?) -> Unit,
    onCompareClicked: () -> Unit,
    onBookClick: (RideOption) -> Unit,
    modifier: Modifier = Modifier,
    primaryMode: RidePreferenceMode = RidePreferenceMode.PASSENGER_COUNT,
    selectedCategory: VehicleCategory? = null,
    onPrimaryModeChange: (RidePreferenceMode) -> Unit = {},
    onSelectedCategoryChange: (VehicleCategory?) -> Unit = {},
    isDestinationChosen: Boolean = true,
    recentLocations: List<LocationPoint> = emptyList(),
    onWhereToClick: () -> Unit = {},
    onRecentSelected: (LocationPoint) -> Unit = {}
) {
    var dragAccumulator by remember { mutableFloatStateOf(0f) }
    val dragThresholdPx = with(LocalDensity.current) { 24.dp.toPx() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .draggable(
                orientation = Orientation.Vertical,
                onDragStarted = { dragAccumulator = 0f },
                onDragStopped = { dragAccumulator = 0f },
                state = rememberDraggableState { delta ->
                    // Only count movement towards a state change; dragging the "wrong" way must not bank distance.
                    dragAccumulator = when (sheetState) {
                        BottomSheetState.COLLAPSED -> (dragAccumulator + delta).coerceAtMost(0f)
                        BottomSheetState.EXPANDED -> (dragAccumulator + delta).coerceAtLeast(0f)
                        else -> 0f
                    }
                    if (dragAccumulator < -dragThresholdPx && sheetState == BottomSheetState.COLLAPSED) {
                        onSheetStateChange(BottomSheetState.EXPANDED)
                        dragAccumulator = 0f
                    } else if (dragAccumulator > dragThresholdPx && sheetState == BottomSheetState.EXPANDED) {
                        onSheetStateChange(BottomSheetState.COLLAPSED)
                        dragAccumulator = 0f
                    }
                }
            ),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp)
        ) {
            // The visible pill is 4 dp tall; the tap area around it is a comfortable 64 x 24 dp.
            val expanded = sheetState == BottomSheetState.EXPANDED
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 64.dp, height = 24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (expanded) "Collapse" else "Show ride preferences"
                    ) {
                        onSheetStateChange(if (expanded) BottomSheetState.COLLAPSED else BottomSheetState.EXPANDED)
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            when (sheetState) {
                BottomSheetState.COLLAPSED -> HomeSheetContent(
                    origin = origin,
                    passengers = passengers,
                    primaryMode = primaryMode,
                    selectedCategory = selectedCategory,
                    walkingRadiusMeters = walkingRadiusMeters,
                    recentLocations = recentLocations,
                    onWhereToClick = onWhereToClick,
                    onRecentSelected = onRecentSelected,
                    onPreferencesClick = { onSheetStateChange(BottomSheetState.EXPANDED) }
                )

                BottomSheetState.EXPANDED -> PreferencesSheetContent(
                    passengers = passengers,
                    primaryMode = primaryMode,
                    selectedCategory = selectedCategory,
                    walkingRadiusMeters = walkingRadiusMeters,
                    candidatePickups = candidatePickups,
                    selectedCandidateId = selectedCandidateId,
                    isLoading = uiState is SearchUiState.Loading,
                    isDestinationChosen = isDestinationChosen,
                    destinationName = destination.name,
                    onCollapseClicked = { onSheetStateChange(BottomSheetState.COLLAPSED) },
                    onPassengersChange = onPassengersChange,
                    onPrimaryModeChange = onPrimaryModeChange,
                    onSelectedCategoryChange = onSelectedCategoryChange,
                    onWalkingRadiusChange = onWalkingRadiusChange,
                    onCandidateSelected = onCandidateSelected,
                    onCompareClicked = onCompareClicked,
                    onWhereToClick = onWhereToClick
                )

                BottomSheetState.RESULTS -> RideListSheetContent(
                    uiState = uiState,
                    passengers = passengers,
                    onPreferencesClick = { onSheetStateChange(BottomSheetState.EXPANDED) },
                    onRefreshClicked = onCompareClicked,
                    onCandidateSelected = onCandidateSelected,
                    onCategoryFilterSelected = onCategoryFilterSelected,
                    onBookClick = onBookClick
                )
            }
        }
    }
}

// ---------------- HOME ----------------

@Composable
private fun HomeSheetContent(
    origin: LocationPoint,
    passengers: Int,
    primaryMode: RidePreferenceMode,
    selectedCategory: VehicleCategory?,
    walkingRadiusMeters: Double,
    recentLocations: List<LocationPoint>,
    onWhereToClick: () -> Unit,
    onRecentSelected: (LocationPoint) -> Unit,
    onPreferencesClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onWhereToClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Where are you going?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    val recents = recentLocations.filterNot { it.name == origin.name }.take(HOME_RECENT_LIMIT)
    if (recents.isNotEmpty()) {
        Spacer(modifier = Modifier.height(6.dp))
        recents.forEachIndexed { index, place ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onRecentSelected(place) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = place.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (index < recents.lastIndex) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(start = 48.dp)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Current ride preferences; tap to change.
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PreferenceChip(
            icon = Icons.Default.Person,
            label = if (primaryMode == RidePreferenceMode.PASSENGER_COUNT) {
                "$passengers ${if (passengers == 1) "rider" else "riders"}"
            } else {
                selectedCategory?.displayName ?: "Any vehicle"
            },
            onClick = onPreferencesClick
        )
        PreferenceChip(
            icon = Icons.AutoMirrored.Filled.DirectionsWalk,
            label = if (walkingRadiusMeters <= 0.0) "No walking" else "Walk up to ${walkingRadiusMeters.roundToLong()} m",
            onClick = onPreferencesClick
        )
    }
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
private fun PreferenceChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

// ---------------- PREFERENCES ----------------

@Composable
private fun PreferencesSheetContent(
    passengers: Int,
    primaryMode: RidePreferenceMode,
    selectedCategory: VehicleCategory?,
    walkingRadiusMeters: Double,
    candidatePickups: List<PickupPoint>,
    selectedCandidateId: String?,
    isLoading: Boolean,
    isDestinationChosen: Boolean,
    destinationName: String,
    onCollapseClicked: () -> Unit,
    onPassengersChange: (Int) -> Unit,
    onPrimaryModeChange: (RidePreferenceMode) -> Unit,
    onSelectedCategoryChange: (VehicleCategory?) -> Unit,
    onWalkingRadiusChange: (Double) -> Unit,
    onCandidateSelected: (String) -> Unit,
    onCompareClicked: () -> Unit,
    onWhereToClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 480.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ride preferences",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Group size, vehicle and how far you'll walk to save",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onCollapseClicked) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Collapse", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        PrimaryRidePreferenceSelector(
            primaryMode = primaryMode,
            onModeChanged = onPrimaryModeChange,
            passengerCount = passengers,
            onPassengerCountChanged = onPassengersChange,
            selectedCategory = selectedCategory,
            onCategoryChanged = onSelectedCategoryChange
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Walk to a cheaper pickup",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (walkingRadiusMeters <= 0.0) "Off" else "${walkingRadiusMeters.roundToLong()} m",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.walkText
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WALKING_RADIUS_OPTIONS.forEach { (radius, label) ->
                val isSelected = walkingRadiusMeters == radius
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onWalkingRadiusChange(radius) }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 9.dp)
                    )
                }
            }
        }

        if (candidatePickups.size > 1) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Pickup spots nearby",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(candidatePickups, key = { it.id }) { candidate ->
                    val isSelected = candidate.id == selectedCandidateId ||
                            (selectedCandidateId == null && candidate.isOriginalPickup)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.clickable { onCandidateSelected(candidate.id) }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(
                                text = if (candidate.isOriginalPickup) "Your pickup" else candidate.landmarkName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "${candidate.formattedWalkingDistance} · ${candidate.formattedWalkingTime}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = if (isDestinationChosen) onCompareClicked else onWhereToClick,
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = if (isDestinationChosen) "See rides to $destinationName" else "Choose drop location",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ---------------- RIDE LIST ----------------

@Composable
private fun RideListSheetContent(
    uiState: SearchUiState,
    passengers: Int,
    onPreferencesClick: () -> Unit,
    onRefreshClicked: () -> Unit,
    onCandidateSelected: (String) -> Unit,
    onCategoryFilterSelected: (VehicleCategory?) -> Unit,
    onBookClick: (RideOption) -> Unit
) {
    var sort by rememberSaveable { mutableStateOf(RideSort.CHEAPEST) }
    val haptics = LocalHapticFeedback.current
    val success = uiState as? SearchUiState.Success
    val rides = remember(success, sort) { success?.displayRides(sort).orEmpty() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 540.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Choose a ride",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = buildString {
                        if (success != null) append("${rides.size} rides · ")
                        append("6 apps compared · $passengers ${if (passengers == 1) "rider" else "riders"}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onPreferencesClick) {
                Icon(Icons.Default.Tune, contentDescription = "Ride preferences", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onRefreshClicked) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh fares", tint = MaterialTheme.colorScheme.primary)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (uiState) {
            is SearchUiState.Loading -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Checking Uber, Ola, Rapido, Namma Yatri, BluSmart & Shoffr…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                repeat(4) { RideRowSkeleton() }
            }

            is SearchUiState.Error -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = RoseAlert, modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = uiState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onRefreshClicked) { Text("Try again") }
            }

            is SearchUiState.Idle -> Text(
                text = "Pick a drop location to see rides",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp)
            )

            is SearchUiState.Success -> {
                val result = uiState.result
                val categories = remember(result.allEligibleRides) {
                    result.allEligibleRides.map { it.vehicleCategory }.distinct()
                }
                var selectedRideId by remember(result) { mutableStateOf(result.recommendedRide?.id) }
                // Switching pickup filters changes ride ids; keep the same app + vehicle selected when possible.
                // Plain holder, not state: remembering the last pick must not trigger recomposition.
                val lastSelectedHolder = remember(result) { arrayOfNulls<RideOption>(1) }
                val selectedRide = rides.firstOrNull { it.id == selectedRideId }
                    ?: lastSelectedHolder[0]?.let { prev -> rides.firstOrNull { it.provider == prev.provider && it.vehicleCategory == prev.vehicleCategory } }
                    ?: rides.firstOrNull()
                SideEffect { if (selectedRide != null) lastSelectedHolder[0] = selectedRide }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "category_filter") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(RideSort.entries, key = { "sort_${it.name}" }) { mode ->
                                FilterTabPill(
                                    label = mode.label,
                                    isSelected = sort == mode,
                                    onClick = { sort = mode }
                                )
                            }
                            item(key = "sort_divider") {
                                Box(
                                    modifier = Modifier
                                        .padding(vertical = 6.dp)
                                        .width(1.dp)
                                        .height(20.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant)
                                )
                            }
                            item(key = "all_categories") {
                                FilterTabPill(
                                    label = "All",
                                    isSelected = uiState.selectedCategory == null,
                                    onClick = { onCategoryFilterSelected(null) }
                                )
                            }
                            items(categories, key = { it.name }) { category ->
                                FilterTabPill(
                                    label = category.displayName,
                                    isSelected = uiState.selectedCategory == category,
                                    onClick = { onCategoryFilterSelected(category) }
                                )
                            }
                        }
                    }

                    if (result.candidatePickups.size > 1) {
                        item(key = "pickup_filter") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item(key = "all_pickups") {
                                    FilterTabPill(
                                        label = "Any pickup",
                                        isSelected = uiState.selectedPickupId == null,
                                        onClick = { onCandidateSelected("") }
                                    )
                                }
                                items(result.candidatePickups, key = { it.id }) { pickup ->
                                    FilterTabPill(
                                        label = if (pickup.isOriginalPickup) "Your pickup" else "Walk ${pickup.walkingDistanceMeters.roundToLong()} m",
                                        isSelected = uiState.selectedPickupId == pickup.id,
                                        onClick = { onCandidateSelected(pickup.id) }
                                    )
                                }
                            }
                        }
                    }

                    if (rides.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                text = "No rides match these filters. Try \"All\" or \"Any pickup\".",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    } else {
                        items(rides, key = { it.id }) { ride ->
                            RideOptionCard(
                                rideOption = ride,
                                onBookClick = {
                                    if (selectedRideId != it.id) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedRideId = it.id
                                },
                                isSelected = ride.id == selectedRide?.id,
                                isBest = ride.id == result.recommendedRide?.id
                            )
                        }
                    }

                    item(key = "estimate_note") {
                        Text(
                            text = "Fares are estimates from public tariffs. You'll confirm the final price in the provider's app. " +
                                    "HopShare is independent and not affiliated with any ride provider.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (selectedRide != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onBookClick(selectedRide)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Text(
                            text = "Book ${selectedRide.vehicleCategory.displayName} on ${selectedRide.provider.displayName}",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = selectedRide.fare.formattedTotal,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

/** Placeholder ride row with a soft pulse while fares load. */
@Composable
private fun RideRowSkeleton() {
    val pulse by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "skeletonAlpha"
    )
    val block = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = pulse)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(48.dp).background(block, RoundedCornerShape(14.dp)))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(modifier = Modifier.width(120.dp).height(14.dp).background(block, RoundedCornerShape(4.dp)))
            Box(modifier = Modifier.width(180.dp).height(10.dp).background(block, RoundedCornerShape(4.dp)))
        }
        Box(modifier = Modifier.width(48.dp).height(18.dp).background(block, RoundedCornerShape(4.dp)))
    }
}
