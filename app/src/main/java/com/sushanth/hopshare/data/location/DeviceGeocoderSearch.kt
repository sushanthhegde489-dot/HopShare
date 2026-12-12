package com.sushanth.hopshare.data.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.sushanth.hopshare.domain.model.LocationPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Free, keyless place search through Android's built-in [Geocoder]. On phones with Google Play services it is backed
 * by Google's geocoder, so it finds many shops, apartments and offices that OpenStreetMap (Photon) lacks.
 * Returns fewer results than an autocomplete API, so it is merged with Photon rather than replacing it.
 */
class DeviceGeocoderSearch(context: Context) {

    private val appContext = context.applicationContext

    val isAvailable: Boolean
        get() = Geocoder.isPresent()

    /** Throws IOException when the geocoder service is unreachable. Empty when unavailable or nothing found. */
    suspend fun search(query: String, near: LocationPoint?): List<SearchResultItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || !isAvailable) return emptyList()
        val geocoder = Geocoder(appContext, Locale.ENGLISH)
        val fullQuery = withCityHint(trimmed)
        val addresses = withTimeoutOrNull(TIMEOUT_MS) { lookup(geocoder, fullQuery) } ?: return emptyList()
        return addresses.mapNotNull { address ->
            if (!address.hasLatitude() || !address.hasLongitude()) return@mapNotNull null
            toResult(
                featureName = address.featureName,
                addressLine = address.getAddressLine(0),
                subLocality = address.subLocality,
                locality = address.locality,
                postalCode = address.postalCode,
                latitude = address.latitude,
                longitude = address.longitude
            )
        }.filter { PhotonGeocoder.resembles(it, trimmed) }
    }

    private suspend fun lookup(geocoder: Geocoder, query: String): List<Address> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocationName(
                    query, MAX_RESULTS, MIN_LAT, MIN_LON, MAX_LAT, MAX_LON,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            if (cont.isActive) cont.resume(addresses)
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resumeWithException(IOException(errorMessage ?: "Geocoder error"))
                        }
                    }
                )
            }
        } else {
            runInterruptible(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, MAX_RESULTS, MIN_LAT, MIN_LON, MAX_LAT, MAX_LON).orEmpty()
            }
        }

    companion object {
        private const val MAX_RESULTS = 5
        private const val TIMEOUT_MS = 4000L
        // Same Bengaluru box as Photon.
        private const val MIN_LAT = 12.65
        private const val MIN_LON = 77.25
        private const val MAX_LAT = 13.35
        private const val MAX_LON = 77.95

        private val PLUS_CODE = Regex("^[23456789CFGHJMPQRVWX]{4,8}\\+[23456789CFGHJMPQRVWX]{0,3}$", RegexOption.IGNORE_CASE)
        private val CITY_WORDS = listOf("bengaluru", "bangalore", "karnataka")
        private val BROAD_AREAS = setOf("bengaluru", "bangalore", "karnataka", "india", "bengaluru urban")

        /** "Forum mall" -> "Forum mall, Bengaluru" so the geocoder doesn't jump to a namesake in another city. */
        internal fun withCityHint(query: String): String =
            if (CITY_WORDS.any { query.contains(it, ignoreCase = true) }) query else "$query, Bengaluru"

        /**
         * Builds a result from the geocoder's fields. featureName is the place name for businesses but can be a
         * house number, postcode or plus code; in those cases the first useful part of the address line is used.
         */
        internal fun toResult(
            featureName: String?,
            addressLine: String?,
            subLocality: String?,
            locality: String?,
            postalCode: String?,
            latitude: Double,
            longitude: Double
        ): SearchResultItem? {
            val lineParts = addressLine.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }
            fun useful(part: String?): Boolean {
                val p = part?.trim().orEmpty()
                return p.isNotEmpty() && p.any { it.isLetter() } && !PLUS_CODE.matches(p) &&
                    !p.equals(postalCode, ignoreCase = true)
            }
            val name = featureName?.trim()?.takeIf(::useful)
                ?: lineParts.firstOrNull { part ->
                    useful(part) && !PLUS_CODE.matches(part.substringBefore(' ')) &&
                        part.lowercase(Locale.ROOT) !in BROAD_AREAS && !part.equals(locality, ignoreCase = true) &&
                        (postalCode.isNullOrBlank() || !part.contains(postalCode))
                }
                ?: subLocality?.takeIf(::useful)
                ?: locality?.takeIf(::useful)
                ?: return null
            val address = lineParts
                .filterNot { it.equals(name, ignoreCase = true) || it.equals("India", ignoreCase = true) || PLUS_CODE.matches(it.substringBefore(' ')) }
                .take(3)
                .joinToString(", ")
                .ifEmpty { listOfNotNull(subLocality, locality).joinToString(", ").ifEmpty { "Bengaluru" } }
            return SearchResultItem(
                location = LocationPoint(latitude, longitude, name, address),
                isVerifiedPlace = true,
                categoryLabel = if (name.equals(subLocality, true) || name.equals(locality, true)) "Area" else "Place"
            )
        }
    }
}
