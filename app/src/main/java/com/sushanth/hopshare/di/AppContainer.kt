package com.sushanth.hopshare.di

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.sushanth.hopshare.BuildConfig
import com.sushanth.hopshare.data.billing.NoOpProRepository
import com.sushanth.hopshare.data.billing.PlayBillingProRepository
import com.sushanth.hopshare.data.billing.ProRepository
import com.sushanth.hopshare.data.local.DataStoreUserPreferencesRepository
import com.sushanth.hopshare.data.local.FilePriceHistoryRepository
import com.sushanth.hopshare.data.local.InMemoryPriceHistoryRepository
import com.sushanth.hopshare.data.local.PriceHistoryRepository
import com.sushanth.hopshare.data.local.UserPreferencesRepository
import com.sushanth.hopshare.data.location.DefaultLocationService
import com.sushanth.hopshare.data.location.DefaultPlacesSearchService
import com.sushanth.hopshare.data.location.DeviceGeocoderSearch
import com.sushanth.hopshare.data.location.GooglePlacesClient
import com.sushanth.hopshare.data.location.LocationService
import com.sushanth.hopshare.data.location.NoOpLocationService
import com.sushanth.hopshare.data.location.PlacesSearchService
import com.sushanth.hopshare.data.provider.ProviderManager
import com.sushanth.hopshare.domain.booking.BookingOrchestrator
import com.sushanth.hopshare.domain.booking.DefaultBookingOrchestrator
import com.sushanth.hopshare.domain.usecase.CompareRidesUseCase
import com.sushanth.hopshare.domain.usecase.GetPriceHistoryUseCase
import java.security.MessageDigest

/**
 * Dependency injection container coordinating domain, data, location, and booking singletons.
 */
interface AppContainer {
    val priceHistoryRepository: PriceHistoryRepository
    val providerManager: ProviderManager
    val compareRidesUseCase: CompareRidesUseCase
    val getPriceHistoryUseCase: GetPriceHistoryUseCase
    val locationService: LocationService
    val placesSearchService: PlacesSearchService
    val bookingOrchestrator: BookingOrchestrator
    val userPreferencesRepository: UserPreferencesRepository?
    /** "HopShare Pro" (remove ads) one-time purchase state. */
    val proRepository: ProRepository
}

class DefaultAppContainer(
    context: Context? = null
) : AppContainer {

    private val appContext: Context? = context?.applicationContext ?: context

    override val priceHistoryRepository: PriceHistoryRepository by lazy {
        if (appContext != null) {
            FilePriceHistoryRepository(java.io.File(appContext.filesDir, "price_history.tsv"))
        } else {
            InMemoryPriceHistoryRepository()
        }
    }

    override val providerManager: ProviderManager by lazy {
        ProviderManager(adapters = ProviderManager.defaultAdapters(uberAffiliateClientId = BuildConfig.UBER_CLIENT_ID))
    }

    override val compareRidesUseCase: CompareRidesUseCase by lazy {
        CompareRidesUseCase(providerManager, priceHistoryRepository)
    }

    override val getPriceHistoryUseCase: GetPriceHistoryUseCase by lazy {
        GetPriceHistoryUseCase(priceHistoryRepository)
    }

    override val locationService: LocationService by lazy {
        if (appContext != null) {
            DefaultLocationService(appContext)
        } else {
            NoOpLocationService()
        }
    }

    override val placesSearchService: PlacesSearchService by lazy {
        DefaultPlacesSearchService(
            appContext,
            googlePlaces = createGooglePlacesClient(appContext),
            // Free and keyless: Android's built-in geocoder (Google data on Play-services phones).
            deviceSearch = appContext?.let { ctx -> DeviceGeocoderSearch(ctx)::search }
        )
    }

    override val bookingOrchestrator: BookingOrchestrator by lazy {
        DefaultBookingOrchestrator()
    }

    override val proRepository: ProRepository by lazy {
        if (appContext != null) {
            PlayBillingProRepository(appContext, BuildConfig.PRO_PRODUCT_ID)
        } else {
            NoOpProRepository()
        }
    }

    override val userPreferencesRepository: UserPreferencesRepository? by lazy {
        if (appContext != null) {
            DataStoreUserPreferencesRepository(appContext)
        } else null
    }
}

/** Google Places search when a key is configured; null keeps the free Photon (OpenStreetMap) search. */
private fun createGooglePlacesClient(context: Context?): GooglePlacesClient? {
    val key = BuildConfig.PLACES_API_KEY.trim()
    if (context == null || key.isEmpty()) return null
    return GooglePlacesClient(
        apiKey = key,
        androidPackage = context.packageName,
        androidCertSha1 = signingCertSha1(context)
    )
}

/** SHA-1 of the installed app's signing certificate (Play's app-signing key in store builds), for key restriction. */
private fun signingCertSha1(context: Context): String = try {
    val pm = context.packageManager
    val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            .signingInfo?.apkContentsSigners
    } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
    }
    val cert = signatures?.firstOrNull()?.toByteArray()
    if (cert == null) "" else MessageDigest.getInstance("SHA-1").digest(cert).joinToString("") { "%02X".format(it) }
} catch (_: Exception) {
    ""
}
