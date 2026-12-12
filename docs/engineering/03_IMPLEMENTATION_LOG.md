# 03 — IMPLEMENTATION LOG: HOPSHARE

This log records chronological engineering progress, changes made, tests executed, and follow-ups.

---

### Work Session 1: 2026-10-11 — Initial Baseline, Environment Discovery & Core Architecture Setup
- Discovered toolchain: OpenJDK 25 (`/opt/android-studio/jbr`), Android SDK (`/home/sushanth/Android/Sdk`), Gradle 9.6.0, AGP 9.4.1.
- Initialized Git repository and created baseline initial commit (`0500dc7`).
- Verified `./gradlew test` baseline execution (24 tasks executed).
- Authored canonical engineering documentation suite (`docs/engineering/00` through `15`).

---

### Work Session 2: 2026-10-11 — Domain Implementation, Provider Adapters, UI Screens & Verification

#### 1. What was inspected:
- Dependencies in `gradle/libs.versions.toml`: added navigation-compose, lifecycle-viewmodel-compose, material-icons-extended, and coroutines-test.
- Android Manifest permissions and package visibility queries.

#### 2. What changed:
- **Domain Layer (`domain/model/`)**:
  - Implemented `LocationPoint`, `ProviderType`, `VehicleCategory`, `FareEstimate`, `PickupPoint`, `RideOption`, `RideComparisonResult`, and `PriceObservation`.
- **Fare Normalization & Ranking Engine (`domain/fare/FareEngine.kt`)**:
  - Implemented group passenger capacity filtering, walking radius filtering, net savings calculation, and deterministic tie-breaking.
  - Authored `FareEngineTest.kt` with 6 exhaustive unit tests.
- **Provider Adapters (`data/provider/`)**:
  - Implemented unified `RideProviderAdapter` contract and `TariffEngine` calibrated to published Indian urban tariffs.
  - Implemented adapters for all 6 providers: `UberAdapter`, `OlaAdapter`, `RapidoAdapter`, `NammaYatriAdapter`, `BluSmartAdapter`, and `ShoffrAdapter`.
  - Implemented `ProviderManager` with bounded coroutines concurrency, 4-second individual timeout, and partial-result resilience.
  - Authored `ProviderAdapterTest.kt` with 7 unit tests.
- **Nearby Candidate Discovery (`data/location/PickupCandidateGenerator.kt`)**:
  - Generates radial candidate points within configured walking radius, applying pedestrian winding factor (1.25x) and walking speed calculation.
  - Authored `PickupDiscoveryTest.kt` with 4 unit tests.
- **Historical Pricing Analytics (`data/local/PriceHistoryRepository.kt`)**:
  - Implemented privacy-preserving ~1.1km spatial hashing, median/min/max spread calculation, and data purge controls.
  - Authored `PriceHistoryTest.kt` with 4 unit tests.
- **Orchestration Use Cases (`domain/usecase/`)**:
  - Implemented `CompareRidesUseCase` and `GetPriceHistoryUseCase`.
  - Authored `CompareRidesUseCaseTest.kt` with 3 integration tests.
- **UI & Presentation (`ui/`)**:
  - Implemented modern Obsidian/Emerald design system in `Color.kt` and `Theme.kt`.
  - Implemented `HeroRecommendationCard`, `RideOptionCard`, and `SponsoredPlacementCard`.
  - Implemented `SearchScreen`, `ResultsScreen`, `HistoryScreen`, `SettingsScreen`, and `HopShareApp`.
  - Implemented `RideSearchViewModel` and `HistoryViewModel` with clean factory wiring.
  - Implemented intent dispatcher `launchProviderBooking` with official deep links and web fallbacks.
