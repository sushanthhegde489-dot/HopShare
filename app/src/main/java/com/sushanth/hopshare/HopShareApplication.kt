package com.sushanth.hopshare

import android.app.Application
import com.sushanth.hopshare.di.AppContainer
import com.sushanth.hopshare.di.DefaultAppContainer

class HopShareApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = DefaultAppContainer(this)
    }
}
