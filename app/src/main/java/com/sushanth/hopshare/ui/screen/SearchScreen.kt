package com.sushanth.hopshare.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.ui.theme.CyanAccent
import com.sushanth.hopshare.ui.theme.EmeraldLight
import com.sushanth.hopshare.ui.theme.EmeraldPrimary
import com.sushanth.hopshare.ui.theme.Slate200
import com.sushanth.hopshare.ui.theme.Slate400
import com.sushanth.hopshare.ui.theme.Slate700
import com.sushanth.hopshare.ui.theme.Slate800
import com.sushanth.hopshare.ui.theme.Slate900
import com.sushanth.hopshare.ui.theme.Slate950
import com.sushanth.hopshare.ui.theme.White
import com.sushanth.hopshare.ui.viewmodel.RideSearchViewModel
import com.sushanth.hopshare.ui.viewmodel.SearchUiState

@Composable
fun SearchScreen(
    viewModel: RideSearchViewModel,
    onNavigateToResults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val origin by viewModel.origin.collectAsState()
    val destination by viewModel.destination.collectAsState()
    val passengers by viewModel.passengers.collectAsState()
    val walkingRadius by viewModel.maxWalkingDistanceMeters.collectAsState()
    val uiState by viewModel.uiState.collectAsState()

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Slate950)
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        // App header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "HopShare",
                    color = White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Smart Multi-Provider Ride & Walking Discovery",
                    color = Slate400,
                    fontSize = 12.sp
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Slate900,
                border = BorderStroke(1.dp, Slate700)
            ) {
                Text(
                    text = "6 PROVIDERS",
                    color = EmeraldLight,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Route selection card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Slate900),
            border = BorderStroke(1.dp, Slate700)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Origin Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Pickup Location",
                        tint = EmeraldLight,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "PICKUP LOCATION", color = Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(text = origin.name, color = White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        if (origin.address.isNotBlank()) {
                            Text(text = origin.address, color = Slate400, fontSize = 11.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Swap Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(
                        onClick = { viewModel.swapOriginAndDestination() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Swap Locations",
                            tint = CyanAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Destination Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Destination",
                        tint = CyanAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "DESTINATION", color = Slate400, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(text = destination.name, color = White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        if (destination.address.isNotBlank()) {
                            Text(text = destination.address, color = Slate400, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Hubs Picker
        Text(text = "POPULAR TRANSIT HUBS", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(viewModel.defaultHubs) { hub ->
                val isSelectedOrigin = hub.name == origin.name
                val isSelectedDest = hub.name == destination.name
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelectedOrigin || isSelectedDest) Slate800 else Slate900,
                    border = BorderStroke(
                        1.dp,
                        if (isSelectedOrigin) EmeraldLight else if (isSelectedDest) CyanAccent else Slate700
                    ),
                    modifier = Modifier.clickable {
                        if (!isSelectedOrigin) {
                            viewModel.setDestination(hub)
                        }
                    }
                ) {
                    Text(
                        text = hub.name.substringBefore("(").trim(),
                        color = if (isSelectedOrigin || isSelectedDest) White else Slate200,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Passenger selector
        Text(text = "PASSENGERS IN YOUR GROUP", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val passengerOptions = listOf(1, 2, 3, 4, 6)
            passengerOptions.forEach { count ->
                val isSelected = passengers == count
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) EmeraldPrimary else Slate900,
                    border = BorderStroke(1.dp, if (isSelected) EmeraldPrimary else Slate700),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.setPassengers(count) }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (count == 6) "6+" else count.toString(),
                            color = if (isSelected) Slate950 else White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (count == 1) "Solo" else if (count <= 3) "Group" else "Family",
                            color = if (isSelected) Slate950 else Slate400,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Walking Radius Tolerance
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "MAX ACCEPTABLE WALKING DISTANCE", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(text = "${Math.round(walkingRadius)}m", color = CyanAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val radiusOptions = listOf(
                Pair(0.0, "0m (Curb)"),
                Pair(150.0, "150m"),
                Pair(300.0, "300m"),
                Pair(500.0, "500m"),
                Pair(800.0, "800m")
            )
            radiusOptions.forEach { (radius, label) ->
                val isSelected = walkingRadius == radius
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) CyanAccent else Slate900,
                    border = BorderStroke(1.dp, if (isSelected) CyanAccent else Slate700),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.setWalkingRadius(radius) }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) Slate950 else White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Compare CTA
        Button(
            onClick = {
                viewModel.compareRides()
                onNavigateToResults()
            },
            enabled = uiState !is SearchUiState.Loading,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldPrimary,
                contentColor = Slate950
            )
        ) {
            if (uiState is SearchUiState.Loading) {
                CircularProgressIndicator(
                    color = Slate950,
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(text = "Searching 6 Providers...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            } else {
                Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Compare Rides & Discover Savings", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
