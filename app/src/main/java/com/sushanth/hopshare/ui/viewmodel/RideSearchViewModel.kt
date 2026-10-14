package com.sushanth.hopshare.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
import com.sushanth.hopshare.domain.model.RideComparisonResult
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import com.sushanth.hopshare.domain.usecase.CompareRidesUseCase
import com.sushanth.hopshare.ui.components.BottomSheetState
import com.sushanth.hopshare.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
        val filteredRides: List<RideOption>
            get() = result.allEligibleRides.filter { ride ->
                (selectedPickupId == null || selectedPickupId.isBlank() || ride.pickupPoint.id == selectedPickupId) &&
                        (selectedCategory == null || ride.vehicleCategory == selectedCategory)
            }
    }
    data class Error(val message: String) : SearchUiState
}

class RideSearchViewModel(
    private val compareRidesUseCase: CompareRidesUseCase,
    private val locationService: LocationService? = null,
    private val placesSearchService: PlacesSearchService = DefaultPlacesSearchService(),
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

    private val _placesSearchQuery = MutableStateFlow("")
    val placesSearchQuery: StateFlow<String> = _placesSearchQuery.asStateFlow()

    private val _placesSearchResults = MutableStateFlow<List<SearchResultItem>>(placesSearchService.getPopularHubs())
    val placesSearchResults: StateFlow<List<SearchResultItem>> = _placesSearchResults.asStateFlow()

    private val _recentLocations = MutableStateFlow<List<LocationPoint>>(placesSearchService.getRecentSearches())
    val recentLocations: StateFlow<List<LocationPoint>> = _recentLocations.asStateFlow()

    // Settings screen state
    private val _isSettingsOpen = MutableStateFlow(false)
    val isSettingsOpen: StateFlow<Boolean> = _isSettingsOpen.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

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

    init {
        observePreferences()
    }

    private fun observePreferences() {
        val prefs = preferencesRepository ?: return
        viewModelScope.launch {
            prefs.themeModeFlow.collect { _themeMode.value = it }
        }
        viewModelScope.launch {
            prefs.ridePreferenceModeFlow.collect { _primaryPreferenceMode.value = it }
        }
        viewModelScope.launch {
            prefs.defaultPassengerCountFlow.collect { _passengers.value = it }
        }
        viewModelScope.launch {
            prefs.maxWalkingDistanceFlow.collect {
                _maxWalkingDistanceMeters.value = it
                updateCandidates()
            }
        }
        viewModelScope.launch {
            prefs.savedHomeFlow.collect { _savedHome.value = it }
        }
        viewModelScope.launch {
            prefs.savedWorkFlow.collect { _savedWork.value = it }
        }
        viewModelScope.launch {
            prefs.currencyFlow.collect { _currency.value = it }
        }
        viewModelScope.launch {
            prefs.distanceUnitFlow.collect { _distanceUnit.value = it }
        }
    }

    fun setSheetState(state: BottomSheetState) {
        _sheetState.value = state
    }

    fun setOrigin(location: LocationPoint) {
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
        placesSearchService.addRecentSearch(location)
        _recentLocations.value = placesSearchService.getRecentSearches()
        cancelObsoleteSearch()
    }

    fun swapOriginAndDestination() {
        val temp = _origin.value
        _origin.value = _destination.value
        _destination.value = temp
        updateCandidates()
        cancelObsoleteSearch()
    }

    fun setPassengers(count: Int) {
        _passengers.value = count.coerceIn(1, 6)
        viewModelScope.launch {
            preferencesRepository?.setDefaultPassengerCount(_passengers.value)
        }
        // Changing preference triggers new comparison if currently on results
        if (_sheetState.value == BottomSheetState.RESULTS) {
            compareRides()
        } else {
            cancelObsoleteSearch()
        }
    }

    fun setPrimaryPreferenceMode(mode: RidePreferenceMode) {
        _primaryPreferenceMode.value = mode
        viewModelScope.launch {
            preferencesRepository?.setRidePreferenceMode(mode)
        }
        if (_sheetState.value == BottomSheetState.RESULTS) {
            compareRides()
        }
    }

    fun setSelectedVehicleCategory(category: VehicleCategory?) {
        _selectedVehicleCategory.value = category
        if (_sheetState.value == BottomSheetState.RESULTS) {
            compareRides()
        }
    }

    fun setWalkingRadius(meters: Double) {
        _maxWalkingDistanceMeters.value = meters.coerceIn(0.0, 1000.0)
        updateCandidates()
        viewModelScope.launch {
            preferencesRepository?.setMaxWalkingDistance(_maxWalkingDistanceMeters.value)
        }
        if (_sheetState.value == BottomSheetState.RESULTS) {
            compareRides()
        } else {
            cancelObsoleteSearch()
        }
    }

    fun selectCandidate(candidateId: String?) {
        val idToSet = if (candidateId.isNullOrBlank()) null else candidateId
        _selectedCandidateId.value = idToSet
        setPickupFilter(idToSet)
    }

    fun requestCurrentGpsLocation() {
        viewModelScope.launch {
            val service = locationService
            if (service != null && service.hasLocationPermission()) {
                val loc = service.getCurrentLocation()
                if (loc != null) {
                    _origin.value = loc
                    _isManualPickup.value = false
                    _isGpsActive.value = true
                    updateCandidates()
                    cancelObsoleteSearch()
                }
            }
        }
    }

    private fun updateCandidates() {
        _candidatePickups.value = PickupCandidateGenerator.generateCandidates(
            origin = _origin.value,
            maxWalkingDistanceMeters = _maxWalkingDistanceMeters.value
        )
    }

    private fun cancelObsoleteSearch() {
        activeSearchJob?.cancel()
        activeSearchJob = null
        if (_uiState.value !is SearchUiState.Idle) {
            _uiState.value = SearchUiState.Idle
        }
    }

    fun compareRides() {
        activeSearchJob?.cancel()
        activeSearchJob = viewModelScope.launch {
            _uiState.value = SearchUiState.Loading
            _sheetState.value = BottomSheetState.RESULTS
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
                _uiState.value = SearchUiState.Success(
                    result = comparisonResult,
                    selectedPickupId = _selectedCandidateId.value,
                    selectedCategory = _selectedVehicleCategory.value
                )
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
    fun openLocationSearch(isForDestination: Boolean) {
        _isSearchingDestination.value = isForDestination
        _placesSearchQuery.value = ""
        _placesSearchResults.value = placesSearchService.getPopularHubs()
        _isLocationSearchOpen.value = true
    }

    fun closeLocationSearch() {
        _isLocationSearchOpen.value = false
    }

    fun onPlacesQueryChanged(query: String) {
        _placesSearchQuery.value = query
        debouncedSearchJob?.cancel()
        debouncedSearchJob = viewModelScope.launch {
            delay(250) // Debounce search
            _placesSearchResults.value = placesSearchService.searchPlaces(query)
        }
    }

    fun selectLocationFromSearch(location: LocationPoint) {
        if (_isSearchingDestination.value) {
            setDestination(location)
        } else {
            setOrigin(location)
        }
        closeLocationSearch()
    }

    fun clearRecentPlacesHistory() {
        placesSearchService.clearRecentSearches()
        _recentLocations.value = emptyList()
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
    fun openSettings() {
        _isSettingsOpen.value = true
    }

    fun closeSettings() {
        _isSettingsOpen.value = false
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        viewModelScope.launch { preferencesRepository?.setThemeMode(mode) }
    }

    fun setCurrency(curr: String) {
        _currency.value = curr
        viewModelScope.launch { preferencesRepository?.setCurrency(curr) }
    }

    fun setDistanceUnit(unit: String) {
        _distanceUnit.value = unit
        viewModelScope.launch { preferencesRepository?.setDistanceUnit(unit) }
    }

    fun clearAllUserData() {
        clearRecentPlacesHistory()
        viewModelScope.launch { preferencesRepository?.clearAllData() }
    }

    fun getBookingCapability(provider: com.sushanth.hopshare.domain.model.ProviderType): ProviderBookingCapability {
        return bookingOrchestrator.getCapability(provider)
    }

    class Factory(
        private val compareRidesUseCase: CompareRidesUseCase,
        private val locationService: LocationService? = null,
        private val placesSearchService: PlacesSearchService = DefaultPlacesSearchService(),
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
