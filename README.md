# HopShare 🚖

> **"What is the cheapest practical ride for my group, from where I am willing to walk, right now?"**

HopShare is an autonomous, smart ride-price comparison and discovery Android application designed to empower urban commuters with transparent, multi-provider fare comparisons and intelligent walking-savings recommendations across India's leading ride-hailing networks.

---

## 🌟 Core Features

- **Multi-Provider Comparison**: Unified comparison across **Uber**, **Ola**, **Rapido**, **Namma Yatri**, **BluSmart**, and **Shoffr**.
- **Walking-Radius Cheaper Pickup Discovery**: Suggests alternative pickup points within 50m–800m where surge pricing drops or tariffs are lower, displaying net savings after accounting for walking time.
- **Group-Size First Selection**: Strict passenger capacity enforcement (1 to 6+ passengers) to eliminate guessing vehicle taxonomies.
- **Interactive Dual Map Canvas**: Unified map interface featuring interactive vector map rendering and native OpenStreetMap/Google Maps support.
- **Direct Booking & Seamless App Handoff**: Deep-links directly into partner apps with pre-filled pickup and drop-off coordinates, plus Beckn protocol direct booking orchestration.
- **Price History & Route Trends**: Privacy-first, local observation recording tracking median fares and surge trends over time.
- **Honest Pricing Policy**: Zero fabricated live rates, transparent fee disclosures, clear estimation source badges, and privacy-preserving architecture.

---

## 🏗️ Architecture & Technology Stack

HopShare follows **Modern Android Architecture** and **Clean Architecture** patterns with strict unidirectional data flow (UDF).

- **Language & Runtime**: Kotlin 2.2+, OpenJDK 25
- **UI Framework**: Jetpack Compose & Material 3 (Compose BOM 2026.02.01)
- **Architecture**: Clean Architecture (Presentation $\to$ Domain $\to$ Data $\to$ Provider Adapters)
- **Concurrency**: Kotlin Coroutines & Reactive `StateFlow` / `SharedFlow`
- **Location & Maps**: OpenStreetMap (osmdroid) & Google Maps Compose with custom gesture canvas projection
- **Dependency Injection**: Constructor-based Dependency Injection via `AppContainer`
- **Build System**: Android Gradle Plugin (AGP) 9.4+, Gradle 9.6+, Version Catalog (`libs.versions.toml`)

---

## 📁 Repository File Map

