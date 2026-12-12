package com.sushanth.hopshare.ui.screen

import androidx.compose.runtime.saveable.rememberSaveable
import com.sushanth.hopshare.data.local.MAX_WALKING_LIMIT_METERS
import android.content.Intent
import android.widget.Toast
import com.sushanth.hopshare.BuildConfig
import com.sushanth.hopshare.ui.ads.AdConfig
import com.sushanth.hopshare.ui.ads.MonetizationUi
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.WorkspacePremium
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.sushanth.hopshare.data.local.RidePreferenceMode
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.VehicleCategory
import com.sushanth.hopshare.ui.map.OsmConfig
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.heightIn
import com.sushanth.hopshare.ui.theme.bestOnColor
import com.sushanth.hopshare.ui.theme.EmeraldPrimary
import com.sushanth.hopshare.ui.theme.RoseAccent
import com.sushanth.hopshare.ui.theme.ThemeMode
import com.sushanth.hopshare.ui.theme.ThemePalette
import kotlin.math.roundToLong

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeChanged: (ThemeMode) -> Unit,
    themePalette: ThemePalette = ThemePalette.DEFAULT_MAROON,
    onThemePaletteChanged: (ThemePalette) -> Unit = {},
    preferenceMode: RidePreferenceMode,
    onPreferenceModeChanged: (RidePreferenceMode) -> Unit,
    passengerCount: Int,
    onPassengerCountChanged: (Int) -> Unit,
    /** Null means "Any": the cheapest vehicle that fits the group is picked. */
    defaultCategory: VehicleCategory?,
    onDefaultCategoryChanged: (VehicleCategory) -> Unit,
    maxWalkingDistanceMeters: Double,
    onMaxWalkingDistanceChanged: (Double) -> Unit,
    savedHome: LocationPoint?,
    savedWork: LocationPoint?,
    hasLocationPermission: Boolean,
    onRequestLocationPermission: () -> Unit = {},
    onClearAllHistory: () -> Unit,
    onBack: () -> Unit,
    monetization: MonetizationUi = MonetizationUi(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showClearConfirmDialog by rememberSaveable { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            LazyColumn(modifier = Modifier.fillMaxSize()) {
                // Section 1: Account and Preferences
                item(key = "section_account_prefs") {
                    SettingsSectionTitle("PREFERENCES")

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            // Default Ride Selection Mode
                            Text("Default Ride Selection Mode", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ModeChip(
                                    title = "Group Size ($passengerCount)",
                                    isSelected = preferenceMode == RidePreferenceMode.PASSENGER_COUNT,
                                    onClick = { onPreferenceModeChanged(RidePreferenceMode.PASSENGER_COUNT) }
                                )
                                ModeChip(
                                    title = "Ride Type (${defaultCategory?.displayName?.take(10) ?: "Any"})",
                                    isSelected = preferenceMode == RidePreferenceMode.RIDE_TYPE,
                                    onClick = { onPreferenceModeChanged(RidePreferenceMode.RIDE_TYPE) }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 10.dp))

                            // Theme Selector
                            Text("Appearance & Theme", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Spacer(modifier = Modifier.height(6.dp))
                            ThemeOptionRow(title = "System Default", icon = Icons.Default.BrightnessAuto, isSelected = themeMode == ThemeMode.SYSTEM, onClick = { onThemeChanged(ThemeMode.SYSTEM) })
                            ThemeOptionRow(title = "Dark", icon = Icons.Default.DarkMode, isSelected = themeMode == ThemeMode.DARK, onClick = { onThemeChanged(ThemeMode.DARK) })
                            ThemeOptionRow(title = "Light", icon = Icons.Default.LightMode, isSelected = themeMode == ThemeMode.LIGHT, onClick = { onThemeChanged(ThemeMode.LIGHT) })

                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Accent colour", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text(themePalette.displayName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            PalettePicker(selected = themePalette, onSelected = onThemePaletteChanged)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Section 2: Ride Discovery & Walking Radius
                item(key = "section_walking_radius") {
                    SettingsSectionTitle("RIDE DISCOVERY & WALKING RADIUS")

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Maximum Walking Radius", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                }
                                Text("${maxWalkingDistanceMeters.roundToLong()}m", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                            }

                            Slider(
                                value = maxWalkingDistanceMeters.toFloat(),
                                onValueChange = { onMaxWalkingDistanceChanged(it.toDouble()) },
                                valueRange = 0f..MAX_WALKING_LIMIT_METERS.toFloat(),
                                steps = 19, // 50 m increments
                                colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary)
                            )

                            Text(
                                text = "Alternative pickup points will be generated up to ${maxWalkingDistanceMeters.roundToLong()}m from your origin to discover lower tariffs and bypass surge zones.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Section 3: Location and Privacy
                item(key = "section_location_privacy") {
                    SettingsSectionTitle("LOCATION & PRIVACY")

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = if (hasLocationPermission) EmeraldPrimary else MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("Precise Location Permission", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                        Text(if (hasLocationPermission) "Granted (Accurate GPS)" else "Denied / Manual Mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                TextButton(
                                    onClick = {
                                        if (!hasLocationPermission) {
                                            onRequestLocationPermission()
                                        } else {
                                            try {
                                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", context.packageName, null)
                                                }
                                                context.startActivity(intent)
                                            } catch (_: Exception) {
                                                // Ignore if Settings activity unavailable
                                            }
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (!hasLocationPermission) "Grant Permission" else "App Settings",
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 10.dp))

                            // Saved Locations summary
                            Text("Saved Locations", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                            Text(
                                text = "Home: ${savedHome?.address ?: "Not set"}\nWork: ${savedWork?.address ?: "Not set"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = { showClearConfirmDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Clear Recent Search & Historical Data")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Section 4: HopShare Pro and ad privacy
                item(key = "section_pro") {
                    SettingsSectionTitle("HOPSHARE PRO")

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (monetization.isPro) "Pro is active" else "Remove ads with Pro",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (monetization.isPro) {
                                    "Thanks for supporting HopShare. You won't see ads on any device signed in to this Google account."
                                } else {
                                    "A one-time purchase that removes all ads and supports development. Ads never affect fare ranking."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!monetization.isPro) {
                                    Button(onClick = monetization.onBuyPro, shape = RoundedCornerShape(10.dp)) {
                                        Text(monetization.proPrice?.let { "Go Pro · $it" } ?: "Go Pro")
                                    }
                                }
                                TextButton(onClick = monetization.onRestorePurchases) {
                                    Text("Restore purchase")
                                }
                            }

                            if (monetization.privacyOptionsRequired) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 10.dp))
                                SettingsLinkRow(
                                    title = "Ad privacy choices",
                                    subtitle = "Change how ads use your data",
                                    onClick = monetization.onPrivacyOptions
                                )
                            }
                            if (AdConfig.USING_TEST_ADS) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Test ads build",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Section 5: Support and Application Information
                item(key = "section_support_legal") {
                    SettingsSectionTitle("SUPPORT & LEGAL INFORMATION")

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("HopShare ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text("Compare estimated ride fares across apps", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 10.dp))

                            SettingsLinkRow(
                                title = "Privacy policy",
                                subtitle = "What HopShare stores and shares",
                                onClick = { openUrl(context, BuildConfig.PRIVACY_POLICY_URL) }
                            )
                            SettingsLinkRow(
                                title = "Contact support",
                                subtitle = BuildConfig.SUPPORT_EMAIL,
                                onClick = {
                                    openUrl(context, "mailto:${BuildConfig.SUPPORT_EMAIL}?subject=HopShare%20${BuildConfig.VERSION_NAME}")
                                }
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), thickness = 0.5.dp, modifier = Modifier.padding(vertical = 10.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, OsmConfig.ATTRIBUTION_URL.toUri())
                                            context.startActivity(intent)
                                        } catch (_: Exception) {
                                            // Ignore if browser unavailable
                                        }
                                    },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Map Attribution & Data Source", style = MaterialTheme.typography.bodyMedium)
                                Text(OsmConfig.ATTRIBUTION_TEXT, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold))
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = "Your trips and price history stay on this device. Place searches are sent to Google (via your phone's location service) and Photon (OpenStreetMap), and map tiles load from OpenFreeMap. " +
                                        "Ads are served by Google AdMob, which may use your device's advertising ID.",
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "HopShare is an independent app and is not affiliated with, endorsed by or sponsored by Uber, Ola, Rapido, Namma Yatri, BluSmart or Shoffr. " +
                                        "Their names are trademarks of their respective owners. Fares shown are estimates.",
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        if (showClearConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showClearConfirmDialog = false },
                title = { Text("Clear All Stored Data?") },
                text = { Text("This removes your recent searches, saved places and price history from this device. Your settings and HopShare Pro purchase are kept.") },
                confirmButton = {
                    Button(
                        onClick = {
                            onClearAllHistory()
                            showClearConfirmDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Clear Data")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearConfirmDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

private fun openUrl(context: android.content.Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: Exception) {
        Toast.makeText(context, "No app found to open this link", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun SettingsLinkRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            color = RoseAccent,
            letterSpacing = 1.sp
        ),
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun ModeChip(title: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    // onPrimary, not white: light accents (monochrome, amber, cyan) are near-white in dark mode.
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

@Composable
fun UnitChip(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/** Row of colour swatches, one per [ThemePalette] (same set as PopLauncher). */
@Composable
private fun PalettePicker(selected: ThemePalette, onSelected: (ThemePalette) -> Unit) {
    // Each swatch gets an equal share of the row (about 43 dp on a 360 dp phone) as its touch target.
    Row(modifier = Modifier.fillMaxWidth().selectableGroup()) {
        ThemePalette.entries.forEach { palette ->
            val isSelected = palette.id == selected.id
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelected(palette) })
                    .semantics { contentDescription = "${palette.displayName} accent" },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.primary)
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = bestOnColor(palette.primary), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeOptionRow(title: String, icon: ImageVector, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        if (isSelected) {
            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}
