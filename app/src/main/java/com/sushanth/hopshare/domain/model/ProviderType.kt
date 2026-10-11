package com.sushanth.hopshare.domain.model

/**
 * Supported mobility providers with metadata, package identifiers, and integration capabilities.
 */
enum class ProviderType(
    val displayName: String,
    val packageName: String,
    val webFallbackBaseUrl: String,
    val brandHexColor: Long,
    val supportsDeepLinking: Boolean = true
) {
    UBER(
        displayName = "Uber",
        packageName = "com.ubercab",
        webFallbackBaseUrl = "https://m.uber.com/ul/",
        brandHexColor = 0xFF000000
    ),
    OLA(
        displayName = "Ola",
        packageName = "com.olacabs.customer",
        webFallbackBaseUrl = "https://book.olacabs.com/",
        brandHexColor = 0xFF22C55E
    ),
    RAPIDO(
        displayName = "Rapido",
        packageName = "com.rapido.passenger",
        webFallbackBaseUrl = "https://www.rapido.bike/",
        brandHexColor = 0xFFFBBF24
    ),
    NAMMA_YATRI(
        displayName = "Namma Yatri",
        packageName = "in.juspay.nammayatri",
        webFallbackBaseUrl = "https://nammayatri.in/",
        brandHexColor = 0xFF3B82F6
    ),
    BLUSMART(
        displayName = "BluSmart",
        packageName = "com.mowbly.blusmart",
        webFallbackBaseUrl = "https://blu-smart.com/",
        brandHexColor = 0xFF06B6D4
    ),
    SHOFFR(
        displayName = "Shoffr",
        packageName = "com.shoffr.customer",
        webFallbackBaseUrl = "https://shoffr.in/book",
        brandHexColor = 0xFF8B5CF6
    );

    val isInstalledQueryPackage: String
        get() = packageName
}
