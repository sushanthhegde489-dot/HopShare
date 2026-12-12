package com.sushanth.hopshare

import com.sushanth.hopshare.data.location.PhotonGeocoder
import com.sushanth.hopshare.data.location.SearchResultItem
import com.sushanth.hopshare.domain.model.LocationPoint
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class PhotonGeocoderTest {

    private val threeFeatureJson = """
        {
          "type": "FeatureCollection",
          "features": [
            {
              "type": "Feature",
              "properties": {
                "osm_key": "highway",
                "osm_value": "bus_stop",
                "name": "Koramangala Forum Mall",
                "street": "Hosur Road",
                "district": "Lakkasandra",
                "county": "Bangalore South",
                "state": "Karnataka",
                "postcode": "560029"
              },
              "geometry": {
                "type": "Point",
                "coordinates": [77.6117987, 12.9352222]
              }
            },
            {
              "type": "Feature",
              "properties": {
                "osm_key": "railway",
                "osm_value": "station",
                "name": "Indiranagar Metro Station",
                "street": "CMH Road",
                "locality": "Indiranagar",
                "city": "Bengaluru"
              },
              "geometry": {
                "type": "Point",
                "coordinates": [77.6386, 12.9783]
              }
            },
            {
              "type": "Feature",
              "properties": {
                "osm_key": "place",
                "osm_value": "suburb",
                "name": "Jayanagar",
                "district": "Jayanagar",
                "city": "Bengaluru"
              },
              "geometry": {
                "type": "Point",
                "coordinates": [77.5838, 12.9250]
              }
            }
          ]
        }
    """.trimIndent()

    @Test
    fun parseSearch_parsesThreeRealisticFeaturesWithCategoriesAndAddresses() {
        val items = PhotonGeocoder.parseSearch(threeFeatureJson)
        assertEquals(3, items.size)

        val first = items[0]
        assertEquals("Koramangala Forum Mall", first.location.name)
        assertEquals("Hosur Road, Lakkasandra, Bangalore South", first.location.address)
        assertEquals(12.9352222, first.location.latitude, 1e-6)
        assertEquals(77.6117987, first.location.longitude, 1e-6)
        assertEquals("Bus Stop", first.categoryLabel)
        assertTrue(first.isVerifiedPlace)

        val second = items[1]
        assertEquals("Indiranagar Metro Station", second.location.name)
        assertEquals("CMH Road, Indiranagar, Bengaluru", second.location.address)
        assertEquals("Metro Station", second.categoryLabel)
        assertTrue(second.isVerifiedPlace)

        val third = items[2]
        assertEquals("Jayanagar", third.location.name)
        assertEquals("Bengaluru", third.location.address)
        assertEquals("Area", third.categoryLabel)
        assertTrue(third.isVerifiedPlace)
    }

    @Test
    fun parseSearch_featureWithoutName_usesStreetAndSkipsNameless() {
        val json = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "properties": {
                    "osm_key": "highway",
                    "osm_value": "primary",
                    "housenumber": "42",
                    "street": "100 Feet Road",
                    "locality": "Indiranagar",
                    "city": "Bengaluru"
                  },
                  "geometry": {
                    "type": "Point",
                    "coordinates": [77.6408, 12.9719]
                  }
                },
                {
                  "type": "Feature",
                  "properties": {
                    "osm_key": "landuse",
                    "osm_value": "residential",
                    "state": "Karnataka"
                  },
                  "geometry": {
                    "type": "Point",
                    "coordinates": [77.6000, 12.9500]
                  }
                }
              ]
            }
        """.trimIndent()

        val items = PhotonGeocoder.parseSearch(json)
        assertEquals(1, items.size)
        assertEquals("42 100 Feet Road", items[0].location.name)
        assertEquals("Indiranagar, Bengaluru", items[0].location.address)
        assertEquals("Street", items[0].categoryLabel)
    }

    @Test
    fun parseReverse_keepsInputPinCoordinates() {
        val pin = LocationPoint(12.934567, 77.612345, "Dropped Pin")
        val reverseJson = """
            {
              "type": "FeatureCollection",
              "features": [
                {
                  "type": "Feature",
                  "properties": {
                    "name": "Sony World Junction",
                    "street": "80 Feet Road",
                    "locality": "Koramangala",
                    "city": "Bengaluru"
                  },
                  "geometry": {
                    "type": "Point",
                    "coordinates": [77.6245, 12.9352]
                  }
                }
              ]
            }
        """.trimIndent()

        val resolved = PhotonGeocoder.parseReverse(reverseJson, pin)
        assertNotNull(resolved)
        assertEquals(pin.latitude, resolved!!.latitude, 1e-6)
        assertEquals(pin.longitude, resolved.longitude, 1e-6)
        assertEquals("Sony World Junction", resolved.name)
        assertEquals("80 Feet Road, Koramangala, Bengaluru", resolved.address)
    }

    @Test
    fun search_buildsUrlWithBboxNearCoordinatesAndEncodedQuery() = runTest {
        var capturedUrl: String? = null
        val geocoder = PhotonGeocoder { url ->
            capturedUrl = url
            threeFeatureJson
        }
        val near = LocationPoint(12.9165, 77.6101, "BTM Layout")

        val results = geocoder.search("Koramangala Forum", near = near, limit = 6)

        // Unrelated places in the response (Indiranagar, Jayanagar) are filtered out.
        assertEquals(listOf("Koramangala Forum Mall"), results.map { it.location.name })
        val url = capturedUrl
        assertNotNull(url)
        assertTrue(url!!.contains("q=Koramangala+Forum") || url.contains("q=Koramangala%20Forum"))
        assertTrue(url.contains("lat=12.9165"))
        assertTrue(url.contains("lon=77.6101"))
        assertTrue(url.contains("limit=6"))
        assertTrue(url.contains("bbox=77.25,12.65,77.95,13.35"))
        assertTrue(url.contains("location_bias_scale=0.2"))
    }

    @Test
    fun search_rethrowsIOExceptionFromHttpGet() = runTest {
        val geocoder = PhotonGeocoder {
            throw IOException("Network unreachable")
        }

        try {
            geocoder.search("Indiranagar", near = null)
            fail("Expected IOException to be thrown")
        } catch (_: IOException) {
            // Expected
        }
    }

    @Test
    fun reverse_returnsNullOnIOException() = runTest {
        val geocoder = PhotonGeocoder {
            throw IOException("Timeout")
        }

        val result = geocoder.reverse(LocationPoint(12.9716, 77.5946, "Pin"))
        assertNull(result)
    }

    @Test
    fun resembles_keepsRelatedAndTypoMatches_dropsUnrelated() {
        fun item(name: String, address: String) =
            SearchResultItem(LocationPoint(12.97, 77.6, name, address), true, "Place")
        assertTrue(PhotonGeocoder.resembles(item("Forum Rex Walk", "Brigade Road"), "forum"))
        assertTrue(PhotonGeocoder.resembles(item("Forum Rex Walk", "Brigade Road"), "forun"))
        assertTrue(PhotonGeocoder.resembles(item("Cafe", "Forum Street"), "forum"))
        assertFalse(PhotonGeocoder.resembles(item("Kuuraku", "Church Street"), "forum"))
    }
}
