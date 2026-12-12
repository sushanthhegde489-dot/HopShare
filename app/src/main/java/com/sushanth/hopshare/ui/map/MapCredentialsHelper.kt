package com.sushanth.hopshare.ui.map

import android.content.Context
import android.content.pm.PackageManager

/**
 * Validates whether a legitimate, non-placeholder Google Maps API key is configured
 * in the application metadata or environment.
 */
object MapCredentialsHelper {

    fun hasValidGoogleMapsKey(context: Context): Boolean {
        return try {
            val appInfo = context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.GET_META_DATA
            )
            val apiKey = appInfo.metaData?.getString("com.google.android.geo.API_KEY")
            !apiKey.isNullOrBlank() &&
                    !apiKey.contains("PLACEHOLDER", ignoreCase = true) &&
                    apiKey.length >= 20
        } catch (e: Exception) {
            false
        }
    }
}
