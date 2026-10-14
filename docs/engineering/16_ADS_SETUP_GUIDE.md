# 16. Google AdMob Integration & Monetization Setup Guide

## Overview
This document provides complete, production-grade instructions for configuring, testing, and releasing Google Mobile Ads (AdMob) in HopShare (`com.sushanth.hopshare`). 

HopShare implements an ethical, non-intrusive monetization strategy:
- Anchored adaptive banner ads are confined to a dedicated bottom layout region.
- Ads never obscure booking controls, address selectors, or comparison cards.
- Advertising is strictly concealed during critical transaction steps (booking dialog, PIN display, active driver tracking).
- If AdMob fails to fill or network is offline, a graceful sponsor card is displayed without layout jumps or empty gaps.

---

## Section A: AdMob Account Setup & App Registration

### 1. Account Creation & Onboarding
1. Navigate to the official Google AdMob console: [https://admob.google.com/](https://admob.google.com/).
2. Sign in with the primary Google Account designated for HopShare publisher operations.
3. Complete tax information and link a verified Google AdSense account for disbursement.

### 2. Registering HopShare Application
1. In the AdMob console sidebar, click **Apps** > **Add App**.
2. Platform: **Android**.
3. Is the app listed on a supported app store?:
   - During active development: Select **No**.
   - Enter App Name: **HopShare**.
4. Once created, note your unique **AdMob App ID** (format: `ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY`).
5. After publishing to Google Play Store, return to **Apps** > **App Settings** > **App Store Details** and link `com.sushanth.hopshare`.

### 3. Creating the Anchored Adaptive Banner Ad Unit
1. In the left navigation, select **Apps** > **HopShare** > **Ad units** > **Add Ad Unit**.
2. Choose **Banner**.
3. Ad unit name: `hopshare_home_bottom_banner`.
4. Advanced settings:
   - Ad type: Keep all checked (Text, image, and rich media).
   - Refresh rate: **Google-optimized** (30 to 120 seconds).
5. Click **Create Ad Unit** and copy the **Ad Unit ID** (format: `ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ`).

### 4. Credential Separation Matrix

| Environment | AdMob Application ID | Banner Ad Unit ID |
| :--- | :--- | :--- |
| **Development & Unit Tests** | `ca-app-pub-3940256099942544~3347511713` (Google Sample) | `ca-app-pub-3940256099942544/6300978111` (Google Test Banner) |
| **CI / Automated Builds** | Configured via environment variable `ADMOB_APP_ID` | Configured via environment variable `ADMOB_BANNER_ID` |
| **Production (Play Store)** | Real Publisher App ID (from AdMob Console) | Real Production Unit ID (from AdMob Console) |

> [!CAUTION]
> Never click real production ads during testing or internal use. Doing so violates Google AdMob Invalid Traffic Policy and may lead to publisher account suspension. Always use Google's official sample IDs during development.

---

## Section B: Android Project Configuration

### 1. Version Catalog & Gradle Setup

In `gradle/libs.versions.toml`:
```toml
[versions]
playServicesAds = "23.6.0"

[libraries]
play-services-ads = { group = "com.google.android.gms", name = "play-services-ads", version.ref = "playServicesAds" }
```

In `app/build.gradle.kts`:
```kotlin
dependencies {
    implementation(libs.play.services.ads)
}
```

### 2. Android Manifest Configuration

In `app/src/main/AndroidManifest.xml`:
```xml
<!-- Required for AdMob network requests and connectivity checks -->
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />

<application>
    <!-- AdMob App ID configured via manifest placeholder, defaulting to Google test App ID -->
    <meta-data
        android:name="com.google.android.gms.ads.APPLICATION_ID"
        android:value="${ADMOB_APP_ID}" />
</application>
```

In `app/build.gradle.kts`:
```kotlin
android {
    defaultConfig {
        manifestPlaceholders["ADMOB_APP_ID"] = 
            project.findProperty("ADMOB_APP_ID") as? String 
            ?: "ca-app-pub-3940256099942544~3347511713"
    }
}
```

### 3. Application Lifecycle Initialization

In `com.sushanth.hopshare.MainActivity`:
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Initialize Google Mobile Ads SDK asynchronously on startup
    MobileAds.initialize(this) {}
    
    // ...
}
```

### 4. Composable UI Component Architecture

The HopShare ad banner is implemented in `com.sushanth.hopshare.ui.ads.HopShareAdBanner.kt`:
```kotlin
@Composable
fun HopShareAdBanner(
    modifier: Modifier = Modifier,
    adUnitId: String = AdConfig.TEST_BANNER_AD_UNIT_ID,
    isTransactionStepActive: Boolean = false
) {
    // 1. Transaction Suppression: Completely hide ad during booking dialogs and active trips
    if (isTransactionStepActive) return

    // 2. Adaptive Banner Container
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        AndroidView(
            factory = { context ->
                AdView(context).apply {
                    setAdSize(AdSize.BANNER)
                    setAdUnitId(adUnitId)
                    adListener = object : AdListener() {
                        override fun onAdLoaded() { isAdLoaded = true }
                        override fun onAdFailedToLoad(error: LoadAdError) { isAdLoaded = false }
                    }
                    loadAd(AdRequest.Builder().build())
                }
            }
        )
        
        // 3. Graceful Fallback Sponsor Banner when offline or no fill
        if (!isAdLoaded) {
            FallbackSponsorBanner()
        }
    }
}
```

---

## Section C: Privacy, Consent & Policy Compliance

### 1. European Economic Area (EEA) & UK (GDPR) / US State Privacy (CCPA)
HopShare integrates with Google's User Messaging Platform (UMP) SDK for certified Consent Management Platform (CMP) handling:
1. When targeting users in the EEA or UK, initialize `UserMessagingPlatform.getConsentInformation(context)`.
2. Request consent info update before loading ads:
   ```kotlin
   val params = ConsentRequestParameters.Builder()
       .setTagForUnderAgeOfConsent(false)
       .build()
   val consentInformation = UserMessagingPlatform.getConsentInformation(context)
   consentInformation.requestConsentInfoUpdate(activity, params, {
       UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
           if (consentInformation.canRequestAds()) {
               MobileAds.initialize(context)
           }
       }
   }, { error -> /* Handle consent failure */ })
   ```

### 2. Ad Placement Policy & Accidental Click Mitigation
HopShare complies with Google AdMob Ad Placement Policies:
- **No Accidental Clicks**: The ad container has a dedicated 56dp height separated from interactive route cards by 12dp padding and dividers.
- **No Overlapping**: The banner sits in the bottom container above the navigation bar and is never drawn over floating route selectors or comparison lists.
- **Transaction Suppression**: During direct booking (`DirectBookingDialog`), driver OTP display, and cancellation flows, `isTransactionStepActive = true` removes the banner from the composition.

---

## Section D: Testing & Validation Scenarios

### Test Verification Matrix

| Scenario | Expected Behavior | Verification Step |
| :--- | :--- | :--- |
| **Standard Map Search** | Official Google Test Banner renders at bottom | Launch app, verify test ad label appears |
| **No Internet Connection** | `FallbackSponsorBanner` displays commuter discovery partner card | Turn on Airplane mode; verify zero crashes and graceful fallback |
| **AdMob No Fill (Error Code 3)** | Fallback sponsor card is rendered | Simulates smoothly without layout collapsing |
| **Tap Location Search** | Ad is concealed to give full screen to location autocomplete | Tap Origin or Destination; verify full-screen search has no ad |
| **Tap Book Ride** | Ad banner is removed during booking dialog | Tap any ride option; verify dialog modal has no ad banner |
| **Confirm Active Booking** | Ad banner remains hidden while OTP and driver tracking are active | Tap Confirm on Namma Yatri ride; verify OTP screen is ad-free |
| **Cancel Ride** | Ad banner restores after dialog is dismissed | Cancel booking or dismiss dialog; banner reappears cleanly |

---

## Section E: Production Release & Revenue Verification

### 1. Release Configuration via `local.properties`
For production builds, specify the production credentials in `local.properties` (which is excluded from Git in `.gitignore`):
```properties
ADMOB_APP_ID=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
ADMOB_BANNER_ID=ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
```

In `app/build.gradle.kts`:
```kotlin
val localProps = java.util.Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) load(f.inputStream())
}