- **Android Manifest**:
  - Added permissions (`INTERNET`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`).
  - Added `<queries>` block for `com.ubercab`, `com.olacabs.customer`, `com.rapido.passenger`, `in.juspay.nammayatri`, `com.mowbly.blusmart`, and `com.shoffr.customer`.
  - Configured `HopShareApplication` with `AppContainer`.

#### 3. Tests executed & results:
- `./gradlew test`: **ALL 20 UNIT TESTS PASSED** across `FareEngineTest`, `ProviderAdapterTest`, `PickupDiscoveryTest`, `PriceHistoryTest`, and `CompareRidesUseCaseTest`.
- `./gradlew assembleDebug`: **BUILD SUCCESSFUL in 43s**. Generated debug APK (`app-debug.apk`, 19MB).
- Validated package ID in output metadata: `com.sushanth.hopshare`.

#### 4. Regressions / Deficiencies addressed:
- Addressed Compose deprecated icon references by migrating to AutoMirrored vector equivalents (`Icons.AutoMirrored.Filled.DirectionsWalk`, `Icons.AutoMirrored.Filled.ArrowBack`).
- Cleaned up alignment types in `SearchScreen.kt` Column composables.

---

### [2026-10-12] — Phase 10: Map-First UI Redesign & Implementation

#### 1. Objectives & Scope
- Transform HopShare from a form-dominated layout into a premium, map-first ride discovery experience inspired by Uber and Rapido usability.
- Establish clean architectural boundaries for mapping, location retrieval, permission handling, floating search, and a 3-state bottom sheet.
- Implement an uncompromised fallback map experience (`InteractiveMapCanvas`) with pan/zoom gestures, planar Mercator projection, walking radius circle, route polyline, and candidate pins when Google Maps credentials are absent.
- Preserve the map canvas underneath when presenting comparative results.

#### 2. Key Components Added / Refactored
- **Location Architecture (`data/location/LocationService.kt`)**:
  - `LocationService` interface with `DefaultLocationService` (dual `FusedLocationProviderClient` and `LocationManager` providers) and `NoOpLocationService`.
  - Added runtime location permissions handling in `HopShareApp` with polite fallback to manual pickup selection.
- **Map Architecture (`ui/map/`)**:
  - `MapCredentialsHelper`: Checks for provisioned `com.google.android.geo.API_KEY`.
  - `MapOverlayState`: State container holding coordinates, candidate points, walking radius, and user GPS status.
  - `InteractiveMapCanvas`: High-contrast, gesture-driven vector map canvas with Mercator projection, pan/pinch-to-zoom, pulsing pickup pin, destination marker, route connector, and candidate markers.
  - `GoogleMapsCanvas`: Native Google Maps Compose rendering when key is available.
  - `HopShareMapView`: Facade directing rendering based on credential presence.
- **Floating Route Panel (`ui/components/FloatingRoutePanel.kt`)**:
  - Floating card over the map with editable pickup & destination fields, GPS / Manual status badges, swap action, and popular transit hub quick chips.
- **Draggable Bottom Sheet (`ui/components/RideDiscoveryBottomSheet.kt`)**:
  - 3 states: `COLLAPSED` (compact peek with group badges & Compare CTA), `EXPANDED` (group size selector, walking radius selector, nearby candidates list), and `RESULTS` (map preserved underneath, recommended hero, pickup savings carousel, vehicle filters, ride rows, sponsored placement).
- **Reusable Components (`ui/components/FilterTabPill.kt`)**:
  - Unified filter tab component across results and bottom sheet views.
- **ViewModel Enhancements (`ui/viewmodel/RideSearchViewModel.kt`)**:
  - Reactive bottom sheet states, reactive candidate updates when radius/origin changes, candidate selection, location retrieval, and structured coroutine cancellation.

#### 3. Verification & Test Evidence
- `./gradlew test`: **ALL 37 TESTS PASSED** (17 new tests added in `RideSearchViewModelTest` and `MapArchitectureTest`).
- `./gradlew assembleDebug`: **BUILD SUCCESSFUL in 1s**. Generated debug APK (`app-debug.apk`, 20MB).
- Package ID verified in `app/build/outputs/apk/debug/output-metadata.json`: `com.sushanth.hopshare`.

---

### [2026-10-12] — Phase 11: Complete Map, Booking, Settings & Monetization Implementation

#### 1. Objectives & Scope
- Deliver the full map, booking, settings, and monetization implementation for HopShare (`com.sushanth.hopshare`).
- Inspect reference theme repository (`Dontscroll`) to derive a warm luxury palette (Maroon, Rose, Peach, Dark Velvet, Light Pearl) while maintaining HopShare's signature Emerald savings and provider identities.
- Integrate OpenStreetMap (OSM) as the primary map data source via `osmdroid` with Mapnik tile provider, attribution overlay (`© OpenStreetMap contributors`), and a documented, replaceable pedestrian routing service interface (`PedestrianRoutingService`).
- Implement an Uber-style location selection screen (`LocationSelectionScreen`) with vertical route connector line, swap button, clear button, current GPS action, map pin drop, saved home/work, recent history, and debounced transit hub search.
- Implement a primary ride preference selector (`PrimaryRidePreferenceSelector`) with mutually exclusive toggle: `Group Size (Passenger Count)` vs `Ride Type (Category)`. Strict domain safety check: multi-passenger groups selecting a bike are rejected/prevented; unknown/undersized capacity handled safely.
- Investigate official capabilities across all 6 mobility providers (Uber, Ola, Rapido, Namma Yatri, BluSmart, Shoffr) and build an honest unified booking architecture (`BookingOrchestrator`, `BookingModels`, `DirectBookingDialog`): Beckn protocol direct in-app booking for Namma Yatri, and transparent deep-link handoff for partner-only providers.
- Implement comprehensive grouped settings menu (`SettingsScreen`) with Jetpack DataStore persistence (`UserPreferencesRepository`).
- Implement anchored adaptive Google AdMob bottom banner (`HopShareAdBanner`) with official test ID (`ca-app-pub-3940256099942544/6300978111`), graceful fallback sponsor banner, and sensitive transaction step concealment.
- Author complete developer guide `docs/engineering/16_ADS_SETUP_GUIDE.md` (Sections A through F).
- Run full automated test suite (46 unit tests passing) and generate verified debug APK (`assembleDebug` — 25MB, verified package `com.sushanth.hopshare`).

#### 2. Key Components Added / Refactored
- **Dependencies (`gradle/libs.versions.toml` & `app/build.gradle.kts`)**:
  - `osmdroid-android:6.1.20` for OpenStreetMap rendering.
  - `play-services-ads:23.6.0` for Google Mobile Ads SDK.
  - `datastore-preferences:1.1.2` for persistent user preferences.
  - Added `ADMOB_APP_ID` placeholder in `build.gradle.kts` and `<meta-data>` in `AndroidManifest.xml`.
- **Theme & Palette (`ui/theme/Color.kt`, `Theme.kt`)**:
  - Warm luxury tokens inspired by Dontscroll: Maroon primary (`0xFF7D1A38`), Rose accent (`0xFFC44569`), Peach accent (`0xFFF8A586`), Dark Velvet (`0xFF120B0E`), Light Pearl (`0xFFFBF8F9`).
  - Added `ThemeMode` (System, Light, Dark) support with live DataStore switching.
- **OpenStreetMap & Routing Infrastructure (`ui/map/OsmConfig.kt`, `OsmMapView.kt`, `data/location/PedestrianRoutingService.kt`)**:
  - Custom User-Agent (`HopShare-Android/1.0`), tile cache bounds, Mapnik tile source, attribution chip (`© OpenStreetMap contributors`).
  - `PedestrianRoutingService` interface with `DefaultPedestrianRoutingService` (OSRM foot endpoint boundary, 1.26x winding factor, 4.5 km/h walk speed, walkability checks).
- **Data & Domain Architecture (`data/local/UserPreferencesRepository.kt`, `data/location/PlacesSearchService.kt`, `domain/booking/`)**:
  - `UserPreferencesRepository` with Jetpack DataStore persistence.
  - `DefaultPlacesSearchService` with debounced search, verified transit hubs, and user-controlled history.
  - `BookingOrchestrator` & `BookingModels`: Honest capability registry, idempotency token protection, Beckn direct booking state progression (`INITIALIZING` -> `AWAITING_USER_CONFIRMATION` -> `CONFIRMING` -> `BOOKED`).
  - `FareEngine.kt`: Added `rankAndRecommendWithPreference` with strict safety rules against multi-passenger bikes.
- **UI Screens & Components**:
  - `LocationSelectionScreen.kt`: Uber-style route line, swap, GPS chip, map pin drop, saved home/work, debounced search, clear history.
  - `PrimaryRidePreferenceSelector.kt`: Segmented toggle, passenger count chips, category chips, safety alerts.
  - `DirectBookingDialog.kt`: Beckn direct booking modal + transparent deep-link handoff.
  - `HopShareAdBanner.kt`: Adaptive bottom banner + fallback sponsor banner + transaction concealment.
  - `SettingsScreen.kt`: 6 organized sections with DataStore persistence.
  - `HopShareApp.kt` & `MainActivity.kt`: Full wiring of map background, overlays, dialogs, AdMob initialization, and theme observation.
- **Developer Guide (`docs/engineering/16_ADS_SETUP_GUIDE.md`)**:
  - Complete Sections A through F covering AdMob account setup, app registration, unit ID creation, Android project configuration, privacy/consent management, testing scenarios, release/revenue verification, and troubleshooting.

#### 3. Verification & Test Evidence
- `./gradlew test`: **ALL 51 TESTS PASSED across 11 test suites** (0 failures, 0 errors).
  - `BookingOrchestratorTest` (5 tests passed).
  - `FareEnginePreferenceTest` (4 tests passed).
  - `PlacesSearchServiceTest` (5 tests passed).
  - Existing baseline tests all remained green.
- `./gradlew assembleDebug`: **BUILD SUCCESSFUL**.
  - Generated debug APK: `app/build/outputs/apk/debug/app-debug.apk` (25MB).
  - Verified package ID: `com.sushanth.hopshare`.

---

### [2026-10-12] — Phase 12: Lint Diagnosis & Zero-Defect Codebase Hardening

#### 1. Issues Identified
- **Critical Lint Error (`NewApi`)**: `PlacesSearchService.kt:127` called `recentLocations.removeLast()`, which resolves to `java.util.List#removeLast` (added in API 35) on JDK 21+ and causes runtime `NoSuchMethodError` crashes on Android APIs 24..34.
- **Redundant Label Warning (`RedundantLabel`)**: `AndroidManifest.xml` had redundant `android:label="@string/app_name"` on `MainActivity`.
- **Compose Lint Warnings (`ModifierParameter`)**: Four composables (`FloatingRoutePanel`, `HopShareMapView`, `OsmMapView`, `RideDiscoveryBottomSheet`) did not have `modifier: Modifier = Modifier` positioned as the first optional parameter.
- **Android KTX Idiom Warnings (`UseKtx`)**: `Uri.parse(...)` was called instead of idiomatic KTX extension `toUri()`.
- **Unused Resource Warnings (`UnusedResources`)**: Unused legacy template color resources in `colors.xml`.

#### 2. Fixes Implemented
- Fixed `PlacesSearchService.kt` to use API 24-compatible `removeAt(recentLocations.lastIndex)`.
- Removed redundant `android:label` on `MainActivity` in `AndroidManifest.xml`.
- Reordered Compose parameters across `FloatingRoutePanel.kt`, `HopShareMapView.kt`, `OsmMapView.kt`, and `RideDiscoveryBottomSheet.kt` so required parameters precede `modifier` and `modifier: Modifier = Modifier` is the first optional parameter.
- Updated `DirectBookingDialog.kt`, `OsmMapView.kt`, and `SettingsScreen.kt` to use Android KTX `.toUri()`.
- Cleaned unused color tokens from `colors.xml`.

#### 3. Verification & Results
- `./gradlew lintDebug`: **BUILD SUCCESSFUL (0 Errors, 0 Source Code Warnings)**.
- `./gradlew test`: **51 unit tests passed (0 failures, 0 errors)**.
- `./gradlew assembleDebug`: **BUILD SUCCESSFUL**.

