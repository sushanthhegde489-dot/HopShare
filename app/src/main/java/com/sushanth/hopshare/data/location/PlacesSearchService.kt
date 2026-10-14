package com.sushanth.hopshare.data.location

import com.sushanth.hopshare.domain.model.LocationPoint

data class SearchResultItem(
    val location: LocationPoint,
    val isVerifiedPlace: Boolean,
    val categoryLabel: String = "Transit Hub"
)

interface PlacesSearchService {
    suspend fun searchPlaces(query: String): List<SearchResultItem>
    fun getPopularHubs(): List<SearchResultItem>
    fun getRecentSearches(): List<LocationPoint>
    fun addRecentSearch(location: LocationPoint)
    fun clearRecentSearches()
}

class DefaultPlacesSearchService : PlacesSearchService {

    private val recentLocations = mutableListOf<LocationPoint>()

    private val transitHubs = listOf(
        LocationPoint(
            latitude = 12.9352,
            longitude = 77.6245,
            name = "Koramangala 5th Block",
            address = "80 Feet Rd, Koramangala, Bengaluru, Karnataka 560095"
        ),
        LocationPoint(
            latitude = 12.9716,
            longitude = 77.5946,
            name = "MG Road Metro Station",
            address = "Mahatma Gandhi Rd, Bengaluru, Karnataka 560001"
        ),
        LocationPoint(
            latitude = 12.9784,
            longitude = 77.6408,
            name = "100 Feet Road, Indiranagar",
            address = "100 Feet Rd, Indiranagar, Bengaluru, Karnataka 560038"
        ),
        LocationPoint(
            latitude = 12.9279,
            longitude = 77.6271,
            name = "Forum Mall Koramangala",
            address = "Hosur Rd, Koramangala, Bengaluru, Karnataka 560095"
        ),
        LocationPoint(
            latitude = 12.9698,
            longitude = 77.7500,
            name = "ITPL Main Gate, Whitefield",
            address = "International Tech Park, Whitefield, Bengaluru 560066"
        ),
        LocationPoint(
            latitude = 13.1986,
            longitude = 77.7066,
            name = "Kempegowda International Airport (BLR)",
            address = "KIAL Rd, Devanahalli, Bengaluru, Karnataka 560300"
        ),
        LocationPoint(
            latitude = 12.9116,
            longitude = 77.6446,
            name = "HSR Layout Sector 1",
            address = "27th Main Rd, Sector 1, HSR Layout, Bengaluru 560102"
        ),
        LocationPoint(
            latitude = 12.9767,
            longitude = 77.5713,
            name = "KSR Bengaluru City Railway Station (Majestic)",
            address = "Kempegowda Station Road, Sevashrama, Bengaluru 560023"
        ),
        LocationPoint(
            latitude = 12.9260,
            longitude = 77.6834,
            name = "EcoSpace Business Park, Bellandur",
            address = "Outer Ring Rd, Bellandur, Bengaluru 560103"
        )
    )

    init {
        // Pre-populate initial recent searches
        recentLocations.addAll(transitHubs.take(3))
    }

    override suspend fun searchPlaces(query: String): List<SearchResultItem> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            return getPopularHubs()
        }

        val matches = transitHubs.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                    it.address.contains(trimmed, ignoreCase = true)
        }.map { SearchResultItem(it, isVerifiedPlace = true, categoryLabel = "Verified Place") }

        return if (matches.isNotEmpty()) {
            matches
        } else {
            // Unconfirmed custom location candidate (transparently flagged as unverified geocoded text)
            listOf(
                SearchResultItem(
                    location = LocationPoint(
                        latitude = 12.9550,
                        longitude = 77.6150,
                        name = trimmed,
                        address = "$trimmed (Unverified coordinates)"
                    ),
                    isVerifiedPlace = false,
                    categoryLabel = "Unconfirmed Text Entry"
                )
            )
        }
    }

    override fun getPopularHubs(): List<SearchResultItem> {
        return transitHubs.map { SearchResultItem(it, isVerifiedPlace = true, categoryLabel = "Transit Hub") }
    }

    override fun getRecentSearches(): List<LocationPoint> {
        return recentLocations.toList()
    }

    override fun addRecentSearch(location: LocationPoint) {
        recentLocations.removeAll { it.name == location.name }
        recentLocations.add(0, location)
        if (recentLocations.size > 10) {
            recentLocations.removeAt(recentLocations.lastIndex)
        }
    }

    override fun clearRecentSearches() {
        recentLocations.clear()
    }
}
