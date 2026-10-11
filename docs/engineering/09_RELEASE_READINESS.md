# 09 — RELEASE READINESS CHECKLIST: HOPSHARE

This checklist tracks readiness for production distribution and release verification.

## 1. Application Identity & Configuration
- [x] Application ID verified: `com.sushanth.hopshare`
- [x] Target SDK: 37
- [x] Min SDK: 24
- [x] Version Code: 1, Version Name: 1.0.0
- [x] Debug APK assembled: `app/build/outputs/apk/debug/app-debug.apk` (19MB)

## 2. Permissions & Security
- [x] Manifest permissions declared: `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `INTERNET`
- [x] Queries block declared in `AndroidManifest.xml` for `com.ubercab`, `com.olacabs.customer`, `com.rapido.passenger`, `in.juspay.nammayatri`, `com.mowbly.blusmart`, and `com.shoffr.customer`
- [x] Zero API keys or secrets hardcoded in Git source
- [x] Privacy disclosures and data purge mechanism available in Settings

## 3. Crash & Error Resilience
- [x] All network/provider exceptions handled with typed error states (`ProviderError`, `SearchUiState.Error`)
- [x] Timeouts enforced across all async operations (4s max per provider via `withTimeoutOrNull`)
- [x] Offline & empty states implemented for all UI screens

## 4. Accessibility & UI Polish
- [x] Minimum touch target sizes (≥ 48dp on all buttons and chips)
- [x] TalkBack content descriptions on all icons and action buttons
- [x] Contrast ratio ≥ 4.5:1 with custom Obsidian & Emerald theme
- [x] Material 3 navigation bar and adaptive layout

## 5. Verification Gates
- [x] All 20 Unit tests passing in local Gradle: `./gradlew test` (0 failures, 0 errors)
- [x] Debug APK assembly verified: `./gradlew assembleDebug`
- [x] Package name verified in built APK metadata (`com.sushanth.hopshare`)
