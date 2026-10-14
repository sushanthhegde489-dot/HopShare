package com.sushanth.hopshare.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sushanth.hopshare.domain.booking.BookingState
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import com.sushanth.hopshare.ui.ads.HopShareAdBanner
import com.sushanth.hopshare.ui.components.DirectBookingDialog
import com.sushanth.hopshare.ui.components.FloatingRoutePanel
import com.sushanth.hopshare.ui.components.RideDiscoveryBottomSheet
import com.sushanth.hopshare.ui.map.HopShareMapView
import com.sushanth.hopshare.ui.map.MapOverlayState
import com.sushanth.hopshare.ui.screen.HistoryScreen
import com.sushanth.hopshare.ui.screen.LocationSelectionScreen
import com.sushanth.hopshare.ui.screen.SettingsScreen
import com.sushanth.hopshare.ui.theme.EmeraldLight
import com.sushanth.hopshare.ui.theme.Slate400
import com.sushanth.hopshare.ui.theme.Slate800
import com.sushanth.hopshare.ui.theme.Slate900
import com.sushanth.hopshare.ui.theme.Slate950
import com.sushanth.hopshare.ui.viewmodel.HistoryViewModel
import com.sushanth.hopshare.ui.viewmodel.RideSearchViewModel

enum class HopShareNavTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    SEARCH("Find Rides", Icons.Default.DirectionsCar),
    HISTORY("Trends", Icons.Default.Analytics),
    SETTINGS("Privacy", Icons.Default.Security)
}

