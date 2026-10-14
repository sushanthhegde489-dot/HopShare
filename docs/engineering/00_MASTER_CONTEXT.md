# 00 — MASTER CONTEXT: HOPSHARE

## 1. Product Vision and Goals
HopShare is an autonomous, smart ride-price comparison and discovery Android application designed to answer one central question:
> *"What is the cheapest practical ride for my group, from where I am willing to walk, right now?"*

Traditional aggregators or single-provider apps restrict users to their immediate curb pickup and vehicle taxonomy. HopShare empowers users by:
- Normalizing fares across major mobility providers (**Uber**, **Ola**, **Rapido**, **Namma Yatri**, **BluSmart**, and **Shoffr**).
- Recommending walking to nearby alternative pickup points (e.g., 50m - 500m away) where surge pricing drops or pickup tariffs are substantially lower.
- Filtering options strictly by passenger group size rather than ambiguous vehicle classes.
- Maintaining complete pricing honesty: zero fabricated live prices, transparent fee disclosures, clear labeling of deep-link or historical estimates, and privacy-first local operation.

## 2. Target Users & Primary Use Cases
1. **Daily Urban Commuters**: Looking to save ₹30–₹150 per trip by walking to the end of the alley, across the street, or around the corner to beat high surge zones.
2. **Groups & Families**: 2 to 6+ travelers needing guaranteed legal vehicle capacity without guessing whether an "XL" or "Prime Sedan" fits their party.
3. **Budget-Conscious Travelers**: Comparing auto-rickshaws, cabs, EV fleets, and premium options with transparent total fare breakdowns.
4. **Airport / Transit Hub Travelers**: Navigating complex pickup zones (e.g., Bengaluru airport Shoffr vs BluSmart vs Uber/Ola pickup points).

## 3. Package & Application ID
- **Android Application ID**: `com.sushanth.hopshare`
- **Namespace**: `com.sushanth.hopshare`
- **Target SDK**: 37 (Android 16 preview / Android Vanilla Ice Cream compatible)
- **Min SDK**: 24 (Android 7.0 Nougat — covering >98% of active Android devices)
- **Compile SDK**: 37

## 4. Platform & Technology Stack
- **OS / Platform**: Native Android (Kotlin 2.2.x, AGP 9.4.x, Gradle 9.6.0)
- **Toolchain / JDK**: OpenJDK 25 (`/opt/android-studio/jbr`), Android SDK (`/home/sushanth/Android/Sdk`)
- **UI Framework**: Jetpack Compose (Compose BOM 2026.02.01, Material 3)
- **Architecture**: Modern Android Architecture (Unidirectional Data Flow, Clean Architecture: Presentation -> Domain -> Data -> Provider Adapters)
- **Concurrency & Async**: Kotlin Coroutines & Reactive Flows
- **Local Persistence**: Room Database / In-Memory & Encrypted storage for historical fare observations & user preferences
- **Network & Serialization**: Kotlinx Serialization JSON / OkHttp client
- **Dependency Injection / Service Locator**: Clean Constructor-based Dependency Injection / AppContainer pattern (zero build-cache friction, instant test mocking)

## 5. Functional Requirements Summary
- **FR-01: Multi-Provider Fare Comparison**: Unified comparison for Uber, Ola, Rapido, Namma Yatri, BluSmart, Shoffr.
- **FR-02: Honest Fare Normalization**: Total estimated fares with currency, fees, uncertainty, and freshness indicators.
- **FR-03: Group-Size First Selection**: Passenger count selector (1 to 6+) with strict capacity enforcement.
- **FR-04: Walking-Radius Cheaper Pickup Discovery**: Configurable walking radius (0m to 800m), candidate generation, pedestrian distance estimation, and savings calculation.
- **FR-05: Price History & Analytics**: Privacy-preserving historical fare observation recording, median/range tracking, route trend analysis.
- **FR-06: Non-Intrusive Monetization**: Native-style sponsored placement, strictly isolated from organic fare rankings.
- **FR-07: Provider App Handoff / Deep-Linking**: Verified deep links opening provider apps or booking web flows with pre-filled coordinates.
- **FR-08: Privacy & Permissions**: Coarse/Fine location with complete manual fallback; no background tracking.

## 6. Non-Functional Requirements
- **Performance**: Fare calculation & candidate ranking within <200ms; network searches capped at 6s timeout with partial-result resilience.
- **Reliability**: One failing or timing-out provider adapter never halts or degrades other results.
- **Security & Privacy**: Zero transmission of exact coordinate history to third-party ad networks; API keys managed securely.
- **Accessibility**: Screen reader support (TalkBack content descriptions), dynamic type sizing, contrast ratio ≥ 4.5:1.

## 7. Architectural Decisions & Key Constraints
- See [07_DECISIONS_AND_ADR.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/07_DECISIONS_AND_ADR.md).
- Strict separation between Provider Adapters and Domain Models.
- Zero scraping of private or anti-bot-protected endpoints. Verified official deep-linking and transparent capability matrices.

## 8. Definition of Done
A feature is complete only when implemented, verified with automated unit/integration tests, edge cases handled, and documented in traceability logs.

## 9. Current Project Status
- **Current Milestone**: Phase 11 (Complete Map, Booking, Settings & Monetization Implementation).
- **Toolchain Verified**: OpenJDK 25 + Gradle 9.6.0 + AGP 9.4.1.
- **Unit Tests**: 46 unit tests passing across 11 suites (0 failures, 0 errors).
- **Debug Artifact**: `app/build/outputs/apk/debug/app-debug.apk` (25MB), verified package `com.sushanth.hopshare`.
- **Git Repository**: Initialized and tracked locally.

## 10. Links to Engineering Documents
- [01_FILE_MAP.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/01_FILE_MAP.md)
- [02_IMPLEMENTATION_PLAN.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/02_IMPLEMENTATION_PLAN.md)
- [03_IMPLEMENTATION_LOG.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/03_IMPLEMENTATION_LOG.md)
- [04_ARCHITECTURE_AND_DATA_FLOW.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/04_ARCHITECTURE_AND_DATA_FLOW.md)
- [05_PROVIDER_INTEGRATIONS.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/05_PROVIDER_INTEGRATIONS.md)
- [06_TESTING_AND_QUALITY.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/06_TESTING_AND_QUALITY.md)
- [07_DECISIONS_AND_ADR.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/07_DECISIONS_AND_ADR.md)
- [08_KNOWN_ISSUES_AND_RISKS.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/08_KNOWN_ISSUES_AND_RISKS.md)
- [09_RELEASE_READINESS.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/09_RELEASE_READINESS.md)
- [10_NEXT_ACTION.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/10_NEXT_ACTION.md)
- [11_PRODUCT_REQUIREMENTS.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/11_PRODUCT_REQUIREMENTS.md)
- [12_UI_UX_SPECIFICATION.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/12_UI_UX_SPECIFICATION.md)
- [13_FARE_ENGINE_SPECIFICATION.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/13_FARE_ENGINE_SPECIFICATION.md)
- [14_DATA_GOVERNANCE.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/14_DATA_GOVERNANCE.md)
- [15_ADAPTIVE_PLAN_HISTORY.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/15_ADAPTIVE_PLAN_HISTORY.md)
- [16_ADS_SETUP_GUIDE.md](file:///home/sushanth/AndroidStudioProjects/HopShare/docs/engineering/16_ADS_SETUP_GUIDE.md)
