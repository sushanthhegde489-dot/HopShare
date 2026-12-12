package com.sushanth.hopshare

import android.app.Application
import com.sushanth.hopshare.di.AppContainer
import com.sushanth.hopshare.di.DefaultAppContainer
import com.sushanth.hopshare.ui.ads.AdsConsentManager

class HopShareApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    /** Gathers ad consent; initialises the Ads SDK on the main thread only once ads are allowed. */
    lateinit var adsConsentManager: AdsConsentManager
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = DefaultAppContainer(applicationContext)
        adsConsentManager = AdsConsentManager(this)
    }
}
