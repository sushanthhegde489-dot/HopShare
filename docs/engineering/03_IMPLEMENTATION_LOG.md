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
