package com.sushanth.hopshare.ui.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Google User Messaging Platform (UMP) consent, required by AdMob before serving ads in the EEA, UK
 * and Switzerland. Ads are only requested after [canRequestAds] turns true. The Ads SDK is
 * initialised once, after consent, on the main thread.
 */
class AdsConsentManager(context: Context) {

    private val appContext = context.applicationContext
    private val consentInformation: ConsentInformation = UserMessagingPlatform.getConsentInformation(appContext)
    private val adsInitialized = AtomicBoolean(false)
    private val gatheringStarted = AtomicBoolean(false)

    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    /** True when the user must be offered a way to change consent (Settings shows "Ad privacy choices"). */
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    /** Ask for consent if needed (shows Google's form only where the law requires it). Safe to call repeatedly. */
    fun gatherConsent(activity: Activity) {
        // Consent from a previous session lets ads start immediately while the update runs.
        if (consentInformation.canRequestAds()) onConsentKnown()
        if (!gatheringStarted.compareAndSet(false, true)) return

        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()
        try {
            consentInformation.requestConsentInfoUpdate(
                activity,
                params,
                {
                    if (activity.isFinishing || activity.isDestroyed) {
                        // Recreated meanwhile (e.g. rotation); let the new Activity show the form.
                        gatheringStarted.set(false)
                        onConsentKnown()
                    } else {
                        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                            onConsentKnown()
                        }
                    }
                },
                { _ ->
                    // Offline or a UMP error: allow a retry on the next launch of the screen.
                    gatheringStarted.set(false)
                    onConsentKnown()
                }
            )
        } catch (_: Exception) {
            // UMP unavailable (no Play Services). Without consent info we do not request ads.
            gatheringStarted.set(false)
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onDone: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { _ ->
            onConsentKnown()
            onDone()
        }
    }

    private fun onConsentKnown() {
        _privacyOptionsRequired.value = consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        val allowed = consentInformation.canRequestAds()
        if (allowed && adsInitialized.compareAndSet(false, true)) {
            try {
                MobileAds.initialize(appContext) {}
            } catch (_: Exception) {
                adsInitialized.set(false)
                return
            }
        }
        _canRequestAds.value = allowed && adsInitialized.get()
    }
}
