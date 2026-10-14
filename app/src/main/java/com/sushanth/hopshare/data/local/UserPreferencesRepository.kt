package com.sushanth.hopshare.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.model.VehicleCategory
import com.sushanth.hopshare.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.hopShareDataStore: DataStore<Preferences> by preferencesDataStore(name = "hopshare_preferences")

enum class RidePreferenceMode {
    PASSENGER_COUNT,
    RIDE_TYPE
}

interface UserPreferencesRepository {
    val themeModeFlow: Flow<ThemeMode>
    val ridePreferenceModeFlow: Flow<RidePreferenceMode>
    val defaultPassengerCountFlow: Flow<Int>
    val defaultVehicleCategoryFlow: Flow<VehicleCategory>
    val maxWalkingDistanceFlow: Flow<Double>
    val savedHomeFlow: Flow<LocationPoint?>
    val savedWorkFlow: Flow<LocationPoint?>
    val currencyFlow: Flow<String>
    val distanceUnitFlow: Flow<String>
    val personalizedAdsConsentFlow: Flow<Boolean>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setRidePreferenceMode(mode: RidePreferenceMode)
    suspend fun setDefaultPassengerCount(count: Int)
    suspend fun setDefaultVehicleCategory(category: VehicleCategory)
    suspend fun setMaxWalkingDistance(meters: Double)
    suspend fun setSavedHome(location: LocationPoint?)
    suspend fun setSavedWork(location: LocationPoint?)
    suspend fun setCurrency(currency: String)
    suspend fun setDistanceUnit(unit: String)
    suspend fun setPersonalizedAdsConsent(granted: Boolean)
    suspend fun clearAllData()
}

