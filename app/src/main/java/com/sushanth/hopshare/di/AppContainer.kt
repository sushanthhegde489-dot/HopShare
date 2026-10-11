package com.sushanth.hopshare.di

import com.sushanth.hopshare.data.local.InMemoryPriceHistoryRepository
import com.sushanth.hopshare.data.local.PriceHistoryRepository
import com.sushanth.hopshare.data.provider.ProviderManager
import com.sushanth.hopshare.domain.usecase.CompareRidesUseCase
import com.sushanth.hopshare.domain.usecase.GetPriceHistoryUseCase

/**
 * Dependency injection container coordinating domain and data singletons.
 */
interface AppContainer {
    val priceHistoryRepository: PriceHistoryRepository
    val providerManager: ProviderManager
    val compareRidesUseCase: CompareRidesUseCase
    val getPriceHistoryUseCase: GetPriceHistoryUseCase
}

class DefaultAppContainer : AppContainer {
    override val priceHistoryRepository: PriceHistoryRepository by lazy {
        InMemoryPriceHistoryRepository()
    }

    override val providerManager: ProviderManager by lazy {
        ProviderManager()
    }

    override val compareRidesUseCase: CompareRidesUseCase by lazy {
        CompareRidesUseCase(providerManager, priceHistoryRepository)
    }

    override val getPriceHistoryUseCase: GetPriceHistoryUseCase by lazy {
        GetPriceHistoryUseCase(priceHistoryRepository)
    }
}
