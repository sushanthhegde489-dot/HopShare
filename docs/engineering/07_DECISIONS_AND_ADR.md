# 07 — DECISIONS AND ARCHITECTURAL DECISION RECORDS (ADR)

## ADR-001: Pure Kotlin Domain Layer with AppContainer DI
- **Status**: Accepted
- **Context**: HopShare requires high-speed unit test execution and zero build friction. External DI frameworks like Dagger/Hilt or Koin introduce annotation processing, code generation overhead, or runtime reflection.
- **Decision**: Use constructor injection coordinated by a clean, singleton `AppContainer` initialized in `HopShareApplication`.
- **Consequences**:
  - Instant test instantiation with test doubles/fakes.
  - No slow kapt/ksp build steps.
  - Zero magic; 100% deterministic dependency graph.

## ADR-002: Honest Representation of Mobility Providers
- **Status**: Accepted
- **Context**: Mobility providers (Uber, Ola, Rapido, Namma Yatri, BluSmart, Shoffr) have proprietary APIs with strict commercial terms or anti-scraping protections.
- **Decision**: HopShare will never scrape private mobile endpoints or claim unauthenticated access is a "live contractual booking bid". We implement calibrated tariff estimation models combined with direct official deep-link app-dispatch intents. Fares are clearly marked as `[Estimated Tariff]` and deep links as `[Deep-Link Booking]`.
- **Consequences**:
  - 100% legal compliance and durability.
  - Builds user trust.
  - Seamless handoff to official provider apps with pre-filled origin and destination.

## ADR-003: Privacy-Preserving Price History Aggregation
- **Status**: Accepted
- **Context**: Tracking users' exact pickup and drop-off coordinates can compromise privacy.
- **Decision**: All price history observations truncate coordinates to 2 decimal places (~1.1 km bounding box) and compute aggregate statistics (median, min, max, sample count) without storing user identity.
- **Consequences**:
  - Anonymized historical trend analysis without location leakage.
  - Clean compliance with Indian DPDP Act and GDPR principles.

## ADR-004: Strict Isolation of Advertising from Recommendation Ranking
- **Status**: Accepted
- **Context**: Monetization must not corrupt the core value proposition of showing the truly cheapest ride.
- **Decision**: Advertisements are delivered through a standalone `SponsoredPlacementCard` placed outside the primary recommendation hero card. The organic ranking algorithm operates on a pure comparator that has no awareness of sponsorship.
- **Consequences**:
  - Uncompromised recommendation integrity.
  - Clean separation of concerns in UI and Domain layers.

## ADR-005: Map-First Spatial Architecture & Uncredentialed Fallback Canvas
- **Status**: Accepted
- **Context**: HopShare aims to deliver an Uber/Rapido-class spatial discovery experience. However, Google Maps SDK requires proprietary cloud API keys that may not be provisioned in local open-source developer environments, CI pipelines, or devices lacking Google Play Services.
- **Decision**: Architect a clean facade (`HopShareMapView`) backed by `MapCredentialsHelper`. When legitimate API credentials exist, native `GoogleMapsCanvas` is initialized. When credentials are absent or invalid, the app smoothly renders `InteractiveMapCanvas`—a zero-dependency custom dark vector map canvas supporting pan/pinch-to-zoom gestures, planar Mercator projection, walking radius circles, route polylines, and candidate pickup pins.
- **Consequences**:
  - Zero crashes from missing or rate-limited API keys.
  - 100% usable, interactive map interface in any environment.
  - Retains map canvas continuity during comparisons through a 3-state draggable bottom sheet.
