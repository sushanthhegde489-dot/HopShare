package com.sushanth.hopshare.ui

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sushanth.hopshare.domain.booking.BookingState
import com.sushanth.hopshare.domain.model.VehicleCategory
import com.sushanth.hopshare.ui.ads.HopShareAdBanner
import com.sushanth.hopshare.ui.ads.MonetizationUi
import com.sushanth.hopshare.ui.components.DirectBookingDialog
import com.sushanth.hopshare.ui.components.BottomSheetState
import com.sushanth.hopshare.ui.components.InteractivePinDropOverlay
import com.sushanth.hopshare.ui.components.PickupPill
import com.sushanth.hopshare.ui.components.RideDiscoveryBottomSheet
import com.sushanth.hopshare.ui.components.RouteSummaryCard
import com.sushanth.hopshare.ui.map.HopShareMapView
import com.sushanth.hopshare.ui.map.MapOverlayState
import com.sushanth.hopshare.ui.screen.HistoryScreen
import com.sushanth.hopshare.ui.screen.LocationSelectionScreen
import com.sushanth.hopshare.ui.screen.SettingsScreen
import com.sushanth.hopshare.ui.viewmodel.HistoryViewModel
import com.sushanth.hopshare.ui.viewmodel.RideSearchViewModel

enum class HopShareNavTab(val label: String, val icon: ImageVector) {
    SEARCH("Ride", Icons.Default.DirectionsCar),
    HISTORY("Trends", Icons.Default.Analytics),
    SETTINGS("Settings", Icons.Default.Settings)
}

