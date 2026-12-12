package com.sushanth.hopshare.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sushanth.hopshare.data.local.PriceHistoryRepository
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.RoutePriceSummary
import com.sushanth.hopshare.domain.usecase.GetPriceHistoryUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    private var summaryJob: kotlinx.coroutines.Job? = null

    fun loadSummary(origin: LocationPoint, destination: LocationPoint) {
        // Only the latest route matters; an older, slower lookup must not overwrite it.
        summaryJob?.cancel()
        summaryJob = viewModelScope.launch {
            val computedSummary = withContext(Dispatchers.Default) {
                getPriceHistoryUseCase.execute(origin, destination)
            }
            _summary.value = computedSummary
            refreshCount()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            withContext(Dispatchers.Default) {
                getPriceHistoryUseCase.clearHistory()
            }
            _summary.value = null
            refreshCount()
        }
    }

    private fun refreshCount() {
        viewModelScope.launch {
            _totalObservationsCount.value = withContext(Dispatchers.Default) { priceHistoryRepository.getAllObservations().size }
        }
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
