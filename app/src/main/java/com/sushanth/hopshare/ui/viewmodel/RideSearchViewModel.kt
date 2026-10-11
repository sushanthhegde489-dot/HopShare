package com.sushanth.hopshare.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.RideComparisonResult
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import com.sushanth.hopshare.domain.usecase.CompareRidesUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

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
                (selectedPickupId == null || ride.pickupPoint.id == selectedPickupId) &&
                        (selectedCategory == null || ride.vehicleCategory == selectedCategory)
            }
    }
    data class Error(val message: String) : SearchUiState
}

class RideSearchViewModel(
    private val compareRidesUseCase: CompareRidesUseCase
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

    private val _maxWalkingDistanceMeters = MutableStateFlow(300.0)
    val maxWalkingDistanceMeters: StateFlow<Double> = _maxWalkingDistanceMeters.asStateFlow()

    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    fun setOrigin(location: LocationPoint) {
        _origin.value = location
    }

    fun setDestination(location: LocationPoint) {
        _destination.value = location
    }

    fun swapOriginAndDestination() {
        val temp = _origin.value
        _origin.value = _destination.value
        _destination.value = temp
    }

    fun setPassengers(count: Int) {
        _passengers.value = count.coerceIn(1, 6)
    }

    fun setWalkingRadius(meters: Double) {
        _maxWalkingDistanceMeters.value = meters.coerceIn(0.0, 1000.0)
    }

    fun compareRides() {
        viewModelScope.launch {
            _uiState.value = SearchUiState.Loading
            try {
                val comparisonResult = compareRidesUseCase.execute(
                    origin = _origin.value,
                    destination = _destination.value,
                    passengers = _passengers.value,
                    maxWalkingDistanceMeters = _maxWalkingDistanceMeters.value
                )
                _uiState.value = SearchUiState.Success(comparisonResult)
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

    class Factory(
        private val compareRidesUseCase: CompareRidesUseCase
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RideSearchViewModel(compareRidesUseCase) as T
        }
    }
}
