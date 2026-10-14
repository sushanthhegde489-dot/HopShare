# 09 — RELEASE READINESS CHECKLIST: HOPSHARE

This checklist tracks readiness for production distribution and release verification.

## 1. Application Identity & Configuration
- [x] Application ID verified: `com.sushanth.hopshare`
- [x] Target SDK: 37
- [x] Min SDK: 24
- [x] Version Code: 1, Version Name: 1.0.0
- [x] Debug APK assembled: `app/build/outputs/apk/debug/app-debug.apk` (20MB)

## 2. Permissions, Mapping & Security
- [x] Manifest permissions declared: `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `INTERNET`
- [x] Runtime location permission prompt with clean manual pickup fallback
- [x] Google Maps SDK configured via manifest placeholders (`MAPS_API_KEY`) with graceful zero-credential vector map fallback (`InteractiveMapCanvas`)
- [x] Queries block declared in `AndroidManifest.xml` for `com.ubercab`, `com.olacabs.customer`, `com.rapido.passenger`, `in.juspay.nammayatri`, `com.mowbly.blusmart`, and `com.shoffr.customer`
- [x] Zero API keys or secrets hardcoded in Git source
- [x] Privacy disclosures and local data purge mechanism available in Settings

## 3. Crash & Error Resilience
- [x] All network/provider exceptions handled with typed error states (`ProviderError`, `SearchUiState.Error`)
- [x] Timeouts enforced across all async operations (4s max per provider via `withTimeoutOrNull`)
- [x] Offline & empty states implemented for all UI screens
- [x] Missing mapping credentials never crash the app

## 4. Accessibility & UI Polish
- [x] Map-first home screen with spatial simplicity and floating search panel
- [x] Draggable 3-state bottom sheet with collapsed, expanded, and results states
- [x] Preserved map canvas during fare comparison with candidate pickup pins and walking radius ring
- [x] Minimum touch target sizes (≥ 48dp on all buttons and chips)
- [x] TalkBack content descriptions on all icons and action buttons
- [x] Contrast ratio ≥ 4.5:1 with custom Obsidian & Emerald theme
- [x] Material 3 navigation bar and edge-to-edge layout

## 5. Verification Gates
- [x] All 37 Unit tests passing in local Gradle: `./gradlew test` (0 failures, 0 errors)
- [x] Debug APK assembly verified: `./gradlew assembleDebug` (20MB)
- [x] Package name verified in built APK metadata (`com.sushanth.hopshare`)
