package com.sushanth.hopshare.ui.ads

/** Everything the UI needs about ads and the "HopShare Pro" purchase. */
data class MonetizationUi(
    val isPro: Boolean = false,
    val proPrice: String? = null,
    val canRequestAds: Boolean = false,
    val privacyOptionsRequired: Boolean = false,
    val onBuyPro: () -> Unit = {},
    val onRestorePurchases: () -> Unit = {},
    val onPrivacyOptions: () -> Unit = {}
)
