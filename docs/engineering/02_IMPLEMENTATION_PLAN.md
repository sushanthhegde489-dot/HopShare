# 02 — IMPLEMENTATION PLAN: HOPSHARE

This roadmap breaks HopShare development into structured phases, milestones, and verifiable tasks.

## Phase 0: Discovery, Toolchain & Baseline
- [x] **TASK-001**: Inspect repository structure, toolchain, JDK version, and SDK configurations. (Verified: OpenJDK 25 + Android SDK 37).
- [x] **TASK-002**: Validate baseline Gradle build and test execution (`./gradlew test`). (Verified: 24 tasks passed).
- [x] **TASK-003**: Initialize Git version control and establish baseline commit. (Verified: commit 0500dc7).
- [x] **TASK-004**: Author full canonical engineering documentation suite (`docs/engineering/00` through `15`).

## Phase 1: Architecture, Core Domain Models & Contracts
- [x] **TASK-101**: Define Domain Models (`LocationPoint`, `FareEstimate`, `RideOption`, `ProviderType`, `VehicleCategory`, `PickupPoint`, `PriceObservation`, `RoutePriceSummary`).
- [x] **TASK-102**: Define Provider Adapter Interface (`RideProviderAdapter`) and typed representations.
- [x] **TASK-103**: Define Repository and Service contracts (`PriceHistoryRepository`, `CompareRidesUseCase`, `GetPriceHistoryUseCase`).
- [x] **TASK-104**: Setup Clean App Container & Dependency Injection (`AppContainer`, `HopShareApplication`).

## Phase 2: Fare Normalization, Walking Filter & Ranking Engine
- [x] **TASK-201**: Implement Passenger Capacity Filtering (group-size verification, legal passenger constraints).
- [x] **TASK-202**: Implement Walking Radius & Pedestrian Distance Evaluation.
- [x] **TASK-203**: Implement Total Cost Normalization, Fee handling, and Currency validation.
- [x] **TASK-204**: Implement Deterministic Recommendation Ranking (cheapest total price, walking distance trade-off, tie-breaking, freshness).
- [x] **TASK-205**: Author comprehensive Unit Tests for Fare Engine (`FareEngineTest` — 6 tests passed).

## Phase 3: Provider Integrations & Deep-Link Adapters
- [x] **TASK-301**: Implement Uber Adapter (`UberAdapter`): Deep linking with pickup/drop-off coordinates; capacity rules.
- [x] **TASK-302**: Implement Ola Adapter (`OlaAdapter`): Ola deep link intent format (`olacabs://app/launch`).
- [x] **TASK-303**: Implement Rapido Adapter (`RapidoAdapter`): Rapido intent schema (`rapido://ride`), bike/auto/cab services.
- [x] **TASK-304**: Implement Namma Yatri Adapter (`NammaYatriAdapter`): Beckn protocol alignment, 0% commission note, app deep-link.
- [x] **TASK-305**: Implement BluSmart Adapter (`BluSmartAdapter`): Zero surge EV fleet, deep-link and web booking fallback.
- [x] **TASK-306**: Implement Shoffr Adapter (`ShoffrAdapter`): Premium airport/city EV fleet, web booking fallback.
- [x] **TASK-307**: Implement Composite Provider Manager with bounded concurrency, individual timeouts (4s), cancellation, and partial-result resilience.
- [x] **TASK-308**: Author Unit Tests for each Provider Adapter (`ProviderAdapterTest` — 7 tests passed).

## Phase 4: Nearby Pickup Candidate Discovery
- [x] **TASK-401**: Implement Spatial Candidate Generator (`PickupCandidateGenerator`: generating radial candidates with pedestrian winding factor 1.25x).
- [x] **TASK-402**: Implement Pedestrian Walking Route Estimator (Haversine formula + walking speed 4.5 km/h -> walking minutes).
- [x] **TASK-403**: Implement Candidate Fare Evaluator & Savings Calculator (identifies when walking saves money compared to current location).
- [x] **TASK-404**: Author Unit Tests for Candidate Discovery (`PickupDiscoveryTest` — 4 tests passed).

## Phase 5: Historical Pricing & Persistent Analytics
- [x] **TASK-501**: Implement Privacy-Preserving Route & Area Identifier (coordinate truncation to 2 decimals ~1.1km grid).
- [x] **TASK-502**: Implement Persistent Price History Repository (`InMemoryPriceHistoryRepository`).
- [x] **TASK-503**: Implement Aggregation & Trend Engine (median fare, min/max spread, sample counts, provider averages).
- [x] **TASK-504**: Author Unit Tests for Historical Analytics (`PriceHistoryTest` — 4 tests passed).

## Phase 6: Core User Experience & Jetpack Compose UI
- [x] **TASK-601**: Configure Theme, Typography, Color Palette (HopShare Obsidian/Emerald Material 3 theme in `Color.kt` and `Theme.kt`).
- [x] **TASK-602**: Implement Location & Destination Selector with fast transit hub presets (`SearchScreen`).
- [x] **TASK-603**: Implement Passenger Count & Walking Radius interactive chips (`SearchScreen`).
- [x] **TASK-604**: Implement Comparison Results Screen (`ResultsScreen`):
  - Top Recommendation Hero Card with prominent walking savings.
  - Provider Fare Comparison List with clear provider badges, vehicle capacity, ETA, and total fare.
  - Pickup Point & Vehicle Category filter pills.
  - Caveats, freshness indicators, and deep-link booking triggers.
