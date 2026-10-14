package com.sushanth.hopshare

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.google.android.gms.ads.MobileAds
import com.sushanth.hopshare.ui.HopShareApp
import com.sushanth.hopshare.ui.theme.HopShareTheme
import com.sushanth.hopshare.ui.viewmodel.HistoryViewModel
import com.sushanth.hopshare.ui.viewmodel.RideSearchViewModel

class MainActivity : ComponentActivity() {

    private val searchViewModel: RideSearchViewModel by viewModels {
        val app = application as HopShareApplication
        RideSearchViewModel.Factory(
            compareRidesUseCase = app.appContainer.compareRidesUseCase,
            locationService = app.appContainer.locationService,
            placesSearchService = app.appContainer.placesSearchService,
            bookingOrchestrator = app.appContainer.bookingOrchestrator,
            preferencesRepository = app.appContainer.userPreferencesRepository
        )
    }

    private val historyViewModel: HistoryViewModel by viewModels {
        val app = application as HopShareApplication
        HistoryViewModel.Factory(
            app.appContainer.getPriceHistoryUseCase,
            app.appContainer.priceHistoryRepository
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Google Mobile Ads SDK
        MobileAds.initialize(this) {}

        setContent {
            val themeMode by searchViewModel.themeMode.collectAsState()
            HopShareTheme(themeMode = themeMode) {
                HopShareApp(
                    searchViewModel = searchViewModel,
                    historyViewModel = historyViewModel
                )
            }
        }
    }
}