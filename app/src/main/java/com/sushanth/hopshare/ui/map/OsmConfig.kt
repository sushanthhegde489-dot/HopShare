package com.sushanth.hopshare.ui.map

/**
 * OpenStreetMap configuration conforming to the OSM Foundation Tile Usage Policy:
 * https://operations.osmfoundation.org/policies/tiles/
 *
 * Rules:
 * - Valid, distinctive User-Agent header is mandatory.
 * - Clear, visible attribution ("© OpenStreetMap contributors") must be displayed.
 * - Bulk downloading and pre-fetching are strictly prohibited.
 * - Tile cache is kept locally and respects HTTP caching headers.
 */
object OsmConfig {
    const val DEFAULT_TILE_URL = "https://tile.openstreetmap.org/"
    const val USER_AGENT = "HopShare-Android-App/1.0 (contact: support@hopshare.app; com.sushanth.hopshare)"
    const val ATTRIBUTION_TEXT = "© OpenStreetMap contributors"
    const val ATTRIBUTION_URL = "https://www.openstreetmap.org/copyright"

    const val MIN_ZOOM = 4.0
    const val MAX_ZOOM = 20.0
    const val DEFAULT_ZOOM = 15.0

    // Configurable tile server provider URL (allows switching to self-hosted or commercial tile services)
    var customTileServerUrl: String? = null

    fun getActiveTileServerUrl(): String {
        return customTileServerUrl ?: DEFAULT_TILE_URL
    }
}
