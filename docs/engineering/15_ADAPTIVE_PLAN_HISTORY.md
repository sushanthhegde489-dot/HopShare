# 15 — ADAPTIVE PLAN HISTORY: HOPSHARE

This log records consequential changes to the technical roadmap, architectural adjustments, and rationale.

---

### Record 01: 2026-10-11 — Architectural Decision: AppContainer over Heavy DI Framework
- **Previous Approach Considered**: Use Hilt / Dagger with annotation processing (`kapt` / `ksp`).
- **New Approach Adopted**: Constructor injection with a clean, strongly-typed `AppContainer` initialized in `HopShareApplication`.
- **Evidence Prompting Change**:
  - OpenJDK 25 and modern AGP 9.4 build environments experience version mismatches and increased build times with older annotation processing tools.
  - AppContainer provides zero reflection, instantaneous compile times, and complete test independence without code generation flakiness.
- **Benefits**: Reliable fast builds, instant test instantiations, 100% deterministic test fakes.
- **Risks**: Manual wiring of ViewModel factories, easily mitigated through factory helpers.
- **Migration Work Required**: None (established from initial greenfield phase).

---

### Record 02: 2026-10-11 — Provider Integration Architecture: Honest Deep-Links & Calibrated Estimates
- **Previous Approach Considered**: Attempting to mock live websocket/private endpoint scraping for closed ride services.
- **New Approach Adopted**: Transparent capability model (`LIVE`, `DEEPLINK_ONLY`, `SIMULATED_ESTIMATE`). Deep linking with official intent URIs to native provider apps.
- **Evidence Prompting Change**:
  - Scraping private mobile APIs violates provider terms of service, breaks constantly, and lacks security guarantees.
  - Real users want reliable pre-filled handoff into their installed apps (Uber, Ola, Rapido, Namma Yatri, BluSmart) and accurate comparative estimates.
- **Benefits**: 100% stable, fully compliant, builds deep trust with users.

---

### Record 03: 2026-10-12 — Map-First UI Redesign with Zero-Credential Interactive Vector Map Canvas
- **Previous Approach Considered**: Form-dominated home screen navigating to an isolated results page, relying strictly on external mapping SDK tiles.
- **New Approach Adopted**: Map-first home screen inspired by Uber and Rapido spatial simplicity. Screen dominated by `HopShareMapView` featuring a dual-engine architecture:
  1. Native `GoogleMapsCanvas` when verified API keys exist.
  2. Zero-credential `InteractiveMapCanvas` fallback when API keys are unconfigured, providing full gesture pan/pinch-to-zoom, planar Mercator projection, animated pickup marker, route polyline, walking radius ring, and candidate pickup pins.
  3. Floating Route Search Panel (`FloatingRoutePanel`) and 3-state draggable bottom sheet (`RideDiscoveryBottomSheet`) preserving the map view during fare comparisons.
- **Evidence Prompting Change**:
  - The previous form-centric UI felt like an administrative dashboard rather than an intuitive ride-booking application.
  - Users need spatial awareness of where alternative pickup points are located and how far they must walk to unlock savings.
  - Cloud API key dependency must never break local developer builds, CI pipelines, or offline testing.
- **Benefits**: Immediate spatial clarity, zero layout breaks, interactive candidate selection on the map canvas, and uncompromised user experience.
