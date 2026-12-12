package com.sushanth.hopshare.data.location

import com.sushanth.hopshare.domain.model.LocationPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

class PhotonGeocoder(
    private val httpGet: (url: String) -> String = ::defaultHttpGet
) {
    /** Throws IOException when Photon is unreachable. */
    suspend fun search(
        query: String,
        near: LocationPoint? = null,
        limit: Int = 12
    ): List<SearchResultItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        val lat = near?.latitude ?: DEFAULT_LAT
        val lon = near?.longitude ?: DEFAULT_LON
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        // zoom + low location_bias_scale make Photon favour places near the pickup over far-off prominent ones.
        val url = "https://photon.komoot.io/api/?q=$encoded&limit=$limit&lang=en&lat=$lat&lon=$lon" +
            "&zoom=14&location_bias_scale=0.2&bbox=$BENGALURU_BBOX"
        val json = httpGet(url)
        coroutineContext.ensureActive()
        parseSearch(json).filter { resembles(it, trimmed) }
    }

    /** Null when unreachable or nothing found. Keeps the input coordinates. */
    suspend fun reverse(location: LocationPoint): LocationPoint? = withContext(Dispatchers.IO) {
        val url = "https://photon.komoot.io/reverse?lat=${location.latitude}&lon=${location.longitude}&lang=en&limit=1"
        val json = try {
            httpGet(url)
        } catch (_: IOException) {
            return@withContext null
        }
        coroutineContext.ensureActive()
        parseReverse(json, location)
    }

    companion object {
        private const val DEFAULT_LAT = 12.9716
        private const val DEFAULT_LON = 77.5946
        private const val BENGALURU_BBOX = "77.25,12.65,77.95,13.35"
        private const val TIMEOUT_MS = 4000
        private const val USER_AGENT = "HopShare-Android/1.0 (com.sushanth.hopshare)"

        /**
         * Drop results whose name and address share nothing with the query (location bias can pull in unrelated
         * nearby places). Lenient on purpose: a word's first 3 letters are enough, so typos still match.
         */
        internal fun resembles(item: SearchResultItem, query: String): Boolean {
            val haystack = "${item.location.name} ${item.location.address}".lowercase()
            val words = query.lowercase().split(Regex("\\s+")).filter { it.length >= 2 }
            if (words.isEmpty()) return true
            return words.any { haystack.contains(it.take(3)) }
        }

        private val RAILWAY_STOP_VALUES = setOf("station", "halt", "subway_entrance", "tram_stop")

        private fun defaultHttpGet(url: String): String {
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
            }
            try {
                val code = connection.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    throw IOException("Photon HTTP $code for $url")
                }
                return connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }

        fun parseSearch(json: String): List<SearchResultItem> {
            if (json.isBlank()) return emptyList()
            val results = mutableListOf<SearchResultItem>()
            try {
                val root = JSONObject(json)
                val features = root.optJSONArray("features") ?: return emptyList()
                for (i in 0 until features.length()) {
                    val feature = features.optJSONObject(i) ?: continue
                    val geometry = feature.optJSONObject("geometry") ?: continue
                    val coordinates = geometry.optJSONArray("coordinates") ?: continue
                    if (coordinates.length() < 2) continue
                    val lon = coordinates.optDouble(0, Double.NaN)
                    val lat = coordinates.optDouble(1, Double.NaN)
                    if (lat.isNaN() || lon.isNaN()) continue

                    val props = feature.optJSONObject("properties") ?: JSONObject()
                    val name = extractName(props) ?: continue
                    val address = extractAddress(props, name)
                    val category = categoryFor(
                        osmKey = props.optNonBlank("osm_key"),
                        osmValue = props.optNonBlank("osm_value"),
                        name = name
                    )

                    results.add(
                        SearchResultItem(
                            location = LocationPoint(
                                latitude = lat,
                                longitude = lon,
                                name = name,
                                address = address
                            ),
                            isVerifiedPlace = true,
                            categoryLabel = category
                        )
                    )
                }
            } catch (_: Exception) {
                return emptyList()
            }
            return results
        }

        fun parseReverse(json: String, at: LocationPoint): LocationPoint? {
            if (json.isBlank()) return null
            try {
                val root = JSONObject(json)
                val features = root.optJSONArray("features") ?: return null
                for (i in 0 until features.length()) {
                    val feature = features.optJSONObject(i) ?: continue
                    val props = feature.optJSONObject("properties") ?: continue
                    val name = extractName(props) ?: continue
                    val address = extractAddress(props, name)
                    return LocationPoint(
                        latitude = at.latitude,
                        longitude = at.longitude,
                        name = name,
                        address = address
                    )
                }
            } catch (_: Exception) {
                return null
            }
            return null
        }

        fun categoryFor(osmKey: String?, osmValue: String?, name: String): String {
            val key = osmKey?.trim()?.lowercase(Locale.ROOT)
            val value = osmValue?.trim()?.lowercase(Locale.ROOT)
            val hasMetro = name.contains("Metro", ignoreCase = true)
            val isRailwayStop = key == "railway" && value in RAILWAY_STOP_VALUES

            return when {
                isRailwayStop || hasMetro -> if (hasMetro) "Metro Station" else "Railway Station"
                (key == "highway" && value == "bus_stop") ||
                    (key == "amenity" && value == "bus_station") -> "Bus Stop"
                key == "aeroway" -> "Airport"
                (key == "shop" && (value == "mall" || value == "department_store")) ||
                    (key == "amenity" && value == "marketplace") -> "Shopping"
                key == "amenity" && (value == "hospital" || value == "clinic") -> "Hospital"
                key == "amenity" && (value == "restaurant" || value == "cafe" || value == "fast_food") -> "Food"
                name.contains("Tech Park", ignoreCase = true) ||
                    name.contains("IT Park", ignoreCase = true) -> "Tech Park"
                key == "leisure" && (value == "park" || value == "garden") -> "Park"
                key == "place" || key == "boundary" -> "Area"
                key == "highway" -> "Street"
                else -> "Place"
            }
        }

        private fun extractStreetLine(props: JSONObject): String? {
            val street = props.optNonBlank("street") ?: return null
            val houseNumber = props.optNonBlank("housenumber")
            return if (houseNumber != null) "$houseNumber $street" else street
        }

        private fun extractName(props: JSONObject): String? =
            props.optNonBlank("name")
                ?: extractStreetLine(props)
                ?: props.optNonBlank("locality")
                ?: props.optNonBlank("district")

        private fun extractAddress(props: JSONObject, name: String): String {
            val streetLine = extractStreetLine(props)
            val locality = props.optNonBlank("locality")
            val district = props.optNonBlank("district")
            val cityOrCounty = props.optNonBlank("city") ?: props.optNonBlank("county")

            val parts = listOfNotNull(streetLine, locality, district, cityOrCounty)
                .filterNot { it.equals(name, ignoreCase = true) }
                .distinctBy { it.lowercase(Locale.ROOT) }
                .take(3)

            return if (parts.isNotEmpty()) parts.joinToString(", ") else "Bengaluru"
        }

        private fun JSONObject.optNonBlank(key: String): String? {
            if (isNull(key)) return null
            return optString(key, "").trim().takeIf { it.isNotEmpty() }
        }
    }
}
