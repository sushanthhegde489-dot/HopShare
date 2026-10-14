package com.sushanth.hopshare

import com.sushanth.hopshare.data.location.DefaultPlacesSearchService
import com.sushanth.hopshare.domain.model.LocationPoint
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PlacesSearchServiceTest {

    private lateinit var searchService: DefaultPlacesSearchService

    @Before
    fun setUp() {
        searchService = DefaultPlacesSearchService()
    }

    @Test
    fun getPopularHubs_returnsPresetTransitHubs() {
        val hubs = searchService.getPopularHubs()
        assertTrue("Popular hubs must contain items", hubs.isNotEmpty())
        assertTrue("Should include major transport nodes like Airport or Majestic",
            hubs.any { it.location.name.contains("Airport", ignoreCase = true) || it.location.name.contains("Majestic", ignoreCase = true) }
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
    fun searchPlaces_unmatchedCustomQuery_returnsUnverifiedSearchResult() = runTest {
        val customQuery = "Electronic City Phase 2 Toll Plaza"
        val results = searchService.searchPlaces(customQuery)
        assertTrue(results.isNotEmpty())
        val firstResult = results.first()
        assertEquals(customQuery, firstResult.location.name)
        assertFalse(firstResult.isVerifiedPlace)
    }

    @Test
    fun recentSearches_addAndClear_behavesCorrectly() {
        val loc = LocationPoint(12.9352, 77.6245, "Koramangala 4th Block")

        searchService.clearRecentSearches()
        assertTrue(searchService.getRecentSearches().isEmpty())

        searchService.addRecentSearch(loc)
        val recents = searchService.getRecentSearches()
        assertEquals(1, recents.size)
        assertEquals("Koramangala 4th Block", recents.first().name)

        searchService.clearRecentSearches()
        assertTrue(searchService.getRecentSearches().isEmpty())
    }
}
