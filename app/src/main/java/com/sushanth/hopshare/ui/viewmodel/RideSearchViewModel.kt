package com.sushanth.hopshare.ui.viewmodel

import kotlin.math.roundToLong
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sushanth.hopshare.data.local.MAX_WALKING_LIMIT_METERS
import com.sushanth.hopshare.data.local.RidePreferenceMode
import com.sushanth.hopshare.data.local.UserPreferencesRepository
import com.sushanth.hopshare.data.location.DefaultPlacesSearchService
import com.sushanth.hopshare.data.location.LocationService
import com.sushanth.hopshare.data.location.PickupCandidateGenerator
import com.sushanth.hopshare.data.location.PlacesSearchService
import com.sushanth.hopshare.data.location.SearchResultItem
import com.sushanth.hopshare.domain.booking.ActiveBooking
import com.sushanth.hopshare.domain.booking.BookingOrchestrator
import com.sushanth.hopshare.domain.booking.DefaultBookingOrchestrator
import com.sushanth.hopshare.domain.booking.ProviderBookingCapability
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.PickupPoint
import com.sushanth.hopshare.domain.model.ProviderType
import com.sushanth.hopshare.domain.model.RideComparisonResult
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import com.sushanth.hopshare.domain.usecase.CompareRidesUseCase
import com.sushanth.hopshare.ui.components.BottomSheetState
import com.sushanth.hopshare.ui.theme.ThemeMode
import com.sushanth.hopshare.ui.theme.ThemePalette
import kotlinx.coroutines.CancellationException
import com.sushanth.hopshare.domain.booking.BookingState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Success(
        val result: RideComparisonResult,
        val selectedPickupId: String? = null,
        val selectedCategory: VehicleCategory? = null
    ) : SearchUiState {
        // Pre-computed once per state emission rather than re-filtering on every Compose read
        val filteredRides: List<RideOption> = result.allEligibleRides.filter { ride ->
            (selectedPickupId.isNullOrBlank() || ride.pickupPoint.id == selectedPickupId) &&
                    (selectedCategory == null || ride.vehicleCategory == selectedCategory)
        }
    }
    data class Error(val message: String) : SearchUiState
}

/** Below this the trip is effectively zero-length (same place picked twice). */
private const val MIN_TRIP_METERS = 100.0
/** Longer than any city ride (Bengaluru airport runs are ~40-60 km); beyond this the fare estimates are meaningless. */
private const val MAX_TRIP_METERS = 150_000.0

/** Online lookups start from this many characters; shorter queries only match curated places. */
private const val MIN_ONLINE_QUERY_LENGTH = 3
private const val SEARCH_DEBOUNCE_MS = 300L

/** A dropped pin within this distance of a known place is labelled "Near <place>". */
private const val PIN_LABEL_RADIUS_METERS = 1500.0

