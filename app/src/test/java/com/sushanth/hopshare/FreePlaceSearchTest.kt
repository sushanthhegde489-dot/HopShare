package com.sushanth.hopshare

import com.sushanth.hopshare.data.location.DefaultPlacesSearchService
import com.sushanth.hopshare.data.location.DeviceGeocoderSearch
import com.sushanth.hopshare.data.location.PhotonGeocoder
import com.sushanth.hopshare.data.location.SearchResultItem
import com.sushanth.hopshare.domain.model.LocationPoint
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class FreePlaceSearchTest {

    private val photonJson = """{"features":[
        {"geometry":{"coordinates":[77.611,12.934]},"properties":{"name":"Forum South Bengaluru","osm_key":"shop","osm_value":"mall"}},
        {"geometry":{"coordinates":[77.7300,12.9915]},"properties":{"name":"Prestige Shantiniketan","osm_key":"place"}}
    ]}"""

    private fun item(name: String, lat: Double, lon: Double) =
        SearchResultItem(LocationPoint(lat, lon, name, "Bengaluru"), true, "Place")

    @Test
    fun `business names from the device geocoder are kept`() {
        val r = DeviceGeocoderSearch.toResult(
            featureName = "Prestige Shantiniketan",
            addressLine = "Prestige Shantiniketan, Whitefield Main Rd, Whitefield, Bengaluru, Karnataka 560048, India",
            subLocality = "Whitefield", locality = "Bengaluru", postalCode = "560048",
            latitude = 12.99, longitude = 77.73
        )!!
        assertEquals("Prestige Shantiniketan", r.location.name)
        assertEquals("Whitefield Main Rd, Whitefield, Bengaluru", r.location.address)
        assertEquals(12.99, r.location.latitude, 0.0)
    }

    @Test
    fun `house numbers, postcodes and plus codes are not used as names`() {
        val number = DeviceGeocoderSearch.toResult("42", "42, 12th Main Rd, Indiranagar, Bengaluru, Karnataka 560038, India",
            "Indiranagar", "Bengaluru", "560038", 12.97, 77.64)!!
        assertEquals("12th Main Rd", number.location.name)

        val plus = DeviceGeocoderSearch.toResult("XWQ2+5V", "XWQ2+5V Bengaluru, Karnataka, India",
            "HSR Layout", "Bengaluru", null, 12.91, 77.64)!!
        assertEquals("HSR Layout", plus.location.name) // unnamed spot -> neighbourhood, not "Karnataka"

        val postcode = DeviceGeocoderSearch.toResult("560038", null, "Indiranagar", "Bengaluru", "560038", 12.97, 77.64)!!
        assertEquals("Indiranagar", postcode.location.name)
        assertEquals("Area", postcode.categoryLabel)

        assertNull(DeviceGeocoderSearch.toResult(null, null, null, null, null, 0.0, 0.0))
    }

    @Test
    fun `city hint is added only when the query has no city`() {
        assertEquals("forum mall, Bengaluru", DeviceGeocoderSearch.withCityHint("forum mall"))
        assertEquals("forum mall bangalore", DeviceGeocoderSearch.withCityHint("forum mall bangalore"))
    }

    @Test
    fun `device results come first and photon duplicates are dropped`() = runTest {
        val service = DefaultPlacesSearchService(
            geocoder = PhotonGeocoder { photonJson },
            deviceSearch = { _, _ -> listOf(item("Prestige Shantiniketan", 12.9916, 77.7299)) }
        )
        val names = service.searchOnline("prestige forum", near = null).map { it.location.name }
        assertEquals(listOf("Prestige Shantiniketan", "Forum South Bengaluru"), names)
    }

    @Test
    fun `one free source failing still returns the other`() = runTest {
        val photonDown = DefaultPlacesSearchService(
            geocoder = PhotonGeocoder { throw IOException("down") },
            deviceSearch = { _, _ -> listOf(item("Prestige Shantiniketan", 12.99, 77.73)) }
        )
        assertEquals(1, photonDown.searchOnline("prestige", null).size)

        val deviceDown = DefaultPlacesSearchService(
            geocoder = PhotonGeocoder { photonJson },
            deviceSearch = { _, _ -> throw IOException("grpc failed") }
        )
        assertEquals("Prestige Shantiniketan", deviceDown.searchOnline("prestige", null).single().location.name)
    }

    @Test
    fun `both free sources failing reports offline`() = runTest {
        val service = DefaultPlacesSearchService(
            geocoder = PhotonGeocoder { throw IOException("down") },
            deviceSearch = { _, _ -> throw IOException("down") }
        )
        try {
            service.searchOnline("prestige", null)
            fail("expected IOException")
        } catch (_: IOException) {
        }
    }
}
