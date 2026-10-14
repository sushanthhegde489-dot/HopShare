package com.sushanth.hopshare.di

import android.content.Context
import com.sushanth.hopshare.data.local.DataStoreUserPreferencesRepository
import com.sushanth.hopshare.data.local.InMemoryPriceHistoryRepository
import com.sushanth.hopshare.data.local.PriceHistoryRepository
import com.sushanth.hopshare.data.local.UserPreferencesRepository
import com.sushanth.hopshare.data.location.DefaultLocationService
import com.sushanth.hopshare.data.location.DefaultPedestrianRoutingService
import com.sushanth.hopshare.data.location.DefaultPlacesSearchService
import com.sushanth.hopshare.data.location.LocationService
import com.sushanth.hopshare.data.location.NoOpLocationService
import com.sushanth.hopshare.data.location.PedestrianRoutingService
import com.sushanth.hopshare.data.location.PlacesSearchService
import com.sushanth.hopshare.data.provider.ProviderManager
import com.sushanth.hopshare.domain.booking.BookingOrchestrator
import com.sushanth.hopshare.domain.booking.DefaultBookingOrchestrator
import com.sushanth.hopshare.domain.usecase.CompareRidesUseCase
import com.sushanth.hopshare.domain.usecase.GetPriceHistoryUseCase

/**
 * Dependency injection container coordinating domain, data, routing, and booking singletons.
 */
interface AppContainer {
    val priceHistoryRepository: PriceHistoryRepository
    val providerManager: ProviderManager
    val compareRidesUseCase: CompareRidesUseCase
    val getPriceHistoryUseCase: GetPriceHistoryUseCase
    val locationService: LocationService
    val placesSearchService: PlacesSearchService
    val pedestrianRoutingService: PedestrianRoutingService
    val bookingOrchestrator: BookingOrchestrator
    val userPreferencesRepository: UserPreferencesRepository?
}

class DefaultAppContainer(
    context: Context? = null
) : AppContainer {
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

    override val locationService: LocationService by lazy {
        if (context != null) {
            DefaultLocationService(context)
        } else {
            NoOpLocationService()
        }
    }

    override val placesSearchService: PlacesSearchService by lazy {
        DefaultPlacesSearchService()
    }

    override val pedestrianRoutingService: PedestrianRoutingService by lazy {
        DefaultPedestrianRoutingService()
    }

    override val bookingOrchestrator: BookingOrchestrator by lazy {
        DefaultBookingOrchestrator()
    }

    override val userPreferencesRepository: UserPreferencesRepository? by lazy {
        if (context != null) {
            DataStoreUserPreferencesRepository(context)
        } else null
    }
}