@Composable
fun HopShareApp(
    searchViewModel: RideSearchViewModel,
    historyViewModel: HistoryViewModel,
    modifier: Modifier = Modifier,
    monetization: MonetizationUi = MonetizationUi()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentTab by rememberSaveable { mutableStateOf(HopShareNavTab.SEARCH) }

    val origin by searchViewModel.origin.collectAsState()
    val destination by searchViewModel.destination.collectAsState()
    val isDestinationChosen by searchViewModel.isDestinationChosen.collectAsState()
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
    val isPlacesSearchLoading by searchViewModel.isPlacesSearchLoading.collectAsState()
    val placesSearchOffline by searchViewModel.placesSearchOffline.collectAsState()

    // Map Pin Drop selection state
    val isPinSelectionMode by searchViewModel.isPinSelectionMode.collectAsState()
    val pinSelectionIsDestination by searchViewModel.pinSelectionIsDestination.collectAsState()
    val pinSelectedLocation by searchViewModel.pinSelectedLocation.collectAsState()

    // Settings screen state
    val themeMode by searchViewModel.themeMode.collectAsState()
    val themePalette by searchViewModel.themePalette.collectAsState()
    val savedHome by searchViewModel.savedHome.collectAsState()
    val savedWork by searchViewModel.savedWork.collectAsState()

    // Booking dialog state
    val bookingRideOption by searchViewModel.bookingRideOption.collectAsState()
    val isBookingDialogOpen by searchViewModel.isBookingDialogOpen.collectAsState()
    val activeBooking by searchViewModel.activeBooking.collectAsState()

    // Runtime location permission state initialized from LocationService and synced on resume
    var hasLocationPermission by remember { mutableStateOf(searchViewModel.hasLocationPermission()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val previousPermission = hasLocationPermission
                val nowHasPermission = searchViewModel.hasLocationPermission()
                hasLocationPermission = nowHasPermission
                if (!previousPermission && nowHasPermission) {
                    searchViewModel.requestCurrentGpsLocation()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var showLocationRationale by rememberSaveable { mutableStateOf(false) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            searchViewModel.requestCurrentGpsLocation()
            Toast.makeText(context, "Finding your location...", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "No problem. Type or pick your pickup on the map.", Toast.LENGTH_LONG).show()
        }
    }

    // On first launch only: use GPS if allowed, otherwise ask once. Rotation recreates this composable,
    // so the ViewModel guards against re-prompting or overwriting a pickup the user picked by hand.
    LaunchedEffect(Unit) {
        if (!searchViewModel.consumeStartupLocationRequest()) return@LaunchedEffect
        if (searchViewModel.hasLocationPermission()) {
            hasLocationPermission = true
            searchViewModel.requestCurrentGpsLocation()
        } else {
            // Explain why before Android's permission dialog appears.
            showLocationRationale = true
        }
    }

    if (showLocationRationale) {
        AlertDialog(
            onDismissRequest = { showLocationRationale = false },
            icon = { Icon(Icons.Default.MyLocation, contentDescription = null) },
            title = { Text("Start from where you are?") },
            text = {
                Text(
                    "HopShare uses your location only while the app is open, to set your pickup and find cheaper " +
                            "pickup spots a short walk away. You can always type a pickup instead."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLocationRationale = false
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { showLocationRationale = false }) { Text("Not now") }
            }
        )
    }

    val handleGpsClick: () -> Unit = {
        if (searchViewModel.hasLocationPermission()) {
            hasLocationPermission = true
            searchViewModel.requestCurrentGpsLocation()
            Toast.makeText(context, "Updating to current GPS location...", Toast.LENGTH_SHORT).show()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Back from the ride list or preferences returns to the home sheet, like Rapido.
    BackHandler(
        enabled = currentTab == HopShareNavTab.SEARCH && sheetState != BottomSheetState.COLLAPSED &&
                !isLocationSearchOpen && !isPinSelectionMode && !isBookingDialogOpen
    ) {
        searchViewModel.setSheetState(BottomSheetState.COLLAPSED)
    }
    // Other tabs go back to the ride tab before leaving the app.
    BackHandler(enabled = currentTab != HopShareNavTab.SEARCH) { currentTab = HopShareNavTab.SEARCH }

    val isRideList = sheetState == BottomSheetState.RESULTS

    Scaffold(
        bottomBar = {
            val showNavBar = !isPinSelectionMode && !(currentTab == HopShareNavTab.SEARCH && isRideList)
            // An empty bottom bar still reports 0 height, which drops the system-bar inset; pad for it
            // ourselves when the NavigationBar (which handles the inset) is hidden.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (showNavBar) Modifier else Modifier.navigationBarsPadding())
            ) {
                // Home-sheet banner only: never on the ride list (it would sit under the Book button), search,
                // map picker or booking. The nav bar below it handles the system-bar inset.
                if (currentTab == HopShareNavTab.SEARCH && !isRideList && !isLocationSearchOpen && !isPinSelectionMode) {
                    HopShareAdBanner(
                        canRequestAds = monetization.canRequestAds,
                        isPro = monetization.isPro,
                        proPrice = monetization.proPrice,
                        onGoProClick = monetization.onBuyPro,
                        isTransactionStepActive = isBookingDialogOpen || activeBooking?.state == BookingState.BOOKED
                    )
                }

                // Hidden on the ride list and map picker so the sheet gets the room (Rapido does the same).
                if (showNavBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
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
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            )
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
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
                            origin = if (isPinSelectionMode && !pinSelectionIsDestination) pinSelectedLocation ?: origin else origin,
                            destination = if (isPinSelectionMode && pinSelectionIsDestination) pinSelectedLocation ?: destination else destination,
                            candidates = candidatePickups,
                            selectedCandidateId = selectedCandidateId,
                            walkingRadiusMeters = walkingRadius,
                            isManualPickup = isManualPickup,
                            isGpsActive = isGpsActive,
                            hasLocationPermission = hasLocationPermission,
                            isPinMode = isPinSelectionMode,
                            pinStart = if (pinSelectionIsDestination && isDestinationChosen) destination else origin,
                            showRoute = isDestinationChosen && sheetState != BottomSheetState.COLLAPSED
                        ),
                        onCandidateSelected = { candidateId ->
                            searchViewModel.selectCandidate(candidateId)
                        },
                        onManualLocationPicked = { pickedLocation ->
                            // Only "Set on Map" mode moves a pin; a stray tap while browsing must not change the route.
                            if (isPinSelectionMode) {
                                searchViewModel.updatePinSelectedLocation(pickedLocation)
                            }
                        },
                        onMapCenterChanged = { center ->
                            if (isPinSelectionMode) searchViewModel.updatePinSelectedLocation(center)
                        },
                        onRecenterClicked = {
                            // Map canvas recenters
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (!isPinSelectionMode) {
                        // 2. Top bar: pickup pill at home, route summary on the ride list
                        if (isRideList && isDestinationChosen) {
                            RouteSummaryCard(
                                origin = origin,
                                destination = destination,
                                onBack = { searchViewModel.setSheetState(BottomSheetState.COLLAPSED) },
                                onEditPickup = { searchViewModel.openLocationSearch(false) },
                                onEditDrop = { searchViewModel.openLocationSearch(true) },
                                onSwap = { searchViewModel.swapOriginAndDestination() },
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        } else {
                            PickupPill(
                                origin = origin,
                                isGpsActive = isGpsActive,
                                onEditPickup = { searchViewModel.openLocationSearch(false) },
                                onGpsClicked = handleGpsClick,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }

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
                            isDestinationChosen = isDestinationChosen,
                            recentLocations = recentLocations,
                            onWhereToClick = { searchViewModel.openLocationSearch(true) },
                            onRecentSelected = { place -> searchViewModel.selectLocationFromSearch(place, true) },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    // 4. Interactive Map Pin Drop Selection Overlay ("Set on Map")
                    if (isPinSelectionMode) {
                        InteractivePinDropOverlay(
                            isDestination = pinSelectionIsDestination,
                            selectedLocation = pinSelectedLocation,
                            onConfirm = { searchViewModel.confirmPinSelection() },
                            onCancel = { searchViewModel.cancelPinSelection() }
                        )
                    }

                    // 5. Full-Screen Location Selection Overlay
                    if (isLocationSearchOpen && !isPinSelectionMode) {
                        LocationSelectionScreen(
                            currentPickup = origin,
                            currentDestination = destination,
                            isSelectingDestination = isSearchingDestination,
                            onPickupSelected = { loc -> searchViewModel.selectLocationFromSearch(loc, false) },
                            onDestinationSelected = { loc -> searchViewModel.selectLocationFromSearch(loc, true) },
                            onSwapLocations = { searchViewModel.swapOriginAndDestination() },
                            onSelectOnMapClicked = { isDest -> searchViewModel.openPinSelectionMode(isDest) },
                            onUseCurrentLocationClicked = {
                                handleGpsClick()
                                searchViewModel.closeLocationSearch()
                            },
                            savedHome = savedHome,
                            savedWork = savedWork,
                            recentLocations = recentLocations,
                            searchResults = placesSearchResults,
                            searchQuery = placesSearchQuery,
                            onQueryChanged = { query -> searchViewModel.onPlacesQueryChanged(query) },
                            isDestinationChosen = isDestinationChosen,
                            isLoading = isPlacesSearchLoading,
                            isOffline = placesSearchOffline,
                            onSearchResultSelected = { item, isDest -> searchViewModel.selectSearchResult(item, isDest) },
                            onSearchTargetChanged = { searchViewModel.setSearchingDestination(it) },
                            onClearRecentHistory = { searchViewModel.clearRecentPlacesHistory() },
                            onBack = { searchViewModel.closeLocationSearch() }
                        )
                    }

                    // 6. Direct In-App Booking & Partner Handoff Dialog
                    if (isBookingDialogOpen && bookingRideOption != null) {
                        val option = bookingRideOption!!
                        val capability = searchViewModel.getBookingCapability(option.provider)
                        DirectBookingDialog(
                            rideOption = option,
                            pickup = option.pickupPoint.location,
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
                    isDestinationChosen = isDestinationChosen,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            HopShareNavTab.SETTINGS -> {
                SettingsScreen(
                    themeMode = themeMode,
                    onThemeChanged = { searchViewModel.setThemeMode(it) },
                    themePalette = themePalette,
                    onThemePaletteChanged = { searchViewModel.setThemePalette(it) },
                    preferenceMode = primaryMode,
                    onPreferenceModeChanged = { searchViewModel.setPrimaryPreferenceMode(it) },
                    passengerCount = passengers,
                    onPassengerCountChanged = { searchViewModel.setPassengers(it) },
                    defaultCategory = selectedCategory,
                    onDefaultCategoryChanged = { searchViewModel.setSelectedVehicleCategory(it) },
                    maxWalkingDistanceMeters = walkingRadius,
                    onMaxWalkingDistanceChanged = { searchViewModel.setWalkingRadius(it) },
                    savedHome = savedHome,
                    savedWork = savedWork,
                    hasLocationPermission = hasLocationPermission,
                    onRequestLocationPermission = handleGpsClick,
                    onClearAllHistory = {
                        searchViewModel.clearAllUserData()
                        historyViewModel.clearHistory()
                    },
                    onBack = { currentTab = HopShareNavTab.SEARCH },
                    monetization = monetization,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}
