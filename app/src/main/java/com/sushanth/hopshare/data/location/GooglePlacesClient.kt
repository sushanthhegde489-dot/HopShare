package com.sushanth.hopshare.data.location

import com.sushanth.hopshare.domain.model.LocationPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Google Places API (New): the same place data as Google Maps (shops, apartments, offices, gates...).
 *
 * Search uses Autocomplete, which returns names but no coordinates; [details] fetches the location of the place the
 * user picks. Both calls carry the same session token, so Google bills the typing as one session ending in a single
 * Place Details (Essentials: location only) request.
 *
 * [androidPackage] and [androidCertSha1] are sent so the API key can be restricted to this Android app.
 */
class GooglePlacesClient(
    private val apiKey: String,
    private val androidPackage: String = "",
    private val androidCertSha1: String = "",
    private val http: HttpTransport = UrlConnectionTransport,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    fun interface HttpTransport {
        /** [body] null -> GET. Returns the response body; throws IOException on network or HTTP errors. */
        fun request(url: String, body: String?, headers: Map<String, String>): String
    }

    /** Throws IOException when Google is unreachable or rejects the key. */
    suspend fun autocomplete(
        query: String,
        near: LocationPoint?,
        sessionToken: String
    ): List<SearchResultItem> = withContext(ioDispatcher) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        val json = http.request(AUTOCOMPLETE_URL, autocompleteBody(trimmed, near, sessionToken), headers())
        coroutineContext.ensureActive()
        parseAutocomplete(json)
    }

    /** Coordinates of [placeId]. Throws IOException when unreachable; null when Google returns no location. */
    suspend fun details(placeId: String, sessionToken: String): Pair<Double, Double>? = withContext(ioDispatcher) {
        val url = "$DETAILS_URL${URLEncoder.encode(placeId, "UTF-8")}" +
            "?sessionToken=${URLEncoder.encode(sessionToken, "UTF-8")}"
        val json = http.request(url, null, headers() + ("X-Goog-FieldMask" to "location"))
        coroutineContext.ensureActive()
        parseDetails(json)
    }

    private fun headers(): Map<String, String> = buildMap {
        put("X-Goog-Api-Key", apiKey)
        if (androidPackage.isNotBlank()) put("X-Android-Package", androidPackage)
        if (androidCertSha1.isNotBlank()) put("X-Android-Cert", androidCertSha1)
    }

    companion object {
        private const val AUTOCOMPLETE_URL = "https://places.googleapis.com/v1/places:autocomplete"
        private const val DETAILS_URL = "https://places.googleapis.com/v1/places/"
        private const val DEFAULT_LAT = 12.9716
        private const val DEFAULT_LON = 77.5946
        private const val BIAS_RADIUS_METERS = 50_000.0 // API maximum
        private const val TIMEOUT_MS = 5000

        internal fun autocompleteBody(query: String, near: LocationPoint?, sessionToken: String): String {
            val lat = near?.latitude ?: DEFAULT_LAT
            val lon = near?.longitude ?: DEFAULT_LON
            val point = JSONObject().put("latitude", lat).put("longitude", lon)
            return JSONObject()
                .put("input", query)
                .put("sessionToken", sessionToken)
                .put("languageCode", "en")
                .put("includedRegionCodes", JSONArray().put("in"))
                .put(
                    "locationBias",
                    JSONObject().put("circle", JSONObject().put("center", point).put("radius", BIAS_RADIUS_METERS))
                )
                // origin makes Google return each place's distance from the pickup.
                .put("origin", JSONObject(point.toString()))
                .toString()
        }

        fun parseAutocomplete(json: String): List<SearchResultItem> {
            if (json.isBlank()) return emptyList()
            val results = mutableListOf<SearchResultItem>()
            try {
                val suggestions = JSONObject(json).optJSONArray("suggestions") ?: return emptyList()
                for (i in 0 until suggestions.length()) {
                    val prediction = suggestions.optJSONObject(i)?.optJSONObject("placePrediction") ?: continue
                    val placeId = prediction.optString("placeId", "").trim()
                    if (placeId.isEmpty()) continue
                    val structured = prediction.optJSONObject("structuredFormat")
                    val fullText = prediction.optJSONObject("text")?.optString("text", "")?.trim().orEmpty()
                    val name = structured?.optJSONObject("mainText")?.optString("text", "")?.trim()
                        ?.takeIf { it.isNotEmpty() } ?: fullText.substringBefore(',').trim()
                    if (name.isEmpty()) continue
                    val address = structured?.optJSONObject("secondaryText")?.optString("text", "")?.trim()
                        ?.takeIf { it.isNotEmpty() } ?: fullText.substringAfter(',', "").trim()
                    val types = prediction.optJSONArray("types")?.let { arr ->
                        (0 until arr.length()).mapNotNull { arr.optString(it, null) }
                    }.orEmpty()
                    val distance = if (prediction.has("distanceMeters")) {
                        prediction.optDouble("distanceMeters", Double.NaN).takeUnless { it.isNaN() }
                    } else {
                        null
                    }
                    results.add(
                        SearchResultItem(
                            // Coordinates are unknown until the place is picked; see PlacesSearchService.resolve.
                            location = LocationPoint(Double.NaN, Double.NaN, name, address),
                            isVerifiedPlace = true,
                            categoryLabel = categoryFor(types, name),
                            placeId = placeId,
                            distanceMeters = distance
                        )
                    )
                }
            } catch (_: Exception) {
                return emptyList()
            }
            return results
        }

        fun parseDetails(json: String): Pair<Double, Double>? = try {
            val location = JSONObject(json).optJSONObject("location")
            val lat = location?.optDouble("latitude", Double.NaN) ?: Double.NaN
            val lon = location?.optDouble("longitude", Double.NaN) ?: Double.NaN
            if (lat.isNaN() || lon.isNaN()) null else lat to lon
        } catch (_: Exception) {
            null
        }

        /** Maps Google place types to the labels (and icons) the search screen already uses. */
        fun categoryFor(types: List<String>, name: String): String {
            val t = types.toSet()
            val hasMetro = name.contains("Metro", ignoreCase = true)
            return when {
                "subway_station" in t || ("transit_station" in t && hasMetro) -> "Metro Station"
                "train_station" in t || "railway_station" in t -> "Railway Station"
                "bus_station" in t || "bus_stop" in t -> "Bus Stop"
                "transit_station" in t -> "Transit Hub"
                "airport" in t -> "Airport"
                "shopping_mall" in t || "department_store" in t || "market" in t -> "Shopping"
                "hospital" in t || "doctor" in t || "medical_clinic" in t -> "Hospital"
                "restaurant" in t || "cafe" in t || "food" in t || "bakery" in t -> "Food"
                name.contains("Tech Park", ignoreCase = true) || name.contains("IT Park", ignoreCase = true) -> "Tech Park"
                "park" in t -> "Park"
                t.any { it == "locality" || it.startsWith("sublocality") || it == "neighborhood" || it == "political" } -> "Area"
                "route" in t -> "Street"
                else -> "Place"
            }
        }
    }

    private object UrlConnectionTransport : HttpTransport {
        override fun request(url: String, body: String?, headers: Map<String, String>): String {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = if (body != null) "POST" else "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                if (body != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                }
            }
            try {
                if (body != null) connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    // Never put the URL or key in the message; it can end up in logs.
                    throw IOException("Google Places HTTP $code")
                }
                return connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }
    }
}
