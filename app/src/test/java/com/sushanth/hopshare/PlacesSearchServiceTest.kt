package com.sushanth.hopshare

import com.sushanth.hopshare.data.location.DefaultPlacesSearchService
import com.sushanth.hopshare.data.location.PhotonGeocoder
import com.sushanth.hopshare.data.location.PlacesSearchService
import com.sushanth.hopshare.data.location.SearchResultItem
import com.sushanth.hopshare.domain.model.LocationPoint
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class PlacesSearchServiceTest {

    private lateinit var searchService: DefaultPlacesSearchService

    @Before
    fun setUp() {
        searchService = DefaultPlacesSearchService(geocoder = null)
    }

    @Test
    fun getPopularHubs_returnsPresetTransitHubs() {
        val hubs = searchService.getPopularHubs()
        assertTrue("Popular hubs must contain items", hubs.isNotEmpty())
        assertTrue(
            "Should include major transport nodes like Airport or Majestic",
            hubs.any {
                it.location.name.contains("Airport", ignoreCase = true) ||
                    it.location.name.contains("Majestic", ignoreCase = true)
            }
        )
    }

    @Test
    fun searchPlaces_withBlankQuery_returnsPopularHubs() = runTest {
        val results = searchService.searchPlaces("   ")
        val popular = searchService.getPopularHubs()
        assertEquals(popular.size, results.size)
    }

    @Test
    fun searchPlaces_matchingExistingHub_returnsVerifiedPlace() = runTest {
        val results = searchService.searchPlaces("Indiranagar")
        assertTrue(results.isNotEmpty())
        val match = results.first { it.location.name.contains("Indiranagar") }
        assertTrue(match.isVerifiedPlace)
    }

    @Test
    fun searchPlaces_unmatchedCustomQuery_returnsEmptyListOffline() = runTest {
        val customQuery = "Electronic City Phase 2 Toll Plaza"
        val results = searchService.searchPlaces(customQuery)
        assertTrue("Unmatched offline query must never invent a fake place", results.isEmpty())
    }

    @Test
    fun merge_dropsSameNamedOnlineItemWithin1500m_keepsOne5kmAway() {
        val localItem = SearchResultItem(
            location = LocationPoint(12.9716, 77.5946, "MG Road Metro Station", "Local"),
            isVerifiedPlace = true,
            categoryLabel = "Metro Station"
        )
        // ~100 m away with the same name (different case) -> should be dropped
        val nearbyDuplicate = SearchResultItem(
            location = LocationPoint(12.9720, 77.5950, "mg road metro station", "Online Near"),
            isVerifiedPlace = true,
            categoryLabel = "Metro Station"
        )
        // ~5.5 km away with the same name -> should be kept
        val farSameName = SearchResultItem(
            location = LocationPoint(13.0216, 77.5946, "MG Road Metro Station", "Online Far"),
            isVerifiedPlace = true,
            categoryLabel = "Metro Station"
        )

        val merged = PlacesSearchService.merge(
            local = listOf(localItem),
            online = listOf(nearbyDuplicate, farSameName)
        )

        assertEquals(2, merged.size)
        assertEquals("Local", merged[0].location.address)
        assertEquals("Online Far", merged[1].location.address)
    }

    @Test
    fun searchPlaces_whenGeocoderThrowsIOException_returnsLocalMatchesOnly() = runTest {
        val failingGeocoder = PhotonGeocoder {
            throw IOException("Offline")
        }
        val serviceWithFailingOnline = DefaultPlacesSearchService(geocoder = failingGeocoder)

        val results = serviceWithFailingOnline.searchPlaces("Indiranagar")
        assertTrue(results.isNotEmpty())
        assertTrue(results.all { it.location.name.contains("Indiranagar", ignoreCase = true) })
    }

    @Test
    fun recentSearches_startsEmptyWithoutContext_andAddAndClearBehavesCorrectly() {
        assertTrue(
            "Recents must start empty with no hardcoded seed",
            searchService.getRecentSearches().isEmpty()
        )

        val loc = LocationPoint(12.9352, 77.6245, "Koramangala 4th Block")
        searchService.addRecentSearch(loc)

        val recents = searchService.getRecentSearches()
        assertEquals(1, recents.size)
        assertEquals("Koramangala 4th Block", recents.first().name)

        searchService.clearRecentSearches()
        assertTrue(searchService.getRecentSearches().isEmpty())
    }
}
