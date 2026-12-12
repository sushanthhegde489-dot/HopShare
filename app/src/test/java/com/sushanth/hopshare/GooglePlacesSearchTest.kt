package com.sushanth.hopshare

import com.sushanth.hopshare.data.local.InMemoryPriceHistoryRepository
import com.sushanth.hopshare.data.location.DefaultPlacesSearchService
import com.sushanth.hopshare.data.location.GooglePlacesClient
import com.sushanth.hopshare.data.location.PhotonGeocoder
import com.sushanth.hopshare.data.location.PlacesSearchService
import com.sushanth.hopshare.data.location.SearchResultItem
import com.sushanth.hopshare.data.provider.ProviderManager
import com.sushanth.hopshare.domain.model.LocationPoint
import com.sushanth.hopshare.domain.usecase.CompareRidesUseCase
import com.sushanth.hopshare.ui.viewmodel.RideSearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class GooglePlacesSearchTest {

    private val autocompleteJson = """
        {"suggestions":[
          {"placePrediction":{"placeId":"ChIJ_a","text":{"text":"Prestige Shantiniketan, Whitefield, Bengaluru"},
            "structuredFormat":{"mainText":{"text":"Prestige Shantiniketan"},"secondaryText":{"text":"Whitefield, Bengaluru"}},
            "types":["establishment","point_of_interest"],"distanceMeters":2400}},
          {"queryPrediction":{"text":{"text":"prestige apartments"}}},
          {"placePrediction":{"placeId":"ChIJ_b","text":{"text":"Baiyappanahalli Metro Station, Bengaluru"},
            "types":["subway_station","transit_station"]}}
        ]}
    """.trimIndent()

    private val detailsJson = """{"location":{"latitude":12.9915,"longitude":77.7298}}"""

    private class FakeTransport(var fail: Boolean = false, val autocomplete: String, val details: String) :
        GooglePlacesClient.HttpTransport {
        val calls = mutableListOf<Triple<String, String?, Map<String, String>>>()
        override fun request(url: String, body: String?, headers: Map<String, String>): String {
            calls.add(Triple(url, body, headers))
            if (fail) throw IOException("Google Places HTTP 403")
            return if (body != null) autocomplete else details
        }
    }

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `autocomplete parsing keeps place predictions with names, address, category and distance`() {
        val items = GooglePlacesClient.parseAutocomplete(autocompleteJson)
        assertEquals(2, items.size) // the query prediction has no place and is skipped
        val first = items[0]
        assertEquals("Prestige Shantiniketan", first.location.name)
        assertEquals("Whitefield, Bengaluru", first.location.address)
        assertEquals("ChIJ_a", first.placeId)
        assertEquals(2400.0, first.distanceMeters!!, 0.0)
        assertTrue(first.needsResolve)
        // Without structuredFormat the full text is split into name + address.
        assertEquals("Baiyappanahalli Metro Station", items[1].location.name)
        assertEquals("Bengaluru", items[1].location.address)
        assertEquals("Metro Station", items[1].categoryLabel)
    }

    @Test
    fun `bad responses parse to nothing`() {
        assertTrue(GooglePlacesClient.parseAutocomplete("").isEmpty())
        assertTrue(GooglePlacesClient.parseAutocomplete("not json").isEmpty())
        assertNull(GooglePlacesClient.parseDetails("{}"))
        assertNull(GooglePlacesClient.parseDetails("oops"))
        assertEquals(12.9915 to 77.7298, GooglePlacesClient.parseDetails(detailsJson))
    }

    @Test
    fun `autocomplete request is limited to India, biased to the pickup and sends app restriction headers`() = runTest {
        val transport = FakeTransport(autocomplete = autocompleteJson, details = detailsJson)
        val client = GooglePlacesClient("KEY", "com.sushanth.hopshare", "AB12", transport)
        client.autocomplete("prestige", LocationPoint(12.97, 77.75, "Pickup"), "token-1")

        val (url, body, headers) = transport.calls.single()
        assertEquals("https://places.googleapis.com/v1/places:autocomplete", url)
        val json = JSONObject(body!!)
        assertEquals("prestige", json.getString("input"))
        assertEquals("token-1", json.getString("sessionToken"))
        assertEquals("in", json.getJSONArray("includedRegionCodes").getString(0))
        assertEquals(12.97, json.getJSONObject("locationBias").getJSONObject("circle").getJSONObject("center").getDouble("latitude"), 0.0)
        assertEquals(77.75, json.getJSONObject("origin").getDouble("longitude"), 0.0)
        assertEquals("KEY", headers["X-Goog-Api-Key"])
        assertEquals("com.sushanth.hopshare", headers["X-Android-Package"])
        assertEquals("AB12", headers["X-Android-Cert"])
    }

    @Test
    fun `google results are used and resolving ends the session with a location-only details call`() = runTest {
        val transport = FakeTransport(autocomplete = autocompleteJson, details = detailsJson)
        val service = DefaultPlacesSearchService(
            geocoder = PhotonGeocoder { error("Photon must not be called when Google works") },
            googlePlaces = GooglePlacesClient("KEY", http = transport)
        )

        val results = service.searchOnline("prestige", near = null)
        assertEquals("Prestige Shantiniketan", results.first().location.name)
        service.searchOnline("prestige shanti", near = null)

        val resolved = service.resolve(results.first())!!
        assertEquals(12.9915, resolved.latitude, 0.0)
        assertEquals(77.7298, resolved.longitude, 0.0)
        assertEquals("Prestige Shantiniketan", resolved.name)

        val details = transport.calls[2]
        assertTrue(details.first.startsWith("https://places.googleapis.com/v1/places/ChIJ_a?sessionToken="))
        assertEquals("location", details.third["X-Goog-FieldMask"])

        // Both autocomplete calls and the details call share one session token; the next search starts a new one.
        val token1 = JSONObject(transport.calls[0].second!!).getString("sessionToken")
        assertEquals(token1, JSONObject(transport.calls[1].second!!).getString("sessionToken"))
        assertTrue(details.first.endsWith("sessionToken=$token1"))
        service.searchOnline("koramangala", near = null)
        assertNotEquals(token1, JSONObject(transport.calls[3].second!!).getString("sessionToken"))
    }

    @Test
    fun `google failure falls back to photon`() = runTest {
        val transport = FakeTransport(fail = true, autocomplete = "", details = "")
        val photonJson = """{"features":[{"geometry":{"coordinates":[77.6,12.9]},
            "properties":{"name":"Forum Mall","osm_key":"shop","osm_value":"mall"}}]}"""
        val service = DefaultPlacesSearchService(
            geocoder = PhotonGeocoder { photonJson },
            googlePlaces = GooglePlacesClient("KEY", http = transport)
        )
        val results = service.searchOnline("forum", near = null)
        assertEquals("Forum Mall", results.single().location.name)
        assertFalse(results.single().needsResolve)
    }

    @Test
    fun `google failure without fallback reports offline`() = runTest {
        val service = DefaultPlacesSearchService(
            geocoder = null,
            googlePlaces = GooglePlacesClient("KEY", http = FakeTransport(fail = true, autocomplete = "", details = ""))
        )
        try {
            service.searchOnline("forum", near = null)
            error("expected IOException")
        } catch (_: IOException) {
        }
    }

    @Test
    fun `google results without coordinates are de-duplicated by name against curated places`() {
        val local = listOf(SearchResultItem(LocationPoint(12.99, 77.69, "Phoenix Marketcity"), true, "Shopping"))
        val online = listOf(
            SearchResultItem(LocationPoint(Double.NaN, Double.NaN, "Phoenix Marketcity"), true, "Shopping", placeId = "x"),
            SearchResultItem(LocationPoint(Double.NaN, Double.NaN, "Phoenix Mall of Asia"), true, "Shopping", placeId = "y")
        )
        val merged = PlacesSearchService.merge(local, online)
        assertEquals(listOf("Phoenix Marketcity", "Phoenix Mall of Asia"), merged.map { it.location.name })
    }

    private fun viewModel(service: PlacesSearchService) = RideSearchViewModel(
        compareRidesUseCase = CompareRidesUseCase(ProviderManager(), InMemoryPriceHistoryRepository()),
        placesSearchService = service
    )

    @Test
    fun `picking a google result fetches its coordinates before setting the destination`() = runTest(dispatcher) {
        val transport = FakeTransport(autocomplete = autocompleteJson, details = detailsJson)
        val vm = viewModel(DefaultPlacesSearchService(geocoder = null, googlePlaces = GooglePlacesClient("KEY", http = transport, ioDispatcher = dispatcher)))
        val item = GooglePlacesClient.parseAutocomplete(autocompleteJson).first()

        vm.selectSearchResult(item, isDestination = true)
        advanceUntilIdle()

        assertEquals("Prestige Shantiniketan", vm.destination.value.name)
        assertEquals(12.9915, vm.destination.value.latitude, 0.0)
        assertTrue(vm.isDestinationChosen.value)
        assertFalse(vm.isPlacesSearchLoading.value)
    }

    @Test
    fun `picking a google result while offline keeps the old destination and flags offline`() = runTest(dispatcher) {
        val transport = FakeTransport(fail = true, autocomplete = "", details = "")
        val vm = viewModel(DefaultPlacesSearchService(geocoder = null, googlePlaces = GooglePlacesClient("KEY", http = transport, ioDispatcher = dispatcher)))
        val before = vm.destination.value
        val item = GooglePlacesClient.parseAutocomplete(autocompleteJson).first()

        vm.selectSearchResult(item, isDestination = true)
        advanceUntilIdle()

        assertEquals(before, vm.destination.value)
        assertTrue(vm.placesSearchOffline.value)
        assertFalse(vm.isPlacesSearchLoading.value)
    }
}
