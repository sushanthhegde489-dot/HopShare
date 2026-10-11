package com.sushanth.hopshare.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sushanth.hopshare.data.local.PriceHistoryRepository
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.RoutePriceSummary
import com.sushanth.hopshare.domain.usecase.GetPriceHistoryUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HistoryViewModel(
    private val getPriceHistoryUseCase: GetPriceHistoryUseCase,
    private val priceHistoryRepository: PriceHistoryRepository
) : ViewModel() {

    private val _summary = MutableStateFlow<RoutePriceSummary?>(null)
    val summary: StateFlow<RoutePriceSummary?> = _summary.asStateFlow()

    private val _totalObservationsCount = MutableStateFlow(0)
    val totalObservationsCount: StateFlow<Int> = _totalObservationsCount.asStateFlow()

    init {
        refreshCount()
    }

    fun loadSummary(origin: LocationPoint, destination: LocationPoint) {
        viewModelScope.launch {
            _summary.value = getPriceHistoryUseCase.execute(origin, destination)
            refreshCount()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            getPriceHistoryUseCase.clearHistory()
            _summary.value = null
            refreshCount()
        }
    }

    private fun refreshCount() {
        _totalObservationsCount.value = priceHistoryRepository.getAllObservations().size
    }

    class Factory(
        private val getPriceHistoryUseCase: GetPriceHistoryUseCase,
        private val priceHistoryRepository: PriceHistoryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(getPriceHistoryUseCase, priceHistoryRepository) as T
        }
    }
}