class RideSearchViewModel(
    private val compareRidesUseCase: CompareRidesUseCase,
    private val locationService: LocationService? = null,
    // Offline by default (tests); the app passes the online service from AppContainer.
    private val placesSearchService: PlacesSearchService = DefaultPlacesSearchService(geocoder = null),
    private val bookingOrchestrator: BookingOrchestrator = DefaultBookingOrchestrator(),
    private val preferencesRepository: UserPreferencesRepository? = null
) : ViewModel() {

    // Common city hubs for rapid one-tap testing and quick selection
    val defaultHubs = listOf(
        LocationPoint(12.9784, 77.6408, "Indiranagar 100ft Rd", "Indiranagar, Bengaluru"),
        LocationPoint(12.9352, 77.6245, "Koramangala Sony World", "Koramangala, Bengaluru"),
        LocationPoint(12.9716, 77.5946, "MG Road Metro Station", "MG Road, Bengaluru"),
        LocationPoint(12.9767, 77.5713, "Majestic Central Bus Station", "Majestic, Bengaluru"),
        LocationPoint(12.9830, 77.7500, "Whitefield ITPL Gate", "Whitefield, Bengaluru"),
        LocationPoint(13.1986, 77.7066, "Kempegowda Airport (BLR)", "Devanahalli, Bengaluru")
    )

    private val _origin = MutableStateFlow(defaultHubs[0])
    val origin: StateFlow<LocationPoint> = _origin.asStateFlow()

    private val _destination = MutableStateFlow(defaultHubs[1])
    val destination: StateFlow<LocationPoint> = _destination.asStateFlow()

    /** False until the user picks a drop; the home screen then asks "Where are you going?" instead of showing a default. */
    private val _isDestinationChosen = MutableStateFlow(false)
    val isDestinationChosen: StateFlow<Boolean> = _isDestinationChosen.asStateFlow()

    private val _passengers = MutableStateFlow(1)
    val passengers: StateFlow<Int> = _passengers.asStateFlow()

    private val _primaryPreferenceMode = MutableStateFlow(RidePreferenceMode.PASSENGER_COUNT)
    val primaryPreferenceMode: StateFlow<RidePreferenceMode> = _primaryPreferenceMode.asStateFlow()

    private val _selectedVehicleCategory = MutableStateFlow<VehicleCategory?>(null)
    val selectedVehicleCategory: StateFlow<VehicleCategory?> = _selectedVehicleCategory.asStateFlow()

    private val _maxWalkingDistanceMeters = MutableStateFlow(300.0)
    val maxWalkingDistanceMeters: StateFlow<Double> = _maxWalkingDistanceMeters.asStateFlow()

    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private val _sheetState = MutableStateFlow(BottomSheetState.COLLAPSED)
    val sheetState: StateFlow<BottomSheetState> = _sheetState.asStateFlow()

    private val _isManualPickup = MutableStateFlow(false)
    val isManualPickup: StateFlow<Boolean> = _isManualPickup.asStateFlow()

    private val _isGpsActive = MutableStateFlow(false)
    val isGpsActive: StateFlow<Boolean> = _isGpsActive.asStateFlow()

    private val _candidatePickups = MutableStateFlow<List<PickupPoint>>(
        PickupCandidateGenerator.generateCandidates(defaultHubs[0], 300.0)
    )
    val candidatePickups: StateFlow<List<PickupPoint>> = _candidatePickups.asStateFlow()

    private val _selectedCandidateId = MutableStateFlow<String?>(null)
    val selectedCandidateId: StateFlow<String?> = _selectedCandidateId.asStateFlow()

    // Location search screen state
    private val _isLocationSearchOpen = MutableStateFlow(false)
    val isLocationSearchOpen: StateFlow<Boolean> = _isLocationSearchOpen.asStateFlow()

    private val _isSearchingDestination = MutableStateFlow(true)
    val isSearchingDestination: StateFlow<Boolean> = _isSearchingDestination.asStateFlow()

    private val _pickupSearchQuery = MutableStateFlow("")
    val pickupSearchQuery: StateFlow<String> = _pickupSearchQuery.asStateFlow()

    private val _destinationSearchQuery = MutableStateFlow("")
    val destinationSearchQuery: StateFlow<String> = _destinationSearchQuery.asStateFlow()

    private val _placesSearchQuery = MutableStateFlow("")
    val placesSearchQuery: StateFlow<String> = _placesSearchQuery.asStateFlow()

    private val _placesSearchResults = MutableStateFlow<List<SearchResultItem>>(placesSearchService.getPopularHubs())
    val placesSearchResults: StateFlow<List<SearchResultItem>> = _placesSearchResults.asStateFlow()

    private val _isPlacesSearchLoading = MutableStateFlow(false)
    val isPlacesSearchLoading: StateFlow<Boolean> = _isPlacesSearchLoading.asStateFlow()

    /** True when the last online lookup failed; the screen then shows local matches only. */
    private val _placesSearchOffline = MutableStateFlow(false)
    val placesSearchOffline: StateFlow<Boolean> = _placesSearchOffline.asStateFlow()

    private val _recentLocations = MutableStateFlow<List<LocationPoint>>(placesSearchService.getRecentSearches())
    val recentLocations: StateFlow<List<LocationPoint>> = _recentLocations.asStateFlow()

    // Map Pin Drop Selection Mode ("Set on Map")
    private val _isPinSelectionMode = MutableStateFlow(false)
    val isPinSelectionMode: StateFlow<Boolean> = _isPinSelectionMode.asStateFlow()

    private val _pinSelectionIsDestination = MutableStateFlow(true)
    val pinSelectionIsDestination: StateFlow<Boolean> = _pinSelectionIsDestination.asStateFlow()

    private val _pinSelectedLocation = MutableStateFlow<LocationPoint?>(null)
    val pinSelectedLocation: StateFlow<LocationPoint?> = _pinSelectedLocation.asStateFlow()

    // Settings screen state
    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _themePalette = MutableStateFlow(ThemePalette.DEFAULT_MAROON)
    val themePalette: StateFlow<ThemePalette> = _themePalette.asStateFlow()

    private val _savedHome = MutableStateFlow<LocationPoint?>(null)
    val savedHome: StateFlow<LocationPoint?> = _savedHome.asStateFlow()

    private val _savedWork = MutableStateFlow<LocationPoint?>(null)
    val savedWork: StateFlow<LocationPoint?> = _savedWork.asStateFlow()

    private val _currency = MutableStateFlow("₹")
    val currency: StateFlow<String> = _currency.asStateFlow()

    private val _distanceUnit = MutableStateFlow("km")
    val distanceUnit: StateFlow<String> = _distanceUnit.asStateFlow()

    // Booking dialog state
    private val _bookingRideOption = MutableStateFlow<RideOption?>(null)
    val bookingRideOption: StateFlow<RideOption?> = _bookingRideOption.asStateFlow()

    private val _isBookingDialogOpen = MutableStateFlow(false)
    val isBookingDialogOpen: StateFlow<Boolean> = _isBookingDialogOpen.asStateFlow()

    val activeBooking: StateFlow<ActiveBooking?> = bookingOrchestrator.activeBookingFlow

    private var activeSearchJob: Job? = null
    private var debouncedSearchJob: Job? = null
    private var resolveJob: Job? = null
    private var reverseGeocodeJob: Job? = null
    private var gpsJob: Job? = null
    /** The launch-time GPS lookup runs once per ViewModel, so rotating the screen can't overwrite a chosen pickup. */
    private var startupLocationHandled = false
    /** Preferences opened from the ride list return to the ride list when closed. */
    private var preferencesOpenedFromResults = false

    init {
        observePreferences()
    }

    private fun observePreferences() {
        val prefs = preferencesRepository ?: return
        viewModelScope.launch {
            launch { prefs.themeModeFlow.collect { _themeMode.value = it } }
            launch { prefs.themePaletteFlow.collect { _themePalette.value = ThemePalette.fromId(it) } }
            launch { prefs.ridePreferenceModeFlow.collect { _primaryPreferenceMode.value = it } }
            launch { prefs.defaultPassengerCountFlow.collect { _passengers.value = it } }
            launch { prefs.defaultVehicleCategoryFlow.collect { _selectedVehicleCategory.value = it } }
            launch {
                prefs.maxWalkingDistanceFlow.collect { newRadius ->
                    if (_maxWalkingDistanceMeters.value != newRadius) {
                        _maxWalkingDistanceMeters.value = newRadius
                        updateCandidates()
                    }
                }
            }
            launch { prefs.savedHomeFlow.collect { _savedHome.value = it } }
            launch { prefs.savedWorkFlow.collect { _savedWork.value = it } }
            launch { prefs.currencyFlow.collect { _currency.value = it } }
            launch { prefs.distanceUnitFlow.collect { _distanceUnit.value = it } }
        }
    }

    fun hasLocationPermission(): Boolean {
        return locationService?.hasLocationPermission() == true
    }

    /** True only the first time it's called; HopShareApp uses it to run the launch-time location request once. */
    fun consumeStartupLocationRequest(): Boolean {
        if (startupLocationHandled) return false
        startupLocationHandled = true
        return true
    }

    fun setSheetState(state: BottomSheetState) {
        val previous = _sheetState.value
        if (state == BottomSheetState.EXPANDED && previous != BottomSheetState.EXPANDED) {
            preferencesOpenedFromResults = previous == BottomSheetState.RESULTS
        }
        if (state == BottomSheetState.COLLAPSED && previous == BottomSheetState.EXPANDED &&
            preferencesOpenedFromResults && _isDestinationChosen.value
        ) {
            // Back to the ride list instead of the home sheet. Results survive unless a preference changed them.
            preferencesOpenedFromResults = false
            if (_uiState.value is SearchUiState.Success) _sheetState.value = BottomSheetState.RESULTS else compareRides()
            return
        }
        if (state != BottomSheetState.EXPANDED) preferencesOpenedFromResults = false
        _sheetState.value = state
    }

    fun setOrigin(location: LocationPoint) {
        gpsJob?.cancel() // a slow GPS fix must not overwrite a pickup the user just chose
        _origin.value = location
        _isManualPickup.value = true
        _isGpsActive.value = false
        placesSearchService.addRecentSearch(location)
        _recentLocations.value = placesSearchService.getRecentSearches()
        updateCandidates()
        cancelObsoleteSearch()
    }

    fun setDestination(location: LocationPoint) {
        _destination.value = location
        _isDestinationChosen.value = true
        placesSearchService.addRecentSearch(location)
        _recentLocations.value = placesSearchService.getRecentSearches()
        cancelObsoleteSearch()
    }

    fun swapOriginAndDestination() {
        gpsJob?.cancel() // a late GPS fix must not overwrite the swapped pickup
        val temp = _origin.value
        _origin.value = _destination.value
        _destination.value = temp
        _isDestinationChosen.value = true
        val tempQuery = _pickupSearchQuery.value
        _pickupSearchQuery.value = _destinationSearchQuery.value
        _destinationSearchQuery.value = tempQuery
        _isManualPickup.value = true
        _isGpsActive.value = false
        updateCandidates()
        cancelObsoleteSearch()
    }

    fun setPassengers(count: Int) {
        _passengers.value = count.coerceIn(1, 6)
        // A vehicle type too small for the group would return no rides; drop it so the cheapest fitting ride is auto-picked.
        val category = _selectedVehicleCategory.value
        val categoryTooSmall = category != null && category.maxPassengers < _passengers.value
        if (categoryTooSmall) {
            _selectedVehicleCategory.value = null
        }
        viewModelScope.launch {
            preferencesRepository?.setDefaultPassengerCount(_passengers.value)
            if (categoryTooSmall) preferencesRepository?.setDefaultVehicleCategory(null)
        }
        cancelObsoleteSearch()
    }

    fun setPrimaryPreferenceMode(mode: RidePreferenceMode) {
        _primaryPreferenceMode.value = mode
        viewModelScope.launch {
            preferencesRepository?.setRidePreferenceMode(mode)
        }
        cancelObsoleteSearch() // refresh visible results, or drop stale ones while preferences are open
    }

    fun setSelectedVehicleCategory(category: VehicleCategory?) {
        _selectedVehicleCategory.value = category
        viewModelScope.launch {
            preferencesRepository?.setDefaultVehicleCategory(category)
        }
        cancelObsoleteSearch() // refresh visible results, or drop stale ones while preferences are open
    }

    fun setWalkingRadius(meters: Double) {
        _maxWalkingDistanceMeters.value = meters.coerceIn(0.0, MAX_WALKING_LIMIT_METERS)
        updateCandidates()
        viewModelScope.launch {
            preferencesRepository?.setMaxWalkingDistance(_maxWalkingDistanceMeters.value)
        }
        cancelObsoleteSearch()
    }

    fun selectCandidate(candidateId: String?) {
        val idToSet = if (candidateId.isNullOrBlank()) null else candidateId
        _selectedCandidateId.value = idToSet
        setPickupFilter(idToSet)
    }

    fun requestCurrentGpsLocation() {
        gpsJob?.cancel()
        gpsJob = viewModelScope.launch {
            val service = locationService
            if (service != null && service.hasLocationPermission()) {
                val loc = service.getCurrentLocation()
                if (loc != null) {
                    _origin.value = loc
                    _isManualPickup.value = false
                    _isGpsActive.value = true
                    updateCandidates()
                    cancelObsoleteSearch()
                    // Show a street address instead of "Current Location", if the pickup hasn't changed meanwhile.
                    val named = placesSearchService.reverseGeocode(loc)
                    if (named != null && _origin.value == loc) {
                        _origin.value = named
                        updateCandidates() // pickup spots and booking links carry the street name, not "Current Location"
                        if (_sheetState.value == BottomSheetState.RESULTS) compareRides()
                    }
                }
            }
        }
    }

    private fun updateCandidates() {
        val candidates = PickupCandidateGenerator.generateCandidates(
            origin = _origin.value,
            maxWalkingDistanceMeters = _maxWalkingDistanceMeters.value
        )
        _candidatePickups.value = candidates
        // A pickup filter pointing at a spot outside the new radius would hide every ride.
        if (_selectedCandidateId.value != null && candidates.none { it.id == _selectedCandidateId.value }) {
            _selectedCandidateId.value = null
        }
    }

    /** Route inputs changed: refresh results if they are on screen, otherwise drop the stale ones. */
    private fun cancelObsoleteSearch() {
        if (_sheetState.value == BottomSheetState.RESULTS) {
            compareRides()
            return
        }
        activeSearchJob?.cancel()
        activeSearchJob = null
        if (_uiState.value !is SearchUiState.Idle) {
            _uiState.value = SearchUiState.Idle
        }
    }

    fun compareRides() {
        activeSearchJob?.cancel()
        activeSearchJob = viewModelScope.launch {
            _sheetState.value = BottomSheetState.RESULTS
            if (_origin.value.distanceToMeters(_destination.value) < MIN_TRIP_METERS) {
                _uiState.value = SearchUiState.Error("Pickup and drop are the same place. Choose a different destination.")
                return@launch
            }
            val tripMeters = _origin.value.distanceToMeters(_destination.value)
            if (tripMeters > MAX_TRIP_METERS) {
                _uiState.value = SearchUiState.Error(
                    "Pickup and drop are too far apart (${(tripMeters / 1000).roundToLong()} km). " +
                        "HopShare compares city rides; check your pickup."
                )
                return@launch
            }
            _uiState.value = SearchUiState.Loading
            try {
                val comparisonResult = compareRidesUseCase.execute(
                    origin = _origin.value,
                    destination = _destination.value,
                    passengers = _passengers.value,
                    maxWalkingDistanceMeters = _maxWalkingDistanceMeters.value,
                    primaryMode = _primaryPreferenceMode.value,
                    preferredVehicleCategory = _selectedVehicleCategory.value
                )
                _candidatePickups.value = comparisonResult.candidatePickups
                val pickupId = _selectedCandidateId.value
                    ?.takeIf { id -> comparisonResult.candidatePickups.any { it.id == id } }
                _selectedCandidateId.value = pickupId
                _uiState.value = SearchUiState.Success(
                    result = comparisonResult,
                    selectedPickupId = pickupId,
                    // In group-size mode the list must show every vehicle type, not just the saved one.
                    selectedCategory = _selectedVehicleCategory.value
                        .takeIf { _primaryPreferenceMode.value == RidePreferenceMode.RIDE_TYPE }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = SearchUiState.Error(e.message ?: "Failed to compare rides")
            }
        }
    }

    fun setPickupFilter(pickupId: String?) {
        val current = _uiState.value
        if (current is SearchUiState.Success) {
            _uiState.value = current.copy(selectedPickupId = pickupId)
        }
    }

    fun setCategoryFilter(category: VehicleCategory?) {
        val current = _uiState.value
        if (current is SearchUiState.Success) {
            _uiState.value = current.copy(selectedCategory = category)
        }
    }

    // Location search actions
    /** Opens place search with an empty field, like Rapido: recents and popular places show until the user types. */
    fun openLocationSearch(isForDestination: Boolean) {
        _isSearchingDestination.value = isForDestination
        onPlacesQueryChanged("")
        _recentLocations.value = placesSearchService.getRecentSearches()
        _isLocationSearchOpen.value = true
    }

    /** User moved focus between the Pickup and Destination fields; the newly focused field starts empty. */
    fun setSearchingDestination(isDestination: Boolean) {
        if (_isSearchingDestination.value == isDestination) return
        _isSearchingDestination.value = isDestination
        onPlacesQueryChanged("")
    }

    fun closeLocationSearch() {
        _isLocationSearchOpen.value = false
    }

    /**
     * Two-step search: curated matches show instantly, then online results (biased to the pickup) merge in
     * once typing pauses. A failed lookup keeps the local matches and flags the screen as offline.
     */
    fun onPlacesQueryChanged(query: String) {
        _placesSearchQuery.value = query
        if (_isSearchingDestination.value) {
            _destinationSearchQuery.value = query
        } else {
            _pickupSearchQuery.value = query
        }
        debouncedSearchJob?.cancel()
        val local = placesSearchService.searchLocal(query)
        _placesSearchResults.value = local
        _placesSearchOffline.value = false
        if (query.trim().length < MIN_ONLINE_QUERY_LENGTH) {
            _isPlacesSearchLoading.value = false
            return
        }
        _isPlacesSearchLoading.value = true
        debouncedSearchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            try {
                val online = placesSearchService.searchOnline(query, near = _origin.value)
                _placesSearchResults.value = PlacesSearchService.merge(local, online)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // IOException when offline; SecurityException or parse errors must not crash the app either.
                _placesSearchOffline.value = true
            } finally {
                // A cancelled search was superseded by a newer one, which owns the loading flag now.
                if (isActive) _isPlacesSearchLoading.value = false
            }
        }
    }

    /**
     * A tapped search result. Google results carry no coordinates yet, so they are fetched first; if that fails
     * the screen stays open and shows the offline note so the user can retry or pick on the map.
     */
    fun selectSearchResult(item: SearchResultItem, isDestination: Boolean) {
        if (!item.needsResolve) {
            selectLocationFromSearch(item.location, isDestination)
            return
        }
        resolveJob?.cancel()
        debouncedSearchJob?.cancel() // a late result list must not replace the one being acted on
        _isPlacesSearchLoading.value = true
        resolveJob = viewModelScope.launch {
            val location = try {
                placesSearchService.resolve(item)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            _isPlacesSearchLoading.value = false
            if (location == null || location.latitude.isNaN() || location.longitude.isNaN()) {
                _placesSearchOffline.value = true
            } else {
                selectLocationFromSearch(location, isDestination)
            }
        }
    }

    fun selectLocationFromSearch(location: LocationPoint, isDestination: Boolean) {
        if (isDestination) {
            setDestination(location)
            _destinationSearchQuery.value = location.name
        } else {
            setOrigin(location)
            _pickupSearchQuery.value = location.name
            // Rapido flow: after the pickup, move straight on to the drop if there isn't one yet.
            if (!_isDestinationChosen.value) {
                setSearchingDestination(true)
                return
            }
        }
        closeLocationSearch()
        compareRides()
    }

    fun clearRecentPlacesHistory() {
        placesSearchService.clearRecentSearches()
        _recentLocations.value = emptyList()
    }

    // Map Pin Drop Selection Mode ("Set on Map")
    fun openPinSelectionMode(isForDestination: Boolean) {
        _isLocationSearchOpen.value = false
        _isPinSelectionMode.value = true
        _pinSelectionIsDestination.value = isForDestination
        _pinSelectedLocation.value = if (isForDestination && _isDestinationChosen.value) _destination.value else _origin.value
    }

    /**
     * The map came to rest under the centre pin. Label it straight away from the closest known place, then
     * replace that with the street-level address from reverse geocoding when it arrives.
     */
    fun updatePinSelectedLocation(location: LocationPoint) {
        val nearest = placesSearchService.nearestPlace(location)
        val meters = nearest?.location?.distanceToMeters(location)
        _pinSelectedLocation.value = when {
            nearest == null || meters == null || meters > PIN_LABEL_RADIUS_METERS ->
                location.copy(name = "Pinned location")
            meters < 75.0 -> location.copy(name = nearest.location.name, address = nearest.location.address)
            else -> location.copy(name = "Near ${nearest.location.name}", address = nearest.location.address)
        }
        reverseGeocodeJob?.cancel()
        reverseGeocodeJob = viewModelScope.launch {
            val precise = placesSearchService.reverseGeocode(location) ?: return@launch
            // Only apply if the pin hasn't moved since.
            val current = _pinSelectedLocation.value
            if (current != null && current.latitude == location.latitude && current.longitude == location.longitude) {
                _pinSelectedLocation.value = precise
            }
        }
    }

    fun confirmPinSelection() {
        val picked = _pinSelectedLocation.value ?: return
        if (_pinSelectionIsDestination.value) {
            setDestination(picked)
            _destinationSearchQuery.value = picked.name
        } else {
            setOrigin(picked)
            _pickupSearchQuery.value = picked.name
        }
        _isPinSelectionMode.value = false
        if (!_isDestinationChosen.value) {
            openLocationSearch(isForDestination = true)
            return
        }
        compareRides()
    }

    /** The map picker is opened from place search, so Back/Cancel returns there (same field), like Rapido. */
    fun cancelPinSelection() {
        reverseGeocodeJob?.cancel()
        _isPinSelectionMode.value = false
        _isSearchingDestination.value = _pinSelectionIsDestination.value
        _isLocationSearchOpen.value = true
    }

    // Direct booking actions
    fun openBookingDialog(rideOption: RideOption) {
        _bookingRideOption.value = rideOption
        _isBookingDialogOpen.value = true
        val capability = bookingOrchestrator.getCapability(rideOption.provider)
        if (capability.supportsDirectInAppBooking) {
            viewModelScope.launch {
                bookingOrchestrator.initiateBooking(
                    rideOption = rideOption,
                    idempotencyToken = UUID.randomUUID().toString()
                )
            }
        }
    }

    fun closeBookingDialog() {
        _isBookingDialogOpen.value = false
        _bookingRideOption.value = null
        // A finished or abandoned booking must not linger (it hides ads and flashes in the next dialog).
        if (activeBooking.value?.state != BookingState.BOOKED) {
            viewModelScope.launch { bookingOrchestrator.clearActiveBooking() }
        }
    }

    fun confirmDirectBooking() {
        val current = activeBooking.value ?: return
        viewModelScope.launch {
            bookingOrchestrator.confirmBooking(current.bookingId)
        }
    }

    fun cancelActiveBooking(reason: String) {
        val current = activeBooking.value ?: return
        viewModelScope.launch {
            bookingOrchestrator.cancelBooking(current.bookingId, reason)
        }
    }

    // Settings actions
    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        viewModelScope.launch { preferencesRepository?.setThemeMode(mode) }
    }

    fun setThemePalette(palette: ThemePalette) {
        _themePalette.value = palette
        viewModelScope.launch { preferencesRepository?.setThemePalette(palette.id) }
    }

    fun setCurrency(curr: String) {
        _currency.value = curr
        viewModelScope.launch { preferencesRepository?.setCurrency(curr) }
    }

    fun setDistanceUnit(unit: String) {
        _distanceUnit.value = unit
        viewModelScope.launch { preferencesRepository?.setDistanceUnit(unit) }
    }

    /** Clears searches, saved places and trip state. Appearance and ride settings are kept, as the dialog promises. */
    fun clearAllUserData() {
        clearRecentPlacesHistory()
        activeSearchJob?.cancel()
        _uiState.value = SearchUiState.Idle
        _isDestinationChosen.value = false
        preferencesOpenedFromResults = false
        _sheetState.value = BottomSheetState.COLLAPSED
        viewModelScope.launch {
            bookingOrchestrator.clearActiveBooking()
            preferencesRepository?.setSavedHome(null)
            preferencesRepository?.setSavedWork(null)
        }
    }

    fun getBookingCapability(provider: ProviderType): ProviderBookingCapability {
        return bookingOrchestrator.getCapability(provider)
    }

    class Factory(
        private val compareRidesUseCase: CompareRidesUseCase,
        private val locationService: LocationService? = null,
        private val placesSearchService: PlacesSearchService = DefaultPlacesSearchService(geocoder = null),
        private val bookingOrchestrator: BookingOrchestrator = DefaultBookingOrchestrator(),
        private val preferencesRepository: UserPreferencesRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RideSearchViewModel(
                compareRidesUseCase = compareRidesUseCase,
                locationService = locationService,
                placesSearchService = placesSearchService,
                bookingOrchestrator = bookingOrchestrator,
                preferencesRepository = preferencesRepository
            ) as T
        }
    }
}
