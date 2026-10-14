package com.sushanth.hopshare.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import com.sushanth.hopshare.ui.theme.CyanAccent
import com.sushanth.hopshare.ui.theme.EmeraldLight
import com.sushanth.hopshare.ui.theme.EmeraldPrimary
import com.sushanth.hopshare.ui.theme.RoseAlert
import com.sushanth.hopshare.ui.theme.Slate200
import com.sushanth.hopshare.ui.theme.Slate400
import com.sushanth.hopshare.ui.theme.Slate700
import com.sushanth.hopshare.ui.theme.Slate800
import com.sushanth.hopshare.ui.theme.Slate900
import com.sushanth.hopshare.ui.theme.Slate950
import com.sushanth.hopshare.data.local.RidePreferenceMode
import com.sushanth.hopshare.ui.theme.White
import com.sushanth.hopshare.ui.viewmodel.SearchUiState

enum class BottomSheetState {
    COLLAPSED,
    EXPANDED,
    RESULTS
}

/**
 * Uber/Rapido-inspired draggable bottom sheet featuring collapsed preview,
 * expanded passenger/walking configuration, and integrated map-first results.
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
    onSelectedCategoryChange: (VehicleCategory?) -> Unit = {}
) {
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    dragAccumulator += delta
                    if (dragAccumulator < -40f && sheetState == BottomSheetState.COLLAPSED) {
                        onSheetStateChange(BottomSheetState.EXPANDED)
                        dragAccumulator = 0f
                    } else if (dragAccumulator > 40f && sheetState == BottomSheetState.EXPANDED) {
                        onSheetStateChange(BottomSheetState.COLLAPSED)
                        dragAccumulator = 0f
                    }
                }
            ),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Slate900,
        tonalElevation = 16.dp,
        border = BorderStroke(1.dp, Slate700)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Drag Handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(42.dp)
                    .height(4.dp)
                    .background(Slate700, CircleShape)
                    .clickable {
                        when (sheetState) {
                            BottomSheetState.COLLAPSED -> onSheetStateChange(BottomSheetState.EXPANDED)
                            BottomSheetState.EXPANDED -> onSheetStateChange(BottomSheetState.COLLAPSED)
                            BottomSheetState.RESULTS -> onSheetStateChange(BottomSheetState.EXPANDED)
                        }
                    }
            )

            Spacer(modifier = Modifier.height(10.dp))

            when (sheetState) {
                BottomSheetState.COLLAPSED -> {
                    CollapsedSheetContent(
                        passengers = passengers,
                        primaryMode = primaryMode,
                        selectedCategory = selectedCategory,
                        walkingRadiusMeters = walkingRadiusMeters,
                        isLoading = uiState is SearchUiState.Loading,
                        onExpandClicked = { onSheetStateChange(BottomSheetState.EXPANDED) },
                        onCompareClicked = onCompareClicked
                    )
                }

                BottomSheetState.EXPANDED -> {
                    ExpandedSheetContent(
                        origin = origin,
                        destination = destination,
                        passengers = passengers,
                        primaryMode = primaryMode,
                        selectedCategory = selectedCategory,
                        walkingRadiusMeters = walkingRadiusMeters,
                        candidatePickups = candidatePickups,
                        selectedCandidateId = selectedCandidateId,
                        isLoading = uiState is SearchUiState.Loading,
                        onCollapseClicked = { onSheetStateChange(BottomSheetState.COLLAPSED) },
                        onPassengersChange = onPassengersChange,
                        onPrimaryModeChange = onPrimaryModeChange,
                        onSelectedCategoryChange = onSelectedCategoryChange,
                        onWalkingRadiusChange = onWalkingRadiusChange,
                        onCandidateSelected = onCandidateSelected,
                        onCompareClicked = onCompareClicked
                    )
                }

                BottomSheetState.RESULTS -> {
                    ResultsSheetContent(
                        uiState = uiState,
                        origin = origin,
                        destination = destination,
                        passengers = passengers,
                        selectedCandidateId = selectedCandidateId,
                        onBackToSearch = { onSheetStateChange(BottomSheetState.EXPANDED) },
                        onRefreshClicked = onCompareClicked,
                        onCandidateSelected = onCandidateSelected,
                        onCategoryFilterSelected = onCategoryFilterSelected,
                        onBookClick = onBookClick
                    )
                }
            }
        }
    }
}

// ---------------- COLLAPSED CONTENT ----------------

@Composable
private fun CollapsedSheetContent(
    passengers: Int,
    primaryMode: RidePreferenceMode,
    selectedCategory: VehicleCategory?,
    walkingRadiusMeters: Double,
    isLoading: Boolean,
    onExpandClicked: () -> Unit,
    onCompareClicked: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable { onExpandClicked() }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Find your best ride",
                    color = White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Expand controls",
                    tint = Slate400,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Slate800
                ) {
                    val label = if (primaryMode == RidePreferenceMode.PASSENGER_COUNT) {
                        "$passengers ${if (passengers == 1) "Passenger" else "Passengers"}"
                    } else {
                        selectedCategory?.displayName ?: "All Vehicles"
                    }
                    Text(
                        text = label,
                        color = Slate200,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Slate800
                ) {
                    Text(
                        text = "${Math.round(walkingRadiusMeters)}m walk radius",
                        color = CyanAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Button(
            onClick = onCompareClicked,
            enabled = !isLoading,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Slate950
            ),
            modifier = Modifier.height(46.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = Slate950,
                    strokeWidth = 2.dp
                )
            } else {
                Text(text = "Compare", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ---------------- EXPANDED CONTENT ----------------

@Composable
private fun ExpandedSheetContent(
    origin: LocationPoint,
    destination: LocationPoint,
    passengers: Int,
    primaryMode: RidePreferenceMode,
    selectedCategory: VehicleCategory?,
    walkingRadiusMeters: Double,
    candidatePickups: List<PickupPoint>,
    selectedCandidateId: String?,
    isLoading: Boolean,
    onCollapseClicked: () -> Unit,
    onPassengersChange: (Int) -> Unit,
    onPrimaryModeChange: (RidePreferenceMode) -> Unit,
    onSelectedCategoryChange: (VehicleCategory?) -> Unit,
    onWalkingRadiusChange: (Double) -> Unit,
    onCandidateSelected: (String) -> Unit,
    onCompareClicked: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 480.dp)
            .verticalScroll(scrollState)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Ride Preferences",
                    color = White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Configure group capacity and vehicle preference",
                    color = Slate400,
                    fontSize = 12.sp
                )
            }

            IconButton(onClick = onCollapseClicked) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Collapse sheet",
                    tint = Slate400
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 1. Primary Ride Preference Selector (Mutually Exclusive: Group Size vs Ride Type)
        PrimaryRidePreferenceSelector(
            primaryMode = primaryMode,
            onModeChanged = onPrimaryModeChange,
            passengerCount = passengers,
            onPassengerCountChanged = onPassengersChange,
            selectedCategory = selectedCategory,
            onCategoryChanged = onSelectedCategoryChange
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Walking Radius Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MAX ACCEPTABLE WALKING DISTANCE",
                color = Slate400,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Text(
                text = "${Math.round(walkingRadiusMeters)}m",
                color = CyanAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val radiusOptions = listOf(
                Pair(0.0, "0m Curb"),
                Pair(150.0, "150m"),
                Pair(300.0, "300m"),
                Pair(500.0, "500m"),
                Pair(800.0, "800m")
            )
            radiusOptions.forEach { (radius, label) ->
                val isSelected = walkingRadiusMeters == radius
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) CyanAccent else Slate800,
                    border = BorderStroke(1.dp, if (isSelected) CyanAccent else Slate700),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onWalkingRadiusChange(radius) }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) Slate950 else White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // 3. Nearby Candidate Pickup Points Discovery Strip
        if (candidatePickups.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "NEARBY PICKUP CANDIDATES (${candidatePickups.size})",
                color = Slate400,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(candidatePickups) { candidate ->
                    val isSelected = candidate.id == selectedCandidateId || (selectedCandidateId == null && candidate.isOriginalPickup)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) EmeraldPrimary.copy(alpha = 0.15f) else Slate800,
                        border = BorderStroke(1.dp, if (isSelected) EmeraldLight else Slate700),
                        modifier = Modifier.clickable { onCandidateSelected(candidate.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (candidate.isOriginalPickup) "Original Curb" else candidate.landmarkName,
                                color = if (isSelected) EmeraldLight else White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = "${candidate.formattedWalkingDistance} • ${candidate.formattedWalkingTime}",
                                color = Slate400,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Compare CTA
        Button(
            onClick = onCompareClicked,
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Slate950
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Slate950,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Scanning 6 Providers...", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            } else {
                Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = "Compare Rides & Discover Savings", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ---------------- RESULTS CONTENT (Map Preserved Underneath) ----------------

@Composable
private fun ResultsSheetContent(
    uiState: SearchUiState,
    origin: LocationPoint,
    destination: LocationPoint,
    passengers: Int,
    selectedCandidateId: String?,
    onBackToSearch: () -> Unit,
    onRefreshClicked: () -> Unit,
    onCandidateSelected: (String) -> Unit,
    onCategoryFilterSelected: (VehicleCategory?) -> Unit,
    onBookClick: (RideOption) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 520.dp)
    ) {
        // Top Results Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = onBackToSearch, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Ride Search Preferences",
                        tint = White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "${origin.name} → ${destination.name}",
                        color = White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "$passengers ${if (passengers == 1) "Passenger" else "Passengers"} • 6 Providers Scanned",
                        color = Slate400,
                        fontSize = 10.sp
                    )
                }
            }

            IconButton(onClick = onRefreshClicked, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh Fares",
                    tint = CyanAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (uiState) {
            is SearchUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = EmeraldPrimary, strokeWidth = 3.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Querying Uber, Ola, Rapido, Namma Yatri, BluSmart & Shoffr...",
                        color = White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Evaluating nearby walking points for surge price drops",
                        color = Slate400,
                        fontSize = 11.sp
                    )
                }
            }

            is SearchUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = RoseAlert, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "Search Error", color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = uiState.message, color = Slate400, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onRefreshClicked,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Slate950)
                    ) {
                        Text(text = "Retry Search")
                    }
                }
            }

            is SearchUiState.Idle -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "Tap Compare to evaluate rides across all providers", color = Slate400)
                }
            }

            is SearchUiState.Success -> {
                val result = uiState.result
                val recommended = result.recommendedRide
                val filteredList = uiState.filteredRides

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Recommended Ride Hero Card
                    if (recommended != null) {
                        item {
                            HeroRecommendationCard(
                                rideOption = recommended,
                                onBookClick = onBookClick
                            )
                        }
                    }

                    // 2. Pickup Savings Carousel (Alternative Pickups)
                    item {
                        Column {
                            Text(
                                text = "PICKUP SAVINGS",
                                color = Slate400,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterTabPill(
                                        label = "All Pickups (${result.allEligibleRides.size})",
                                        isSelected = uiState.selectedPickupId == null,
                                        onClick = { onCandidateSelected("") }
                                    )
                                }
                                items(result.candidatePickups) { pickup ->
                                    FilterTabPill(
                                        label = pickup.formattedWalkingDistance,
                                        isSelected = uiState.selectedPickupId == pickup.id,
                                        onClick = { onCandidateSelected(pickup.id) }
                                    )
                                }
                            }
                        }
                    }

                    // 3. Vehicle Category Filters
                    item {
                        Column {
                            Text(
                                text = "VEHICLE CATEGORY",
                                color = Slate400,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterTabPill(
                                        label = "All Categories",
                                        isSelected = uiState.selectedCategory == null,
                                        onClick = { onCategoryFilterSelected(null) }
                                    )
                                }
                                val categories = result.allEligibleRides.map { it.vehicleCategory }.distinct()
                                items(categories) { category ->
                                    FilterTabPill(
                                        label = category.displayName,
                                        isSelected = uiState.selectedCategory == category,
                                        onClick = { onCategoryFilterSelected(category) }
                                    )
                                }
                            }
                        }
                    }

                    // 4. Provider health / normalization banner
                    item {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Slate950,
                            border = BorderStroke(1.dp, Slate800)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Prices normalized across 6 mobility providers. Tap any option to book directly.",
                                    color = Slate400,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    // 5. Ride Options List
                    if (filteredList.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Slate950)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "No rides match current filter",
                                        color = White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Try clearing category or pickup filters",
                                        color = Slate400,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredList) { ride ->
                            RideOptionCard(
                                rideOption = ride,
                                onBookClick = onBookClick
                            )
                        }
                    }

                    // 6. Sponsored Placement Card
                    item {
                        SponsoredPlacementCard()
                    }

                    item {
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}
