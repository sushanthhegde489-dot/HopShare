# 08 — KNOWN ISSUES AND RISKS: HOPSHARE

This document tracks known issues, technical risks, mitigations, and resolution criteria.

| ID | Issue / Risk Description | Severity | Impact | Mitigation Strategy | Owner | Status |
|---|---|---|---|---|---|---|
| RISK-01 | Third-party ride app deep link intent schemes change without notice | Medium | User tapping "Book" opens Play Store or fails to prefill coordinates | Maintain official fallback URLs (web booking or Play Store listing) | `ProviderAdapters` | MONITORED |
| RISK-02 | Location permission denied by user | Low | Automatic current location unavailable | Provide full manual origin/destination selection with popular transit hubs and landmark search | `LocationModule` | MITIGATED |
| RISK-03 | Overwhelming user with too many nearby pickup candidates | Medium | Cognitive overload and UI clutter | Deduplicate candidates within 50m of each other; show only top 3 candidate options ranked by net savings | `PickupDiscovery` | MITIGATED |
| RISK-04 | Pedestrian straight-line distance vs physical barriers (rivers, highways, walls) | High | User recommended to walk through an impassable barrier | Apply pedestrian routing factor (1.25x - 1.4x), clearly label distances as estimated pedestrian walking, and highlight walkable paths | `WalkingEstimator` | MITIGATED |
| RISK-05 | Stale price history confusing users with outdated fares | Medium | Misaligned expectations during peak surge | Clearly tag historical observations with sample dates and recency flags; never display history as current live fare | `PriceHistory` | MITIGATED |
| RISK-06 | Google Maps API key unprovisioned or rate-limited | Medium | Live satellite/street tile loading fails or throws auth exception | Integrated `MapCredentialsHelper` + `HopShareMapView` facade with automatic fallback to high-contrast `InteractiveMapCanvas` | `MapModule` | MITIGATED |
