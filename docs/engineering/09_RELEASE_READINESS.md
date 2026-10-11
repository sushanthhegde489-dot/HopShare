# 09 — RELEASE READINESS CHECKLIST: HOPSHARE

This checklist tracks readiness for production distribution and release verification.

## 1. Application Identity & Configuration
- [x] Application ID verified: `com.sushanth.hopshare`
- [x] Target SDK: 37
- [x] Min SDK: 24
- [x] Version Code: 1, Version Name: 1.0.0
- [ ] Release ProGuard / R8 rules configured without stripping domain models

## 2. Permissions & Security
- [ ] Manifest permissions limited to `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `INTERNET`
- [ ] Queries block declared in `AndroidManifest.xml` for `com.ubercab`, `com.olacabs.customer`, `com.rapido.passenger`, `in.juspay.nammayatri`, `com.mowbly.blusmart`
- [ ] Network Security Config: Strict HTTPS enforced
- [ ] Zero API keys or secrets hardcoded in Git source

## 3. Crash & Error Resilience
- [ ] All network/provider exceptions handled with typed error states (`ProviderError`)
- [ ] Timeouts enforced across all async operations (4s max per provider)
- [ ] Offline & empty states implemented for all UI screens

## 4. Accessibility & UI Polish
- [ ] Minimum touch target sizes (≥ 48dp)
- [ ] TalkBack content descriptions on all icons and action buttons
- [ ] Contrast ratio ≥ 4.5:1 for light and dark themes
- [ ] Dynamic font scaling support

## 5. Verification Gates
- [ ] All Unit tests passing in CI / local Gradle: `./gradlew test`
- [ ] Debug APK assembly verified: `./gradlew assembleDebug`
- [ ] Package name verified in built APK manifest
