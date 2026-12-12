package com.sushanth.hopshare

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.sushanth.hopshare.ui.ads.MonetizationUi
import kotlinx.coroutines.launch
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

        val app = application as HopShareApplication
        val consent = app.adsConsentManager
        val pro = app.appContainer.proRepository
        // Pro users never see ads, so they aren't shown the ad-consent form either.
        if (!pro.isPro.value) consent.gatherConsent(this)
        pro.connect()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                pro.messages.collect { Toast.makeText(this@MainActivity, it, Toast.LENGTH_LONG).show() }
            }
        }

        setContent {
            val themeMode by searchViewModel.themeMode.collectAsState()
            val themePalette by searchViewModel.themePalette.collectAsState()
            val isPro by pro.isPro.collectAsState()
            val proPrice by pro.price.collectAsState()
            val canRequestAds by consent.canRequestAds.collectAsState()
            val privacyOptionsRequired by consent.privacyOptionsRequired.collectAsState()
            HopShareTheme(themeMode = themeMode, palette = themePalette) {
                HopShareApp(
                    searchViewModel = searchViewModel,
                    historyViewModel = historyViewModel,
                    monetization = MonetizationUi(
                        isPro = isPro,
                        proPrice = proPrice,
                        canRequestAds = canRequestAds,
                        privacyOptionsRequired = privacyOptionsRequired,
                        onBuyPro = { pro.launchPurchase(this@MainActivity) },
                        onRestorePurchases = { pro.restorePurchasesFromUser() },
                        onPrivacyOptions = { consent.showPrivacyOptionsForm(this@MainActivity) }
                    )
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Play recommends re-checking purchases on resume (covers pending payments and refunds).
        (application as HopShareApplication).appContainer.proRepository.restorePurchases()
    }
}