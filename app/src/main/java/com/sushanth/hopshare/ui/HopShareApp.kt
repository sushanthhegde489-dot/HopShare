package com.sushanth.hopshare.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.ui.screen.HistoryScreen
import com.sushanth.hopshare.ui.screen.ResultsScreen
import com.sushanth.hopshare.ui.screen.SearchScreen
import com.sushanth.hopshare.ui.screen.SettingsScreen
import com.sushanth.hopshare.ui.theme.CyanAccent
import com.sushanth.hopshare.ui.theme.EmeraldLight
import com.sushanth.hopshare.ui.theme.EmeraldPrimary
import com.sushanth.hopshare.ui.theme.Slate400
import com.sushanth.hopshare.ui.theme.Slate700
import com.sushanth.hopshare.ui.theme.Slate800
import com.sushanth.hopshare.ui.theme.Slate900
import com.sushanth.hopshare.ui.theme.Slate950
import com.sushanth.hopshare.ui.theme.White
import com.sushanth.hopshare.ui.viewmodel.HistoryViewModel
import com.sushanth.hopshare.ui.viewmodel.RideSearchViewModel

enum class HopShareNavTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    SEARCH("Find Rides", Icons.Default.DirectionsCar),
    HISTORY("Trends", Icons.Default.Analytics),
    SETTINGS("Privacy", Icons.Default.Security)
}

@Composable
fun HopShareApp(
    searchViewModel: RideSearchViewModel,
    historyViewModel: HistoryViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(HopShareNavTab.SEARCH) }
    var isInResultsScreen by remember { mutableStateOf(false) }

    val origin by searchViewModel.origin.collectAsState()
    val destination by searchViewModel.destination.collectAsState()

    val handleBookClick: (RideOption) -> Unit = { option ->
        launchProviderBooking(context, option)
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Slate900,
                tonalElevation = 8.dp
            ) {
                HopShareNavTab.entries.forEach { tab ->
                    val isSelected = currentTab == tab && (!isInResultsScreen || tab != HopShareNavTab.SEARCH)
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            currentTab = tab
                            if (tab != HopShareNavTab.SEARCH) {
                                isInResultsScreen = false
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldLight,
                            selectedTextColor = EmeraldLight,
                            unselectedIconColor = Slate400,
                            unselectedTextColor = Slate400,
                            indicatorColor = Slate800
                        )
                    )
                }
            }
        },
        containerColor = Slate950,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        when (currentTab) {
            HopShareNavTab.SEARCH -> {
                if (isInResultsScreen) {
                    ResultsScreen(
                        viewModel = searchViewModel,
                        onBackClick = { isInResultsScreen = false },
                        onBookClick = handleBookClick,
                        modifier = Modifier.padding(innerPadding)
                    )
                } else {
                    SearchScreen(
                        viewModel = searchViewModel,
                        onNavigateToResults = { isInResultsScreen = true },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }

            HopShareNavTab.HISTORY -> {
                HistoryScreen(
                    viewModel = historyViewModel,
                    origin = origin,
                    destination = destination,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            HopShareNavTab.SETTINGS -> {
                SettingsScreen(
                    historyViewModel = historyViewModel,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

/**
 * Dispatches deep link intents into installed native ride provider apps,
 * falling back gracefully to the provider's mobile web booking portal.
 */
private fun launchProviderBooking(context: Context, option: RideOption) {
    try {
        val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse(option.bookingDeepLink)).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(deepLinkIntent)
        Toast.makeText(context, "Opening ${option.provider.displayName}...", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        // App not installed: Fallback to official mobile web URL
        try {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(option.bookingWebFallback)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(webIntent)
            Toast.makeText(context, "Opening ${option.provider.displayName} Web Booking...", Toast.LENGTH_SHORT).show()
        } catch (webEx: Exception) {
            // Play Store Fallback
            try {
                val storeIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${option.provider.packageName}")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(storeIntent)
            } catch (playEx: Exception) {
                Toast.makeText(context, "Could not open ${option.provider.displayName}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
