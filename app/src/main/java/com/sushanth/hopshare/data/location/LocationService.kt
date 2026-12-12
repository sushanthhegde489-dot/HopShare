package com.sushanth.hopshare.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.sushanth.hopshare.domain.model.LocationPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Service boundary for device location retrieval, permission queries, and GPS status.
 */
interface LocationService {
    fun hasLocationPermission(): Boolean
    suspend fun getCurrentLocation(): LocationPoint?
    fun isLocationEnabled(): Boolean
}

class DefaultLocationService(
    context: Context
) : LocationService {

    companion object {
        private const val LOCATION_TIMEOUT_MS = 8_000L
        private const val MAX_CACHED_LOCATION_AGE_MS = 5 * 60 * 1_000L // 5 minutes
    }

    private val appContext: Context = context.applicationContext ?: context

    private val locationManager by lazy {
        appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    }

    private val fusedLocationClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(appContext)
    }

    override fun hasLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineGranted || coarseGranted
    }

    override fun isLocationEnabled(): Boolean {
        val lm = locationManager ?: return false
        return try {
            LocationManagerCompat.isLocationEnabled(lm)
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun getCurrentLocation(): LocationPoint? {
        if (!hasLocationPermission()) {
            return null
        }

        // 1. Try Play Services FusedLocationProviderClient with bounded timeout to protect battery
        try {
            val fusedResult = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
                getFusedLocation()
            }
            if (fusedResult != null) {
                return fusedResult
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Fall back to LocationManager
        }

        // 2. Fall back to native Android LocationManager with bounded timeout
        return try {
            withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
                getSystemLocation()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun isLocationFresh(location: Location): Boolean {
        val ageMs = System.currentTimeMillis() - location.time
        return ageMs in 0..MAX_CACHED_LOCATION_AGE_MS
    }

    @Suppress("MissingPermission")
    private suspend fun getFusedLocation(): LocationPoint? = suspendCancellableCoroutine { continuation ->
        val cts = CancellationTokenSource()
        continuation.invokeOnCancellation { cts.cancel() }

        try {
            // Use balanced power accuracy when only coarse permission is granted, high accuracy when fine is granted
            val fineGranted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val priority = if (fineGranted) {
                Priority.PRIORITY_HIGH_ACCURACY
            } else {
                Priority.PRIORITY_BALANCED_POWER_ACCURACY
            }

            fusedLocationClient.getCurrentLocation(priority, cts.token)
                .addOnSuccessListener { location: Location? ->
                    if (!continuation.isActive) return@addOnSuccessListener
                    if (location != null) {
                        continuation.resume(
                            LocationPoint(
                                latitude = location.latitude,
                                longitude = location.longitude,
                                name = "Current Location",
                                address = "GPS Verified Location"
                            )
                        )
                    } else {
                        // Try last known location if fresh
                        fusedLocationClient.lastLocation
                            .addOnSuccessListener { lastLoc: Location? ->
                                if (!continuation.isActive) return@addOnSuccessListener
                                if (lastLoc != null && isLocationFresh(lastLoc)) {
                                    continuation.resume(
                                        LocationPoint(
                                            latitude = lastLoc.latitude,
                                            longitude = lastLoc.longitude,
                                            name = "Current Location",
                                            address = "Recent GPS Location"
                                        )
                                    )
                                } else {
                                    continuation.resume(null)
                                }
                            }
                            .addOnFailureListener {
                                if (continuation.isActive) continuation.resume(null)
                            }
                    }
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(null)
                }
        } catch (_: Exception) {
            cts.cancel()
            if (continuation.isActive) continuation.resume(null)
        }
    }

    @Suppress("MissingPermission")
    private suspend fun getSystemLocation(): LocationPoint? = suspendCancellableCoroutine { continuation ->
        val lm = locationManager
        if (lm == null) {
            if (continuation.isActive) continuation.resume(null)
            return@suspendCancellableCoroutine
        }

        try {
            // Check fresh last known locations first to avoid spinning up GPS hardware unnecessarily
            val gpsLocation = if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.takeIf { isLocationFresh(it) }
            } else null
            val networkLocation = if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)?.takeIf { isLocationFresh(it) }
            } else null

            val bestLocation = when {
                gpsLocation != null && networkLocation != null -> {
                    if (gpsLocation.time > networkLocation.time) gpsLocation else networkLocation
                }
                gpsLocation != null -> gpsLocation
                networkLocation != null -> networkLocation
                else -> null
            }

            if (bestLocation != null) {
                if (continuation.isActive) {
                    continuation.resume(
                        LocationPoint(
                            latitude = bestLocation.latitude,
                            longitude = bestLocation.longitude,
                            name = "Current Location",
                            address = "Device Location"
                        )
                    )
                }
                return@suspendCancellableCoroutine
            }

            val provider = when {
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                else -> null
            }

            if (provider == null) {
                if (continuation.isActive) continuation.resume(null)
                return@suspendCancellableCoroutine
            }

            val cancellationSignal = CancellationSignal()
            continuation.invokeOnCancellation {
                cancellationSignal.cancel()
            }

            LocationManagerCompat.getCurrentLocation(
                lm,
                provider,
                cancellationSignal,
                ContextCompat.getMainExecutor(appContext)
            ) { loc: Location? ->
                if (!continuation.isActive) return@getCurrentLocation
                if (loc != null) {
                    continuation.resume(
                        LocationPoint(
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            name = "Current Location",
                            address = "Device Location"
                        )
                    )
                } else {
                    continuation.resume(null)
                }
            }
        } catch (_: Exception) {
            if (continuation.isActive) continuation.resume(null)
        }
    }
}

/**
 * No-op fallback location service for offline or test environments.
 */
class NoOpLocationService(
    private val stubLocation: LocationPoint? = null,
    private val hasPermission: Boolean = false
) : LocationService {
    override fun hasLocationPermission(): Boolean = hasPermission
    override suspend fun getCurrentLocation(): LocationPoint? = stubLocation
    override fun isLocationEnabled(): Boolean = stubLocation != null
}