class DataStoreUserPreferencesRepository(
    private val context: Context
) : UserPreferencesRepository {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PREFERENCE_MODE = stringPreferencesKey("preference_mode")
        val PASSENGER_COUNT = intPreferencesKey("passenger_count")
        val VEHICLE_CATEGORY = stringPreferencesKey("vehicle_category")
        val MAX_WALKING_METERS = doublePreferencesKey("max_walking_meters")
        val HOME_LAT = doublePreferencesKey("home_lat")
        val HOME_LON = doublePreferencesKey("home_lon")
        val HOME_NAME = stringPreferencesKey("home_name")
        val HOME_ADDR = stringPreferencesKey("home_addr")
        val WORK_LAT = doublePreferencesKey("work_lat")
        val WORK_LON = doublePreferencesKey("work_lon")
        val WORK_NAME = stringPreferencesKey("work_name")
        val WORK_ADDR = stringPreferencesKey("work_addr")
        val CURRENCY = stringPreferencesKey("currency")
        val DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        val ADS_CONSENT = booleanPreferencesKey("ads_consent")
    }

    override val themeModeFlow: Flow<ThemeMode> = context.hopShareDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        try { ThemeMode.valueOf(raw) } catch (_: Exception) { ThemeMode.SYSTEM }
    }

    override val ridePreferenceModeFlow: Flow<RidePreferenceMode> = context.hopShareDataStore.data.map { prefs ->
        val raw = prefs[Keys.PREFERENCE_MODE] ?: RidePreferenceMode.PASSENGER_COUNT.name
        try { RidePreferenceMode.valueOf(raw) } catch (_: Exception) { RidePreferenceMode.PASSENGER_COUNT }
    }

    override val defaultPassengerCountFlow: Flow<Int> = context.hopShareDataStore.data.map { prefs ->
        prefs[Keys.PASSENGER_COUNT]?.coerceIn(1, 6) ?: 1
    }

    override val defaultVehicleCategoryFlow: Flow<VehicleCategory> = context.hopShareDataStore.data.map { prefs ->
        val raw = prefs[Keys.VEHICLE_CATEGORY] ?: VehicleCategory.CAB_ECONOMY.name
        try { VehicleCategory.valueOf(raw) } catch (_: Exception) { VehicleCategory.CAB_ECONOMY }
    }

    override val maxWalkingDistanceFlow: Flow<Double> = context.hopShareDataStore.data.map { prefs ->
        prefs[Keys.MAX_WALKING_METERS]?.coerceIn(0.0, 800.0) ?: 300.0
    }

    override val savedHomeFlow: Flow<LocationPoint?> = context.hopShareDataStore.data.map { prefs ->
        val lat = prefs[Keys.HOME_LAT]
        val lon = prefs[Keys.HOME_LON]
        val name = prefs[Keys.HOME_NAME]
        val addr = prefs[Keys.HOME_ADDR]
        if (lat != null && lon != null && name != null) {
            LocationPoint(lat, lon, name, addr ?: name)
        } else null
    }

    override val savedWorkFlow: Flow<LocationPoint?> = context.hopShareDataStore.data.map { prefs ->
        val lat = prefs[Keys.WORK_LAT]
        val lon = prefs[Keys.WORK_LON]
        val name = prefs[Keys.WORK_NAME]
        val addr = prefs[Keys.WORK_ADDR]
        if (lat != null && lon != null && name != null) {
            LocationPoint(lat, lon, name, addr ?: name)
        } else null
    }

    override val currencyFlow: Flow<String> = context.hopShareDataStore.data.map { prefs ->
        prefs[Keys.CURRENCY] ?: "₹"
    }

    override val distanceUnitFlow: Flow<String> = context.hopShareDataStore.data.map { prefs ->
        prefs[Keys.DISTANCE_UNIT] ?: "km"
    }

    override val personalizedAdsConsentFlow: Flow<Boolean> = context.hopShareDataStore.data.map { prefs ->
        prefs[Keys.ADS_CONSENT] ?: true
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.hopShareDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setRidePreferenceMode(mode: RidePreferenceMode) {
        context.hopShareDataStore.edit { it[Keys.PREFERENCE_MODE] = mode.name }
    }

    override suspend fun setDefaultPassengerCount(count: Int) {
        context.hopShareDataStore.edit { it[Keys.PASSENGER_COUNT] = count.coerceIn(1, 6) }
    }

    override suspend fun setDefaultVehicleCategory(category: VehicleCategory) {
        context.hopShareDataStore.edit { it[Keys.VEHICLE_CATEGORY] = category.name }
    }

    override suspend fun setMaxWalkingDistance(meters: Double) {
        context.hopShareDataStore.edit { it[Keys.MAX_WALKING_METERS] = meters.coerceIn(0.0, 800.0) }
    }

    override suspend fun setSavedHome(location: LocationPoint?) {
        context.hopShareDataStore.edit { prefs ->
            if (location != null) {
                prefs[Keys.HOME_LAT] = location.latitude
                prefs[Keys.HOME_LON] = location.longitude
                prefs[Keys.HOME_NAME] = location.name
                prefs[Keys.HOME_ADDR] = location.address
            } else {
                prefs.remove(Keys.HOME_LAT)
                prefs.remove(Keys.HOME_LON)
                prefs.remove(Keys.HOME_NAME)
                prefs.remove(Keys.HOME_ADDR)
            }
        }
    }

    override suspend fun setSavedWork(location: LocationPoint?) {
        context.hopShareDataStore.edit { prefs ->
            if (location != null) {
                prefs[Keys.WORK_LAT] = location.latitude
                prefs[Keys.WORK_LON] = location.longitude
                prefs[Keys.WORK_NAME] = location.name
                prefs[Keys.WORK_ADDR] = location.address
            } else {
                prefs.remove(Keys.WORK_LAT)
                prefs.remove(Keys.WORK_LON)
                prefs.remove(Keys.WORK_NAME)
                prefs.remove(Keys.WORK_ADDR)
            }
        }
    }

    override suspend fun setCurrency(currency: String) {
        context.hopShareDataStore.edit { it[Keys.CURRENCY] = currency }
    }

    override suspend fun setDistanceUnit(unit: String) {
        context.hopShareDataStore.edit { it[Keys.DISTANCE_UNIT] = unit }
    }

    override suspend fun setPersonalizedAdsConsent(granted: Boolean) {
        context.hopShareDataStore.edit { it[Keys.ADS_CONSENT] = granted }
    }

    override suspend fun clearAllData() {
        context.hopShareDataStore.edit { it.clear() }
    }
}