- [x] **TASK-605**: Implement Price History Screen (`HistoryScreen`) with route trend cards and sample stats.
- [x] **TASK-606**: Implement Settings & Data Governance Screen (`SettingsScreen`) with data purge button and privacy policy disclosures.

## Phase 7: Non-Intrusive Monetization & Sponsored Placements
- [x] **TASK-701**: Implement Modular Ad / Sponsorship Component (`SponsoredPlacementCard`).
- [x] **TASK-702**: Implement Native Sponsored Placement Card (labeled `SPONSORED`, strictly excluded from organic recommendation ranking).
- [x] **TASK-703**: Verify graceful ad-free fallback without layout breakage.

## Phase 8: Android Integration, Permissions & Manifest Hardening
- [x] **TASK-801**: Configure AndroidManifest.xml: Location permissions (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`), queries for provider apps (`com.ubercab`, `com.olacabs.customer`, `com.rapido.passenger`, `in.juspay.nammayatri`, `com.mowbly.blusmart`, `com.shoffr.customer`).
- [x] **TASK-802**: Implement Deep Link Intent Dispatcher with web fallback (`HopShareApp.launchProviderBooking`).
- [x] **TASK-803**: Verified Package ID: `com.sushanth.hopshare`.

## Phase 9: Verification, Quality Gates & Release Readiness
- [x] **TASK-901**: Run complete automated test suite (`./gradlew test` — 20 tests passed across all modules).
- [x] **TASK-902**: Run assembleDebug build (`./gradlew assembleDebug` — APK built: 19MB, 0 errors).
- [x] **TASK-903**: Validate Package ID in APK metadata (`com.sushanth.hopshare`).
- [x] **TASK-904**: Update documentation suite with verification evidence.

## Phase 10: Map-First UI Redesign & Architecture Verification
- [x] **TASK-1001**: Implement clean Location Service boundary (`LocationService`, `DefaultLocationService`, `NoOpLocationService`) supporting runtime location permissions and graceful manual pickup fallback.
- [x] **TASK-1002**: Configure Google Maps SDK integration boundary (`MapCredentialsHelper`, `GoogleMapsCanvas`, and `HopShareMapView`) with safe offline fallback when API key is unprovisioned.
- [x] **TASK-1003**: Implement high-contrast interactive dark vector map canvas (`InteractiveMapCanvas`) with pan/zoom gestures, planar Mercator projection, walking radius circle, route polyline, and candidate pins.
- [x] **TASK-1004**: Implement Floating Route Search Panel (`FloatingRoutePanel`) with editable fields, manual/GPS badges, swap action, and popular transit hub pills.
- [x] **TASK-1005**: Implement Draggable Bottom Sheet (`RideDiscoveryBottomSheet`) with 3 states (`COLLAPSED`, `EXPANDED`, `RESULTS`) preserving the interactive map underneath during comparisons.
- [x] **TASK-1006**: Update `RideSearchViewModel` with reactive candidate updates, sheet states, location retrieval, and structured coroutine cancellation.
- [x] **TASK-1007**: Author new unit tests for ViewModel states, candidate selection, location fallback, and map projection (`RideSearchViewModelTest`, `MapArchitectureTest` — 37 total tests passing).
- [x] **TASK-1008**: Build and verify debug APK (`./gradlew assembleDebug` — 20MB, verified Package ID `com.sushanth.hopshare`).

## Phase 11: Complete Map, Booking, Settings & Monetization Implementation
- [x] **TASK-1101**: OpenStreetMap (OSM) integration via `osmdroid` with Mapnik tile provider, attribution overlay (`© OpenStreetMap contributors`), camera controls, and replaceable pedestrian routing service interface (`PedestrianRoutingService`).
- [x] **TASK-1102**: Dedicated Uber-style location selection screen (`LocationSelectionScreen`) with vertical route connector line, swap button, clear button, current GPS action, map pin drop, saved home/work, recent history, and debounced transit hub search.
- [x] **TASK-1103**: Primary ride preference selector (`PrimaryRidePreferenceSelector`) with mutually exclusive toggle: Group Size (Passenger Count) vs Ride Type (Vehicle Category). Domain safety checks strictly rejecting multi-passenger groups selecting a bike.
- [x] **TASK-1104**: Comprehensive 6-provider capability investigation and honest booking architecture (`BookingOrchestrator`, `BookingModels`, `DirectBookingDialog`): Beckn protocol direct in-app booking for Namma Yatri, transparent official deep-link handoff for Uber, Ola, Rapido, BluSmart, Shoffr.
- [x] **TASK-1105**: Comprehensive grouped settings menu (`SettingsScreen`) with Jetpack DataStore persistence (`UserPreferencesRepository` for theme, preference mode, group size, walking radius, saved home/work, currency, distance units).
- [x] **TASK-1106**: Anchored adaptive Google AdMob bottom banner (`HopShareAdBanner`) with official test ID (`ca-app-pub-3940256099942544/6300978111`), graceful fallback sponsor banner, and sensitive transaction step concealment.
- [x] **TASK-1107**: Author complete developer guide `docs/engineering/16_ADS_SETUP_GUIDE.md` (Sections A through F).
- [x] **TASK-1108**: Automated testing expansion (46 unit tests passing across 11 test suites) and debug APK assembly (`assembleDebug` — 25MB, verified package `com.sushanth.hopshare`).