```text
HopShare/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── AndroidManifest.xml
│   │   │   ├── java/com/sushanth/hopshare/
│   │   │   │   ├── HopShareApplication.kt
│   │   │   │   ├── MainActivity.kt
│   │   │   │   ├── di/
│   │   │   │   │   └── AppContainer.kt                   # Service locator & dependency injection
│   │   │   │   ├── domain/
│   │   │   │   │   ├── booking/                          # Direct booking & partner handoff
│   │   │   │   │   │   ├── BookingModels.kt
│   │   │   │   │   │   └── BookingOrchestrator.kt
│   │   │   │   │   ├── fare/                             # Ranking & walking savings calculation
│   │   │   │   │   │   └── FareEngine.kt
│   │   │   │   │   ├── model/                            # Clean domain entities
│   │   │   │   │   │   ├── FareEstimate.kt
│   │   │   │   │   │   ├── LocationPoint.kt
│   │   │   │   │   │   ├── PickupPoint.kt
│   │   │   │   │   │   ├── PriceObservation.kt
│   │   │   │   │   │   ├── ProviderType.kt
│   │   │   │   │   │   ├── RideComparisonResult.kt
│   │   │   │   │   │   ├── RideOption.kt
│   │   │   │   │   │   └── VehicleCategory.kt
│   │   │   │   │   └── usecase/                          # Domain business logic use cases
│   │   │   │   │       ├── CompareRidesUseCase.kt
│   │   │   │   │       └── GetPriceHistoryUseCase.kt
│   │   │   │   ├── data/
│   │   │   │   │   ├── local/                            # Datastore preferences & price repository
│   │   │   │   │   │   ├── PriceHistoryRepository.kt
│   │   │   │   │   │   └── UserPreferencesRepository.kt
│   │   │   │   │   ├── location/                         # Geolocation, POI search, & routing
│   │   │   │   │   │   ├── LocationService.kt
│   │   │   │   │   │   ├── PedestrianRoutingService.kt
│   │   │   │   │   │   ├── PickupCandidateGenerator.kt
│   │   │   │   │   │   └── PlacesSearchService.kt
│   │   │   │   │   └── provider/                         # Mobility provider adapters & tariffs
│   │   │   │   │       ├── BluSmartAdapter.kt
│   │   │   │   │       ├── NammaYatriAdapter.kt
│   │   │   │   │       ├── OlaAdapter.kt
│   │   │   │   │       ├── ProviderManager.kt
│   │   │   │   │       ├── RapidoAdapter.kt
│   │   │   │   │       ├── RideProviderAdapter.kt
│   │   │   │   │       ├── ShoffrAdapter.kt
│   │   │   │   │       ├── TariffEngine.kt
│   │   │   │   │       └── UberAdapter.kt
│   │   │   │   └── ui/
│   │   │   │       ├── HopShareApp.kt                    # Root navigation & app scaffold
│   │   │   │       ├── ads/                              # AdMob integration & sponsor fallbacks
│   │   │   │       │   └── HopShareAdBanner.kt
│   │   │   │       ├── components/                       # Reusable UI widgets
│   │   │   │       │   ├── DirectBookingDialog.kt
│   │   │   │       │   ├── FilterTabPill.kt
│   │   │   │       │   ├── FloatingRoutePanel.kt
│   │   │   │       │   ├── HeroRecommendationCard.kt
│   │   │   │       │   ├── PrimaryRidePreferenceSelector.kt
│   │   │   │       │   ├── RideDiscoveryBottomSheet.kt
│   │   │   │       │   ├── RideOptionCard.kt
│   │   │   │       │   └── SponsoredPlacementCard.kt
│   │   │   │       ├── map/                              # Map canvases (Google Maps & OSM)
│   │   │   │       │   ├── GoogleMapsCanvas.kt
│   │   │   │       │   ├── HopShareMapView.kt
│   │   │   │       │   ├── InteractiveMapCanvas.kt
│   │   │   │       │   ├── MapCredentialsHelper.kt
│   │   │   │       │   ├── MapModels.kt
│   │   │   │       │   ├── OsmConfig.kt
│   │   │   │       │   └── OsmMapView.kt
│   │   │   │       ├── screen/                           # Primary application screens
│   │   │   │       │   ├── HistoryScreen.kt
│   │   │   │       │   ├── LocationSelectionScreen.kt
│   │   │   │       │   ├── ResultsScreen.kt
│   │   │   │       │   ├── SearchScreen.kt
│   │   │   │       │   └── SettingsScreen.kt
│   │   │   │       ├── theme/                            # Material 3 colors, typography, theme
│   │   │   │       │   ├── Color.kt
│   │   │   │       │   ├── Theme.kt
│   │   │   │       │   └── Type.kt
│   │   │   │       └── viewmodel/                        # State holders & UI logic
│   │   │   │           ├── HistoryViewModel.kt
│   │   │   │           └── RideSearchViewModel.kt
│   │   │   └── res/                                      # Android drawables, values, layouts
│   │   └── test/java/com/sushanth/hopshare/              # Unit test suites
│   │       ├── BookingOrchestratorTest.kt
│   │       ├── CompareRidesUseCaseTest.kt
│   │       ├── ExampleUnitTest.kt
│   │       ├── FareEnginePreferenceTest.kt
│   │       ├── FareEngineTest.kt
│   │       ├── MapArchitectureTest.kt
│   │       ├── PickupDiscoveryTest.kt
│   │       ├── PlacesSearchServiceTest.kt
│   │       ├── PriceHistoryTest.kt
│   │       ├── ProviderAdapterTest.kt
│   │       └── RideSearchViewModelTest.kt
│   └── build.gradle.kts
├── docs/engineering/                                     # Complete technical documentation suite
│   ├── 00_MASTER_CONTEXT.md
│   ├── 01_FILE_MAP.md
│   ├── 02_IMPLEMENTATION_PLAN.md
│   ├── 03_IMPLEMENTATION_LOG.md
│   ├── 04_ARCHITECTURE_AND_DATA_FLOW.md
│   ├── 05_PROVIDER_INTEGRATIONS.md
│   ├── 06_TESTING_AND_QUALITY.md
│   ├── 07_DECISIONS_AND_ADR.md
│   ├── 08_KNOWN_ISSUES_AND_RISKS.md
│   ├── 09_RELEASE_READINESS.md
│   ├── 10_NEXT_ACTION.md
│   ├── 11_PRODUCT_REQUIREMENTS.md
│   ├── 12_UI_UX_SPECIFICATION.md
│   ├── 13_FARE_ENGINE_SPECIFICATION.md
│   ├── 14_DATA_GOVERNANCE.md
│   ├── 15_ADAPTIVE_PLAN_HISTORY.md
│   └── 16_ADS_SETUP_GUIDE.md
├── gradle/
│   ├── wrapper/
│   └── libs.versions.toml
├── .gitignore
├── build.gradle.kts
├── gradle.properties
├── gradlew
└── settings.gradle.kts
```

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio Ladybug | 2024.2+** or newer
- **JDK 17 or JDK 21+** (e.g. OpenJDK 25)
- **Android SDK API 35 / 37**

### Building the Project
Clone the repository and run the test suite:

```bash
git clone https://github.com/sushanthhegde489-dot/HopShare.git
cd HopShare

# Run unit tests
./gradlew testDebugUnitTest

# Assemble debug APK
./gradlew assembleDebug
```

---

## 📄 License
This project is licensed under the Apache License 2.0 or MIT License. See [LICENSE](LICENSE) for details.
