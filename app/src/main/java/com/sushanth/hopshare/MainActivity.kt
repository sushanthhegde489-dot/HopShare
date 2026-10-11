package com.sushanth.hopshare

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.sushanth.hopshare.ui.HopShareApp
import com.sushanth.hopshare.ui.theme.HopShareTheme
import com.sushanth.hopshare.ui.viewmodel.HistoryViewModel
import com.sushanth.hopshare.ui.viewmodel.RideSearchViewModel

class MainActivity : ComponentActivity() {

    private val searchViewModel: RideSearchViewModel by viewModels {
        val app = application as HopShareApplication
        RideSearchViewModel.Factory(app.appContainer.compareRidesUseCase)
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
        setContent {
            HopShareTheme {
                HopShareApp(
                    searchViewModel = searchViewModel,
                    historyViewModel = historyViewModel
                )
            }
        }
    }
}