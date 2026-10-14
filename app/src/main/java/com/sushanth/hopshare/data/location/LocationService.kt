package com.sushanth.hopshare.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.sushanth.hopshare.domain.model.LocationPoint
import kotlinx.coroutines.suspendCancellableCoroutine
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
    private val context: Context
) : LocationService {

    private val locationManager by lazy {
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    }

    private val fusedLocationClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    override fun hasLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineGranted || coarseGranted
    }

    override fun isLocationEnabled(): Boolean {
        val lm = locationManager ?: return false
        return try {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                    lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun getCurrentLocation(): LocationPoint? {
        if (!hasLocationPermission()) {
            return null
        }

        // 1. Try Play Services FusedLocationProviderClient first
        try {
            val fusedResult = getFusedLocation()
            if (fusedResult != null) {
                return fusedResult
            }
        } catch (e: Exception) {
            // Fall back to LocationManager
        }

        // 2. Fall back to native Android LocationManager (works without Google Play services)
        return getSystemLocation()
    }

    @Suppress("MissingPermission")
    private suspend fun getFusedLocation(): LocationPoint? = suspendCancellableCoroutine { continuation ->
        try {
            val cts = CancellationTokenSource()
            continuation.invokeOnCancellation { cts.cancel() }

            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { location: Location? ->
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
                        // Try last known location
                        fusedLocationClient.lastLocation
                            .addOnSuccessListener { lastLoc: Location? ->
                                if (lastLoc != null) {
                                    continuation.resume(
                                        LocationPoint(
                                            latitude = lastLoc.latitude,
                                            longitude = lastLoc.longitude,
                                            name = "Current Location",
                                            address = "Last Known GPS Location"
                                        )
                                    )
                                } else {
                                    continuation.resume(null)
                                }
                            }
                            .addOnFailureListener {
                                continuation.resume(null)
                            }
                    }
                }
                .addOnFailureListener {
                    continuation.resume(null)
                }
        } catch (e: Exception) {
            continuation.resume(null)
        }
    }

    @Suppress("MissingPermission")
    private suspend fun getSystemLocation(): LocationPoint? = suspendCancellableCoroutine { continuation ->
        val lm = locationManager
        if (lm == null) {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }

        try {
            // Check last known locations first
            val gpsLocation = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val networkLocation = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)

            val bestLocation = when {
                gpsLocation != null && networkLocation != null -> {
                    if (gpsLocation.time > networkLocation.time) gpsLocation else networkLocation
                }
                gpsLocation != null -> gpsLocation
                networkLocation != null -> networkLocation
                else -> null
            }

            if (bestLocation != null) {
                continuation.resume(
                    LocationPoint(
                        latitude = bestLocation.latitude,
                        longitude = bestLocation.longitude,
                        name = "Current Location",
                        address = "Device Location"
                    )
                )
                return@suspendCancellableCoroutine
            }

            // Single update request fallback
            val listener = object : LocationListener {
                override fun onLocationChanged(loc: Location) {
                    lm.removeUpdates(this)
                    if (continuation.isActive) {
                        continuation.resume(
                            LocationPoint(
                                latitude = loc.latitude,
                                longitude = loc.longitude,
                                name = "Current Location",
                                address = "Device Location"
                            )
                        )
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }

            continuation.invokeOnCancellation {
                try {
                    lm.removeUpdates(listener)
                } catch (e: Exception) {
                    // Ignore
                }
            }

            val provider = if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                LocationManager.GPS_PROVIDER
            } else if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                LocationManager.NETWORK_PROVIDER
            } else {
                null
            }

            if (provider != null) {
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            } else {
                continuation.resume(null)
            }
        } catch (e: Exception) {
            continuation.resume(null)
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