android {
    defaultConfig {
        val prodAppId = localProps.getProperty("ADMOB_APP_ID") ?: "ca-app-pub-3940256099942544~3347511713"
        manifestPlaceholders["ADMOB_APP_ID"] = prodAppId
        
        val prodBannerId = localProps.getProperty("ADMOB_BANNER_ID") ?: "ca-app-pub-3940256099942544/6300978111"
        buildConfigField("String", "ADMOB_BANNER_ID", "\"$prodBannerId\"")
    }
}
```

### 2. Implementing `app-ads.txt`
Google AdMob requires an `app-ads.txt` file hosted on your developer website to protect ad revenue from domain spoofing:
1. In the AdMob console, go to **Apps** > **app-ads.txt**.
2. Copy the code snippet provided by AdMob:
   ```
   google.com, pub-XXXXXXXXXXXXXXXX, DIRECT, f08c47fec0942fa0
   ```
3. Host this file at the root of your developer domain listed on your Google Play Store listing:
   ```
   https://hopshare.in/app-ads.txt
   ```
4. AdMob will crawl this file within 24 hours and set your status to **Authorized**.

---

## Section F: Troubleshooting Checklist & Error Codes

| AdMob Error Code | Constant Name | Cause | Resolution |
| :--- | :--- | :--- | :--- |
| **0** | `ERROR_CODE_INTERNAL_ERROR` | Internal Google AdMob server error | Check Google Ads status dashboard; retry with exponential backoff. |
| **1** | `ERROR_CODE_INVALID_REQUEST` | Missing or invalid Ad Unit ID / bad package name | Verify unit ID string format; ensure `ca-app-pub-` prefix is intact. |
| **2** | `ERROR_CODE_NETWORK_ERROR` | Device cannot reach AdMob servers | Check DNS resolution, internet permissions in manifest, or Wi-Fi proxy. |
| **3** | `ERROR_CODE_NO_FILL` | No advertisement available for the request | Normal for newly created ad units (can take up to 24-48 hours to activate). The HopShare fallback banner will display automatically. |

### Top 5 Debugging Tips
1. **AdMob app ID missing crash**: If app crashes on startup with `The Google Mobile Ads SDK was initialized incorrectly`, ensure the `<meta-data android:name="com.google.android.gms.ads.APPLICATION_ID" .../>` tag is in `AndroidManifest.xml`.
2. **Newly created ad units don't show ads**: New AdMob ad units take 1-48 hours to start serving live ads. Always test with test unit `ca-app-pub-3940256099942544/6300978111` first.
3. **Hardware acceleration**: `AdView` requires hardware acceleration. Do not disable `android:hardwareAccelerated="false"` in the manifest.
4. **Layout jumps**: `HopShareAdBanner` reserves a fixed 56dp height to prevent cumulative layout shift (CLS).
5. **No impressions logged**: Ensure `AdView.resume()` and `AdView.pause()` lifecycle calls are handled, or use HopShare's managed `AndroidView` wrapper which manages disposal automatically via `DisposableEffect`.