@Composable
fun HopShareApp(
    searchViewModel: RideSearchViewModel,
    historyViewModel: HistoryViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(HopShareNavTab.SEARCH) }

    val origin by searchViewModel.origin.collectAsState()
    val destination by searchViewModel.destination.collectAsState()
    val passengers by searchViewModel.passengers.collectAsState()
    val primaryMode by searchViewModel.primaryPreferenceMode.collectAsState()
    val selectedCategory by searchViewModel.selectedVehicleCategory.collectAsState()
    val walkingRadius by searchViewModel.maxWalkingDistanceMeters.collectAsState()
    val uiState by searchViewModel.uiState.collectAsState()
    val sheetState by searchViewModel.sheetState.collectAsState()
    val isManualPickup by searchViewModel.isManualPickup.collectAsState()
    val isGpsActive by searchViewModel.isGpsActive.collectAsState()
    val candidatePickups by searchViewModel.candidatePickups.collectAsState()
    val selectedCandidateId by searchViewModel.selectedCandidateId.collectAsState()

    // Location search screen state
    val isLocationSearchOpen by searchViewModel.isLocationSearchOpen.collectAsState()
    val isSearchingDestination by searchViewModel.isSearchingDestination.collectAsState()
    val placesSearchQuery by searchViewModel.placesSearchQuery.collectAsState()
    val placesSearchResults by searchViewModel.placesSearchResults.collectAsState()
    val recentLocations by searchViewModel.recentLocations.collectAsState()

    // Settings screen state
    val themeMode by searchViewModel.themeMode.collectAsState()
    val savedHome by searchViewModel.savedHome.collectAsState()
    val savedWork by searchViewModel.savedWork.collectAsState()
    val currency by searchViewModel.currency.collectAsState()
    val distanceUnit by searchViewModel.distanceUnit.collectAsState()

    // Booking dialog state
    val bookingRideOption by searchViewModel.bookingRideOption.collectAsState()
    val isBookingDialogOpen by searchViewModel.isBookingDialogOpen.collectAsState()
    val activeBooking by searchViewModel.activeBooking.collectAsState()

    // Runtime location permission launcher
    var hasLocationPermission by remember { mutableStateOf(false) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            searchViewModel.requestCurrentGpsLocation()
            Toast.makeText(context, "Location verified. Updating pickup...", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Location permission denied. Continuing with manual pickup.", Toast.LENGTH_LONG).show()
        }
    }

    val handleGpsClick = {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    Scaffold(
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Persistent bottom AdMob banner (hidden during sensitive transaction steps)
                if (currentTab == HopShareNavTab.SEARCH && !isLocationSearchOpen) {
                    HopShareAdBanner(
                        isTransactionStepActive = isBookingDialogOpen || activeBooking?.state == BookingState.BOOKED
                    )
                }

                NavigationBar(
                    containerColor = Slate900,
                    tonalElevation = 8.dp
                ) {
                    HopShareNavTab.entries.forEach { tab ->
                        val isSelected = currentTab == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = EmeraldLight,
                                selectedTextColor = EmeraldLight,
                                unselectedIconColor = Slate400,
                                unselectedTextColor = Slate400,
                                indicatorColor = Slate800
                            )
                        )
                    }
                }
            }
        },
        containerColor = Slate950,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        when (currentTab) {
            HopShareNavTab.SEARCH -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // 1. Dominant Map Background
                    HopShareMapView(
                        state = MapOverlayState(
                            origin = origin,
                            destination = destination,
                            candidates = candidatePickups,
                            selectedCandidateId = selectedCandidateId,
                            walkingRadiusMeters = walkingRadius,
                            isManualPickup = isManualPickup,
                            isGpsActive = isGpsActive,
                            hasLocationPermission = hasLocationPermission
                        ),
                        onCandidateSelected = { candidateId ->
                            searchViewModel.selectCandidate(candidateId)
                        },
                        onRecenterClicked = {
                            // Map canvas recenters on origin
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // 2. Floating Search & Route Panel (Positioned in Upper Canvas)
                    FloatingRoutePanel(
                        origin = origin,
                        destination = destination,
                        isManualPickup = isManualPickup,
                        isGpsActive = isGpsActive,
                        popularHubs = searchViewModel.defaultHubs,
                        onOriginSelected = { newOrigin -> searchViewModel.setOrigin(newOrigin) },
                        onDestinationSelected = { newDest -> searchViewModel.setDestination(newDest) },
                        onSwapClicked = { searchViewModel.swapOriginAndDestination() },
                        onGpsClicked = handleGpsClick,
                        onOpenSearch = { isDest -> searchViewModel.openLocationSearch(isDest) },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )

                    // 3. Draggable Bottom Sheet (Positioned at Bottom of Canvas)
                    RideDiscoveryBottomSheet(
                        sheetState = sheetState,
                        uiState = uiState,
                        origin = origin,
                        destination = destination,
                        passengers = passengers,
                        walkingRadiusMeters = walkingRadius,
                        candidatePickups = candidatePickups,
                        selectedCandidateId = selectedCandidateId,
                        primaryMode = primaryMode,
                        selectedCategory = selectedCategory,
                        onSheetStateChange = { newState -> searchViewModel.setSheetState(newState) },
                        onPassengersChange = { count -> searchViewModel.setPassengers(count) },
                        onPrimaryModeChange = { mode -> searchViewModel.setPrimaryPreferenceMode(mode) },
                        onSelectedCategoryChange = { cat -> searchViewModel.setSelectedVehicleCategory(cat) },
                        onWalkingRadiusChange = { meters -> searchViewModel.setWalkingRadius(meters) },
                        onCandidateSelected = { id -> searchViewModel.selectCandidate(id) },
                        onCategoryFilterSelected = { cat -> searchViewModel.setCategoryFilter(cat) },
                        onCompareClicked = { searchViewModel.compareRides() },
                        onBookClick = { option -> searchViewModel.openBookingDialog(option) },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    // 4. Uber-Style Full-Screen Location Selection Overlay
                    if (isLocationSearchOpen) {
                        LocationSelectionScreen(
                            currentPickup = origin,
                            currentDestination = destination,
                            isSelectingDestination = isSearchingDestination,
                            onPickupSelected = { loc -> searchViewModel.setOrigin(loc); searchViewModel.closeLocationSearch() },
                            onDestinationSelected = { loc -> searchViewModel.setDestination(loc); searchViewModel.closeLocationSearch() },
                            onSwapLocations = { searchViewModel.swapOriginAndDestination() },
                            onSelectOnMapClicked = { searchViewModel.closeLocationSearch() },
                            onUseCurrentLocationClicked = {
                                searchViewModel.requestCurrentGpsLocation()
                                searchViewModel.closeLocationSearch()
                            },
                            savedHome = savedHome,
                            savedWork = savedWork,
                            recentLocations = recentLocations,
                            searchResults = placesSearchResults,
                            searchQuery = placesSearchQuery,
                            onQueryChanged = { query -> searchViewModel.onPlacesQueryChanged(query) },
                            onClearRecentHistory = { searchViewModel.clearRecentPlacesHistory() },
                            onBack = { searchViewModel.closeLocationSearch() }
                        )
                    }

                    // 5. Direct In-App Booking & Partner Handoff Dialog
                    if (isBookingDialogOpen && bookingRideOption != null) {
                        val option = bookingRideOption!!
                        val capability = searchViewModel.getBookingCapability(option.provider)
                        DirectBookingDialog(
                            rideOption = option,
                            pickup = origin,
                            destination = destination,
                            capability = capability,
                            activeBooking = activeBooking,
                            onConfirmDirectBooking = { searchViewModel.confirmDirectBooking() },
                            onCancelBooking = { reason -> searchViewModel.cancelActiveBooking(reason) },
                            onDismiss = { searchViewModel.closeBookingDialog() }
                        )
                    }
                }
            }

            HopShareNavTab.HISTORY -> {
                HistoryScreen(
                    viewModel = historyViewModel,
                    origin = origin,
                    destination = destination,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            HopShareNavTab.SETTINGS -> {
                SettingsScreen(
                    themeMode = themeMode,
                    onThemeChanged = { searchViewModel.setThemeMode(it) },
                    preferenceMode = primaryMode,
                    onPreferenceModeChanged = { searchViewModel.setPrimaryPreferenceMode(it) },
                    passengerCount = passengers,
                    onPassengerCountChanged = { searchViewModel.setPassengers(it) },
                    defaultCategory = selectedCategory ?: VehicleCategory.CAB_ECONOMY,
                    onDefaultCategoryChanged = { searchViewModel.setSelectedVehicleCategory(it) },
                    maxWalkingDistanceMeters = walkingRadius,
                    onMaxWalkingDistanceChanged = { searchViewModel.setWalkingRadius(it) },
                    savedHome = savedHome,
                    savedWork = savedWork,
                    hasLocationPermission = hasLocationPermission,
                    currency = currency,
                    onCurrencyChanged = { searchViewModel.setCurrency(it) },
                    distanceUnit = distanceUnit,
                    onDistanceUnitChanged = { searchViewModel.setDistanceUnit(it) },
                    onClearAllHistory = { searchViewModel.clearAllUserData() },
                    onBack = { currentTab = HopShareNavTab.SEARCH },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}
