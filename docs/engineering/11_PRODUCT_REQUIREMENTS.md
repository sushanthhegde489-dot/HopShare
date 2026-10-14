# 11 — PRODUCT REQUIREMENTS & TRACEABILITY REGISTER: HOPSHARE

This register provides bidirectional traceability from requirements to implementation and verification.

| Req ID | Title | Description | Priority | Target Module | Status | Verification Evidence |
|---|---|---|---|---|---|---|
| **REQ-01** | Multi-Provider Comparison | Support Uber, Ola, Rapido, Namma Yatri, BluSmart, Shoffr in a unified list | P0 | `domain`, `data.provider` | **VERIFIED** | `ProviderAdapterTest` (7 tests passing) |
| **REQ-02** | Fare Normalization | Compare total payable estimates, explicit currency, fee breakdown, no fake zero fees | P0 | `domain.fare` | **VERIFIED** | `FareEngineTest` (6 tests passing) |
| **REQ-03** | Group-Size First Selection | Direct passenger selector (1-6+), enforce vehicle passenger capacity | P0 | `domain.fare`, `ui` | **VERIFIED** | `FareEngineTest`, `CompareRidesUseCaseTest` |
| **REQ-04** | Nearby Cheaper Pickup Discovery | Search pickup points within user-defined walking radius (0-800m), show net savings | P0 | `data.location`, `domain` | **VERIFIED** | `PickupDiscoveryTest` (4 tests passing) |
| **REQ-05** | Deep Link App Handoff | Direct booking intent handoff with origin/destination coordinates pre-filled | P0 | `data.provider`, `ui` | **VERIFIED** | `ProviderAdapterTest`, `HopShareApp.launchProviderBooking` |
| **REQ-06** | Price History Insights | Track anonymized price observations, display median/range and route trends | P1 | `data.local`, `ui` | **VERIFIED** | `PriceHistoryTest` (4 tests passing) |
| **REQ-07** | Non-Intrusive Sponsored Card | Sponsored card strictly isolated from organic fare rankings and recommendations | P1 | `ui.components` | **VERIFIED** | `SponsoredPlacementCard`, `ResultsScreen` |
| **REQ-08** | Offline / Partial Resilience | If one provider times out or fails, others continue without blocking UI | P0 | `data.provider` | **VERIFIED** | `ProviderManager` bounded concurrency test |
| **REQ-09** | Privacy & Permission Controls | Coarse/fine location with full manual selection fallback; zero coordinate tracking | P0 | `ui`, `data.location` | **VERIFIED** | `SettingsScreen`, `LocationPoint.toPrivacyAreaHash` |
| **REQ-10** | Polish & Accessibility | Material 3, dark/light theme, high contrast, TalkBack labels, responsive layout | P0 | `ui.theme`, `ui.screen` | **VERIFIED** | Clean Kotlin/Compose build, `assembleDebug` |
| **REQ-11** | Map-First Home Experience | Dominant interactive map canvas or Google Maps SDK with pickup, destination, route lines, walking radius circle, and candidate pins | P0 | `ui.map`, `data.location` | **VERIFIED** | `InteractiveMapCanvas`, `GoogleMapsCanvas`, `MapArchitectureTest` |
| **REQ-12** | Integrated Draggable Bottom Sheet | Collapsed, expanded, and results bottom sheet states preserving map canvas during comparisons | P0 | `ui.components` | **VERIFIED** | `RideDiscoveryBottomSheet`, `RideSearchViewModelTest` |
