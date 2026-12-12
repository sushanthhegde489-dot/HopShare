package com.sushanth.hopshare.data.location

import android.content.Context
import com.sushanth.hopshare.domain.model.LocationPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.io.IOException
import java.util.UUID

data class SearchResultItem(
    val location: LocationPoint,
    val isVerifiedPlace: Boolean,
    val categoryLabel: String = "Transit Hub",
    /** Google place id. Set only on Google results, whose coordinates are fetched on selection (see resolve). */
    val placeId: String? = null,
    /** Distance from the pickup as reported by the search provider, when known. */
    val distanceMeters: Double? = null
) {
    val needsResolve: Boolean
        get() = placeId != null && (location.latitude.isNaN() || location.longitude.isNaN())
}

interface PlacesSearchService {
    /** Instant offline matches from the curated list; blank query -> popular hubs. */
    fun searchLocal(query: String): List<SearchResultItem>

    /** Online results only. Throws IOException when unreachable. Empty when no online geocoder. */
    suspend fun searchOnline(query: String, near: LocationPoint? = null): List<SearchResultItem>

    /** searchLocal + searchOnline merged; online failure -> local only. Never invents places. */
    suspend fun searchPlaces(
        query: String,
        categoryFilter: String? = null,
        near: LocationPoint? = null
    ): List<SearchResultItem>

    /**
     * The picked result with real coordinates. Results that already have coordinates come back unchanged.
     * Null when the coordinates can't be fetched (offline); the caller should keep the screen open.
     */
    suspend fun resolve(item: SearchResultItem): LocationPoint? =
        item.location.takeUnless { item.needsResolve }

    suspend fun reverseGeocode(location: LocationPoint): LocationPoint? = null
    fun getPopularHubs(): List<SearchResultItem>
    fun getRecentSearches(): List<LocationPoint>
    fun addRecentSearch(location: LocationPoint)
    fun clearRecentSearches()

    /** Closest known place to [location], used to label a dropped map pin. Null when nothing is known. */
    fun nearestPlace(location: LocationPoint): SearchResultItem? = null

    companion object {
        private const val DEDUPE_DISTANCE_METERS = 1500.0
        private const val LOCAL_CAP_WHEN_ONLINE = 3

        /** Merge [local] then [online], dropping online items whose name equals (ignore case) an earlier item's
         *  name AND lie within 1500 m of it (or have no coordinates yet). Local items capped at 3 when online is
         *  non-empty. */
        fun merge(local: List<SearchResultItem>, online: List<SearchResultItem>): List<SearchResultItem> {
            if (online.isEmpty()) return local
            return appendDistinct(local.take(LOCAL_CAP_WHEN_ONLINE), online)
        }

        /** [first] followed by the items of [second] that aren't the same place (see [merge]). */
        fun appendDistinct(first: List<SearchResultItem>, second: List<SearchResultItem>): List<SearchResultItem> {
            val merged = first.toMutableList()
            for (candidate in second) {
                val isDuplicate = merged.any { existing ->
                    existing.location.name.equals(candidate.location.name, ignoreCase = true) &&
                        (candidate.needsResolve || existing.needsResolve ||
                            existing.location.distanceToMeters(candidate.location) <= DEDUPE_DISTANCE_METERS)
                }
                if (!isDuplicate) {
                    merged.add(candidate)
                }
            }
            return merged
        }
    }
}

/**
 * Search order: curated hubs (instant, offline), then online results:
 * - Google Places when a key is configured (paid beyond Google's free monthly usage);
 * - otherwise, or if Google fails, the free sources together: the phone's built-in geocoder ([deviceSearch], backed
 *   by Google on Play-services phones, no key) first, then Photon (OpenStreetMap) for more matches.
 */
