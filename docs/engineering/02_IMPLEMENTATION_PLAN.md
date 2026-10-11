# 02 — IMPLEMENTATION PLAN: HOPSHARE

This roadmap breaks HopShare development into structured phases, milestones, and verifiable tasks.

## Phase 0: Discovery, Toolchain & Baseline
- [x] **TASK-001**: Inspect repository structure, toolchain, JDK version, and SDK configurations.
- [x] **TASK-002**: Validate baseline Gradle build and test execution (`./gradlew test`).
- [x] **TASK-003**: Initialize Git version control and establish baseline commit.
- [x] **TASK-004**: Author full canonical engineering documentation suite (`docs/engineering/00` through `15`).

## Phase 1: Architecture, Core Domain Models & Contracts
- [ ] **TASK-101**: Define Domain Models (`LocationPoint`, `FareEstimate`, `RideOption`, `ProviderType`, `VehicleCategory`, `PickupCandidate`, `PriceObservation`).
- [ ] **TASK-102**: Define Provider Adapter Interface (`RideProviderAdapter`) and typed result representations (`ProviderResult`, `FareBreakdown`, `ProviderCapability`).
- [ ] **TASK-103**: Define Repository and Service contracts (`RideComparisonRepository`, `PickupCandidateDiscoveryService`, `PriceHistoryRepository`).
- [ ] **TASK-104**: Setup Clean App Container & Dependency Injection (`AppContainer`, `HopShareApplication`).

## Phase 2: Fare Normalization, Walking Filter & Ranking Engine
- [ ] **TASK-201**: Implement Passenger Capacity Filtering (group-size verification, legal passenger constraints).
- [ ] **TASK-202**: Implement Walking Radius & Pedestrian Distance Evaluation (candidate filtering, straight-line vs pedestrian routing adjustments).
- [ ] **TASK-203**: Implement Total Cost Normalization, Fee handling, and Currency validation.
- [ ] **TASK-204**: Implement Deterministic Recommendation Ranking (cheapest total price, walking distance trade-off, tie-breaking, freshness, surge tags).
- [ ] **TASK-205**: Author comprehensive Unit Tests for Fare Engine (`FareEngineTest`) covering all edge cases (equal fares, unknown capacity, currency mismatch, zero savings).

## Phase 3: Provider Integrations & Deep-Link Adapters
- [ ] **TASK-301**: Implement Uber Adapter (`UberAdapter`): Deep linking with client ID & drop-off/pickup coordinates; capability model; official API status.
- [ ] **TASK-302**: Implement Ola Adapter (`OlaAdapter`): Ola deep link intent format (`olacabs://app/launch`), package queries, fallbacks.
- [ ] **TASK-303**: Implement Rapido Adapter (`RapidoAdapter`): Rapido intent schema, bike/auto/cab services, verified app-launch fallback.
- [ ] **TASK-304**: Implement Namma Yatri Adapter (`NammaYatriAdapter`): Beckn protocol / open mobility schema alignment, app deep-link.
- [ ] **TASK-305**: Implement BluSmart Adapter (`BluSmartAdapter`): EV cab hourly/city ride intent & web fallback.
- [ ] **TASK-306**: Implement Shoffr Adapter (`ShoffrAdapter`): Premium airport/city fleet intent & booking fallback.
- [ ] **TASK-307**: Implement Composite Provider Manager with bounded concurrency, individual timeouts (4s), cancellation, and partial-result resilience.
- [ ] **TASK-308**: Author Unit Tests for each Provider Adapter (`ProviderAdapterTest`).

## Phase 4: Nearby Pickup Candidate Discovery
- [ ] **TASK-401**: Implement Spatial Candidate Generator (generating radial pickup candidates at 50m, 100m, 200m, 300m, 500m along road offsets / cardinal directions).
- [ ] **TASK-402**: Implement Pedestrian Walking Route Estimator (Haversine formula + pedestrian walking penalty factor 1.25x + walking speed 4.5 km/h).
- [ ] **TASK-403**: Implement Candidate Fare Evaluator & Savings Calculator (identifies when walking saves money compared to current location).
- [ ] **TASK-404**: Author Unit Tests for Candidate Discovery (`PickupDiscoveryTest`).

## Phase 5: Historical Pricing & Persistent Analytics
- [ ] **TASK-501**: Implement Privacy-Preserving Route & Area Identifier (geohash / coordinate truncation to 2 decimals ~1km grid).
- [ ] **TASK-502**: Implement Persistent Price History Repository (`PriceHistoryRepository` with local JSON/Room storage).
- [ ] **TASK-503**: Implement Aggregation & Trend Engine (median fare, min/max spread, surge time observation, historical sample counts).
- [ ] **TASK-504**: Author Unit Tests for Historical Analytics (`PriceHistoryTest`).

## Phase 6: Core User Experience & Jetpack Compose UI
- [ ] **TASK-601**: Configure Theme, Typography, Color Palette (HopShare Dark/Light Material 3 theme).
- [ ] **TASK-602**: Implement Location & Destination Selector (autocomplete/preset hubs, current location trigger, manual coordinate entry fallback).
- [ ] **TASK-603**: Implement Passenger Count & Walking Radius Sliders/Chips.
- [ ] **TASK-604**: Implement Comparison Results Screen:
  - Top Recommendation Hero Card ("Walk 120m to save ₹65 with Rapido Auto").
  - Provider Fare Comparison List with clear provider badges, vehicle capacity, ETA, and total fare.
  - Pickup Point Switcher (Current vs Alternative Pickups).
  - Caveats, freshness indicators, and deep-link booking triggers.
- [ ] **TASK-605**: Implement Price History Screen with route trend cards and sample stats.
- [ ] **TASK-606**: Implement Settings & Data Governance Screen (retention controls, clear data, privacy policy).

## Phase 7: Non-Intrusive Monetization & Sponsored Placements
- [ ] **TASK-701**: Implement Modular Ad / Sponsorship Interface (`AdBannerProvider`).
- [ ] **TASK-702**: Implement Native Sponsored Placement Card (clearly labeled "Sponsored", strictly excluded from organic recommendation ranking).
- [ ] **TASK-703**: Verify graceful ad-free fallback when ads are disabled or unavailable.

## Phase 8: Android Integration, Permissions & Manifest Hardening
- [ ] **TASK-801**: Configure AndroidManifest.xml: Location permissions (`ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`), queries for provider apps (`com.ubercab`, `com.olacabs.customer`, `com.rapido.passenger`, `in.juspay.nammayatri`, `com.mowbly.blusmart`).
- [ ] **TASK-802**: Implement Runtime Location Permission handler with clear rationale and graceful manual fallback.
- [ ] **TASK-803**: Add Android Intent Dispatcher for external app launch and browser fallback.

## Phase 9: Verification, Quality Gates & Release Readiness
- [ ] **TASK-901**: Run complete automated test suite (`./gradlew test`).
- [ ] **TASK-902**: Run assembleDebug build (`./gradlew assembleDebug`).
- [ ] **TASK-903**: Validate Package ID (`com.sushanth.hopshare`).
- [ ] **TASK-904**: Author Release Readiness & Final Verification Audit.
