package com.sushanth.hopshare.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sushanth.hopshare.domain.model.RideOption
import com.sushanth.hopshare.domain.model.VehicleCategory
import com.sushanth.hopshare.ui.components.HeroRecommendationCard
import com.sushanth.hopshare.ui.components.RideOptionCard
import com.sushanth.hopshare.ui.components.SponsoredPlacementCard
import com.sushanth.hopshare.ui.theme.CyanAccent
import com.sushanth.hopshare.ui.theme.EmeraldLight
import com.sushanth.hopshare.ui.theme.EmeraldPrimary
import com.sushanth.hopshare.ui.theme.RoseAlert
import com.sushanth.hopshare.ui.theme.Slate200
import com.sushanth.hopshare.ui.theme.Slate400
import com.sushanth.hopshare.ui.theme.Slate700
import com.sushanth.hopshare.ui.theme.Slate800
import com.sushanth.hopshare.ui.theme.Slate900
import com.sushanth.hopshare.ui.theme.Slate950
import com.sushanth.hopshare.ui.theme.White
import com.sushanth.hopshare.ui.viewmodel.RideSearchViewModel
import com.sushanth.hopshare.ui.viewmodel.SearchUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    viewModel: RideSearchViewModel,
    onBackClick: () -> Unit,
    onBookClick: (RideOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val origin by viewModel.origin.collectAsState()
    val destination by viewModel.destination.collectAsState()
    val passengers by viewModel.passengers.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${origin.name} → ${destination.name}",
                            color = White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "$passengers ${if (passengers == 1) "Passenger" else "Passengers"} • Comparing 6 Providers",
                            color = Slate400,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.compareRides() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Fares",
                            tint = CyanAccent
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Slate950)
            )
        },
        containerColor = Slate950,
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                is SearchUiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = EmeraldPrimary, strokeWidth = 3.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = "Scanning Uber, Ola, Rapido, Namma Yatri, BluSmart & Shoffr...", color = White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Evaluating nearby walking spots for surge drops", color = Slate400, fontSize = 12.sp)
                    }
                }

                is SearchUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = RoseAlert, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = "Search Error", color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = state.message, color = Slate400, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { viewModel.compareRides() },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Slate950)
                        ) {
                            Text(text = "Retry Comparison")
                        }
                    }
                }

                is SearchUiState.Idle -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = "Select origin and destination to compare fares", color = Slate400)
                    }
                }

                is SearchUiState.Success -> {
                    val result = state.result
                    val recommended = result.recommendedRide
                    val filteredList = state.filteredRides

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        // Hero card
                        if (recommended != null) {
                            item {
                                HeroRecommendationCard(
                                    rideOption = recommended,
                                    onBookClick = onBookClick
                                )
                            }
                        }

                        // Pickup point tabs
                        item {
                            Column {
                                Text(
                                    text = "FILTER BY PICKUP POINT",
                                    color = Slate400,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterTabPill(
                                            label = "All Pickups (${result.allEligibleRides.size})",
                                            isSelected = state.selectedPickupId == null,
                                            onClick = { viewModel.setPickupFilter(null) }
                                        )
                                    }
                                    items(result.candidatePickups) { pickup ->
                                        FilterTabPill(
                                            label = pickup.formattedWalkingDistance,
                                            isSelected = state.selectedPickupId == pickup.id,
                                            onClick = { viewModel.setPickupFilter(pickup.id) }
                                        )
                                    }
                                }
                            }
                        }

                        // Vehicle category tabs
                        item {
                            Column {
                                Text(
                                    text = "VEHICLE CATEGORY",
                                    color = Slate400,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterTabPill(
                                            label = "All Vehicles",
                                            isSelected = state.selectedCategory == null,
                                            onClick = { viewModel.setCategoryFilter(null) }
                                        )
                                    }
                                    val categories = result.allEligibleRides.map { it.vehicleCategory }.distinct()
                                    items(categories) { category ->
                                        FilterTabPill(
                                            label = category.displayName,
                                            isSelected = state.selectedCategory == category,
                                            onClick = { viewModel.setCategoryFilter(category) }
                                        )
                                    }
                                }
                            }
                        }

                        // Provider health banner
                        item {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Slate900,
                                border = BorderStroke(1.dp, Slate800)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = CyanAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Fares normalized across 6 providers. Tap any ride to handoff with pre-filled coordinates.",
                                        color = Slate400,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }

                        // Ride options list
                        if (filteredList.isEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Slate900)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "No rides match current filter",
                                            color = White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Try clearing filters or increasing walking radius",
                                            color = Slate400,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            items(filteredList) { ride ->
                                RideOptionCard(
                                    rideOption = ride,
                                    onBookClick = onBookClick
                                )
                            }
                        }

                        // Sponsored placement
                        item {
                            SponsoredPlacementCard()
                        }

                        item {
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilterTabPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) EmeraldPrimary else Slate900,
        border = BorderStroke(1.dp, if (isSelected) EmeraldPrimary else Slate700),
        modifier = modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (isSelected) Slate950 else Slate200,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