class DefaultPlacesSearchService(
    private val context: Context? = null,
    private val geocoder: PhotonGeocoder? = PhotonGeocoder(),
    private val googlePlaces: GooglePlacesClient? = null,
    private val deviceSearch: (suspend (query: String, near: LocationPoint?) -> List<SearchResultItem>)? = null
) : PlacesSearchService {

    companion object {
        const val POPULAR_HUB_COUNT = 10
        private const val MAX_RECENT_LOCATIONS = 10
        private const val PREFS_NAME = "hopshare_places"
        private const val KEY_RECENTS = "recents"
    }

    /** One Google session per search: many autocomplete calls, ended by the Place Details of the chosen result. */
    @Volatile
    private var sessionToken: String? = null

    private fun currentSessionToken(): String =
        sessionToken ?: synchronized(this) { sessionToken ?: UUID.randomUUID().toString().also { sessionToken = it } }

    private val recentLocations = mutableListOf<LocationPoint>()
    private var recentsLoaded = false

    private val allPlaces = listOf(
        // Metro & Transit Hubs
        SearchResultItem(
            LocationPoint(12.9716, 77.5946, "MG Road Metro Station", "Mahatma Gandhi Rd, Bengaluru, Karnataka 560001"),
            isVerifiedPlace = true,
            categoryLabel = "Metro Station"
        ),
        SearchResultItem(
            LocationPoint(12.9784, 77.6408, "Indiranagar Metro Station", "100 Feet Rd, Indiranagar, Bengaluru, Karnataka 560038"),
            isVerifiedPlace = true,
            categoryLabel = "Metro Station"
        ),
        SearchResultItem(
            LocationPoint(12.9767, 77.5713, "KSR Bengaluru Railway Station (Majestic)", "Kempegowda Station Road, Bengaluru 560023"),
            isVerifiedPlace = true,
            categoryLabel = "Railway Station"
        ),
        SearchResultItem(
            LocationPoint(13.1986, 77.7066, "Kempegowda International Airport (BLR)", "KIAL Rd, Devanahalli, Bengaluru 560300"),
            isVerifiedPlace = true,
            categoryLabel = "Airport"
        ),
        SearchResultItem(
            LocationPoint(12.9177, 77.6238, "Silk Board Junction", "Hosur Rd, BTM Layout, Bengaluru 560068"),
            isVerifiedPlace = true,
            categoryLabel = "Transit Hub"
        ),
        SearchResultItem(
            LocationPoint(12.9389, 77.6970, "Marathahalli Innovative Multiplex Stop", "Outer Ring Rd, Marathahalli, Bengaluru 560037"),
            isVerifiedPlace = true,
            categoryLabel = "Transit Hub"
        ),

        // Tech Parks & Corporate Hubs
        SearchResultItem(
            LocationPoint(12.9698, 77.7500, "ITPL Main Gate, Whitefield", "International Tech Park, Whitefield, Bengaluru 560066"),
            isVerifiedPlace = true,
            categoryLabel = "Tech Park"
        ),
        SearchResultItem(
            LocationPoint(12.9260, 77.6834, "EcoSpace Business Park, Bellandur", "Outer Ring Rd, Bellandur, Bengaluru 560103"),
            isVerifiedPlace = true,
            categoryLabel = "Tech Park"
        ),
        SearchResultItem(
            LocationPoint(13.0458, 77.6266, "Embassy Manyata Tech Park", "Nagavara, Hebbal Outer Ring Rd, Bengaluru 560045"),
            isVerifiedPlace = true,
            categoryLabel = "Tech Park"
        ),
        SearchResultItem(
            LocationPoint(12.9350, 77.6930, "Prestige Tech Park", "Kadubeesanahalli, Outer Ring Rd, Bengaluru 560103"),
            isVerifiedPlace = true,
            categoryLabel = "Tech Park"
        ),
        SearchResultItem(
            LocationPoint(12.8452, 77.6602, "Electronic City Phase 1 Infosys Campus", "Hosur Rd, Electronic City, Bengaluru 560100"),
            isVerifiedPlace = true,
            categoryLabel = "Tech Park"
        ),
        SearchResultItem(
            LocationPoint(12.9815, 77.6530, "Bagmane Tech Park", "CV Raman Nagar, Bengaluru 560093"),
            isVerifiedPlace = true,
            categoryLabel = "Tech Park"
        ),

        // Shopping Malls & Commercial Hubs
        SearchResultItem(
            LocationPoint(12.9352, 77.6245, "Koramangala 5th Block Sony World", "80 Feet Rd, Koramangala, Bengaluru 560095"),
            isVerifiedPlace = true,
            categoryLabel = "Commercial Hub"
        ),
        SearchResultItem(
            LocationPoint(12.9279, 77.6271, "Nexus Koramangala Mall", "Hosur Rd, Koramangala, Bengaluru 560095"),
            isVerifiedPlace = true,
            categoryLabel = "Shopping Mall"
        ),
        SearchResultItem(
            LocationPoint(12.9958, 77.6964, "Phoenix Marketcity", "Whitefield Rd, Mahadevapura, Bengaluru 560048"),
            isVerifiedPlace = true,
            categoryLabel = "Shopping Mall"
        ),
        SearchResultItem(
            LocationPoint(13.0112, 77.5550, "Orion Mall Rajajinagar", "Dr Rajkumar Rd, Rajajinagar, Bengaluru 560055"),
            isVerifiedPlace = true,
            categoryLabel = "Shopping Mall"
        ),
        SearchResultItem(
            LocationPoint(12.9719, 77.5958, "UB City Vittal Mallya Road", "Vittal Mallya Rd, Bengaluru 560001"),
            isVerifiedPlace = true,
            categoryLabel = "Commercial Hub"
        ),

        // Popular Neighborhoods
        SearchResultItem(
            LocationPoint(12.9116, 77.6446, "HSR Layout Sector 1 BDA Complex", "27th Main Rd, HSR Layout, Bengaluru 560102"),
            isVerifiedPlace = true,
            categoryLabel = "Neighborhood"
        ),
        SearchResultItem(
            LocationPoint(12.9250, 77.5838, "Jayanagar 4th Block Complex", "4th Block, Jayanagar, Bengaluru 560041"),
            isVerifiedPlace = true,
            categoryLabel = "Neighborhood"
        ),
        SearchResultItem(
            LocationPoint(12.9081, 77.5900, "JP Nagar 6th Phase", "15th Cross Rd, JP Nagar, Bengaluru 560078"),
            isVerifiedPlace = true,
            categoryLabel = "Neighborhood"
        ),
        SearchResultItem(
            LocationPoint(13.0030, 77.5700, "Malleshwaram 8th Cross", "Sampige Rd, Malleshwaram, Bengaluru 560003"),
            isVerifiedPlace = true,
            categoryLabel = "Neighborhood"
        ),
        SearchResultItem(
            LocationPoint(13.0358, 77.5970, "Hebbal Flyover Junction", "Bellary Rd, Hebbal, Bengaluru 560024"),
            isVerifiedPlace = true,
            categoryLabel = "Transit Hub"
        )
    )

    override fun searchLocal(query: String): List<SearchResultItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return getPopularHubs()
        }
        val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        return allPlaces.filter { item ->
            val name = item.location.name
            val addr = item.location.address
            val category = item.categoryLabel
            tokens.all { token ->
                name.contains(token, ignoreCase = true) ||
                    addr.contains(token, ignoreCase = true) ||
                    category.contains(token, ignoreCase = true)
            }
        }
    }

    override suspend fun searchOnline(query: String, near: LocationPoint?): List<SearchResultItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        val google = googlePlaces
        if (google != null) {
            try {
                val results = google.autocomplete(trimmed, near, currentSessionToken())
                if (results.isNotEmpty() || (geocoder == null && deviceSearch == null)) return results
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Offline, quota or key problem: fall through to the free sources. Rethrow only when there are none.
                if (geocoder == null && deviceSearch == null) throw (e as? IOException ?: IOException(e))
            }
        }
        return searchFreeSources(trimmed, near)
    }

    /** Device geocoder and Photon in parallel; one failing is fine, both failing means offline (IOException). */
    private suspend fun searchFreeSources(query: String, near: LocationPoint?): List<SearchResultItem> = coroutineScope {
        val device = deviceSearch?.let { search -> async { runCatchingSearch { search(query, near) } } }
        val photon = geocoder?.let { g -> async { runCatchingSearch { g.search(query, near) } } }
        val deviceResult = device?.await()
        val photonResult = photon?.await()
        val outcomes = listOfNotNull(deviceResult, photonResult)
        if (outcomes.isEmpty()) return@coroutineScope emptyList()
        if (outcomes.all { it.isFailure }) {
            val error = outcomes.first().exceptionOrNull()
            throw (error as? IOException ?: IOException(error))
        }
        PlacesSearchService.appendDistinct(
            deviceResult?.getOrNull().orEmpty(),
            photonResult?.getOrNull().orEmpty()
        )
    }

    private inline fun runCatchingSearch(block: () -> List<SearchResultItem>): Result<List<SearchResultItem>> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    override suspend fun resolve(item: SearchResultItem): LocationPoint? {
        if (!item.needsResolve) return item.location
        val google = googlePlaces ?: return null
        val token = currentSessionToken()
        val coordinates = try {
            google.details(item.placeId!!, token)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return null
        }
        sessionToken = null // the session ends with this Place Details call; the next search starts a new one
        val (lat, lon) = coordinates ?: return null
        return item.location.copy(latitude = lat, longitude = lon)
    }

    override suspend fun searchPlaces(
        query: String,
        categoryFilter: String?,
        near: LocationPoint?
    ): List<SearchResultItem> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return allPlaces.filterByCategory(categoryFilter).take(POPULAR_HUB_COUNT)
        }
        val local = searchLocal(trimmed).filterByCategory(categoryFilter)
        val online = try {
            searchOnline(trimmed, near).filterByCategory(categoryFilter)
        } catch (_: IOException) {
            emptyList()
        }
        return PlacesSearchService.merge(local, online)
    }

    override suspend fun reverseGeocode(location: LocationPoint): LocationPoint? =
        try {
            geocoder?.reverse(location)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // Offline, blocked network (SecurityException) or a bad response: keep the unnamed point.
            null
        }

    override fun getPopularHubs(): List<SearchResultItem> = allPlaces.take(POPULAR_HUB_COUNT)

    override fun nearestPlace(location: LocationPoint): SearchResultItem? =
        allPlaces.minByOrNull { it.location.distanceToMeters(location) }

    @Synchronized
    override fun getRecentSearches(): List<LocationPoint> {
        ensureRecentsLoaded()
        return recentLocations.toList()
    }

    @Synchronized
    override fun addRecentSearch(location: LocationPoint) {
        ensureRecentsLoaded()
        recentLocations.removeAll { it.name.equals(location.name, ignoreCase = true) }
        recentLocations.add(0, location)
        while (recentLocations.size > MAX_RECENT_LOCATIONS) {
            recentLocations.removeAt(recentLocations.lastIndex)
        }
        saveRecents()
    }

    @Synchronized
    override fun clearRecentSearches() {
        ensureRecentsLoaded()
        recentLocations.clear()
        saveRecents()
    }

    private fun ensureRecentsLoaded() {
        if (recentsLoaded) return
        recentsLoaded = true
        val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val raw = prefs.getString(KEY_RECENTS, null) ?: return
        for (line in raw.lineSequence()) {
            if (line.isBlank()) continue
            val parts = line.split('\t')
            if (parts.size < 3) continue
            val lat = parts[0].toDoubleOrNull() ?: continue
            val lon = parts[1].toDoubleOrNull() ?: continue
            val name = parts[2].trim()
            if (name.isEmpty()) continue
            val address = if (parts.size >= 4) parts[3] else ""
            if (recentLocations.none { it.name.equals(name, ignoreCase = true) }) {
                recentLocations.add(LocationPoint(lat, lon, name, address))
                if (recentLocations.size >= MAX_RECENT_LOCATIONS) break
            }
        }
    }

    private fun saveRecents() {
        val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
        val serialized = recentLocations.joinToString("\n") { loc ->
            val cleanName = loc.name.sanitizeField()
            val cleanAddress = loc.address.sanitizeField()
            "${loc.latitude}\t${loc.longitude}\t$cleanName\t$cleanAddress"
        }
        prefs.edit().putString(KEY_RECENTS, serialized).apply()
    }

    private fun String.sanitizeField(): String =
        replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')

    private fun List<SearchResultItem>.filterByCategory(categoryFilter: String?): List<SearchResultItem> {
        if (categoryFilter.isNullOrBlank() || categoryFilter.equals("All", ignoreCase = true)) {
            return this
        }
        return filter {
            it.categoryLabel.contains(categoryFilter, ignoreCase = true) ||
                categoryFilter.contains(it.categoryLabel, ignoreCase = true)
        }
    }
}
