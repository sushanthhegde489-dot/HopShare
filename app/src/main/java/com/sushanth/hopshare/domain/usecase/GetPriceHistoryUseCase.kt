package com.sushanth.hopshare.domain.usecase

import com.sushanth.hopshare.data.local.PriceHistoryRepository
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.RoutePriceSummary

/**
 * Use case to retrieve aggregated price history and corridor trends without compromising user privacy.
 */
class GetPriceHistoryUseCase(
    private val priceHistoryRepository: PriceHistoryRepository
) {
    fun execute(origin: LocationPoint, destination: LocationPoint): RoutePriceSummary? {
        return priceHistoryRepository.getSummaryForRoute(origin, destination)
    }

    fun clearHistory() {
        priceHistoryRepository.clearAllHistory()
    }
}
