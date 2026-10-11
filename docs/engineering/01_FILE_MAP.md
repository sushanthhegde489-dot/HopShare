# 01 — FILE MAP: HOPSHARE

This document maps all core directories, architectural components, source files, and test suites across the HopShare repository.

## Project Structure Overview

```
HopShare/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── AndroidManifest.xml
│   │   │   ├── java/com/sushanth/hopshare/
│   │   │   │   ├── HopShareApplication.kt
│   │   │   │   ├── MainActivity.kt
│   │   │   │   ├── di/
│   │   │   │   ├── domain/
│   │   │   │   │   ├── model/
│   │   │   │   │   ├── repository/
│   │   │   │   │   └── usecase/
│   │   │   │   ├── data/
│   │   │   │   │   ├── local/
│   │   │   │   │   ├── provider/
│   │   │   │   │   ├── location/
│   │   │   │   │   └── repository/
│   │   │   │   └── ui/
│   │   │   │       ├── navigation/
│   │   │   │       ├── screen/
│   │   │   │       ├── components/
│   │   │   │       └── theme/
│   │   │   └── res/
│   │   ├── test/
│   │   │   └── java/com/sushanth/hopshare/
│   │   └── androidTest/
│   │       └── java/com/sushanth/hopshare/
│   └── build.gradle.kts
├── docs/engineering/
├── gradle/
├── build.gradle.kts
└── settings.gradle.kts
```

## Detailed File Registry

| Path | Responsibility | Components / Classes | Dependencies | Status | Relevant Tests | Known Risks |
|------|---------------|----------------------|--------------|--------|----------------|-------------|
| `build.gradle.kts` | Root build configuration | Plugins definition | AGP, Kotlin | IMPLEMENTED | Baseline build | None |
| `settings.gradle.kts` | Repositories & project include | Plugin management | Maven Central, Google | IMPLEMENTED | Baseline build | None |
| `gradle/libs.versions.toml` | Version catalog | Dependencies & plugins | AGP, Compose, Kotlin | IMPLEMENTED | Build check | Keep aligned with toolchain |
| `app/build.gradle.kts` | App module build config | SDK versions, dependencies | AndroidX, Compose, Coroutines | IMPLEMENTED | Build check | TargetSdk 37 |
| `app/src/main/AndroidManifest.xml` | App manifest & permissions | `MainActivity`, permissions, queries | Android OS | IMPLEMENTED | Manifest check | Query declarations for ride apps |
| `app/src/main/java/.../MainActivity.kt` | Main host activity & edge-to-edge | `MainActivity` | Compose, ViewModel | PARTIAL | UI instrumentation | To be connected to navigation |
| `app/src/main/java/.../HopShareApplication.kt` | Application class & Container DI | `HopShareApplication`, `AppContainer` | Application | NOT_STARTED | App startup check | App initialization |
| `app/src/main/java/.../domain/model/` | Core domain entities | `FareEstimate`, `RideOption`, `PickupPoint`, `ProviderType`, etc. | Kotlin standard lib | NOT_STARTED | Domain unit tests | None |
| `app/src/main/java/.../domain/usecase/` | Fare calculation, walking filter, ranking | `CompareRidesUseCase`, `DiscoverPickupPointsUseCase`, etc. | Domain models | NOT_STARTED | FareEngineTest | Edge cases in tie-breaking |
| `app/src/main/java/.../data/provider/` | Provider adapters (Uber, Ola, Rapido, Namma Yatri, BluSmart, Shoffr) | `RideProviderAdapter`, `UberAdapter`, `OlaAdapter`, etc. | Provider models | NOT_STARTED | ProviderAdapterTest | Deep-link fallback validity |
| `app/src/main/java/.../data/location/` | Candidate pickup point generation & walking routes | `PickupCandidateGenerator`, `WalkingRouteEstimator` | Domain models | NOT_STARTED | CandidateGeneratorTest | Distance vs route accuracy |
| `app/src/main/java/.../data/local/` | Price history persistence & storage | `PriceHistoryDatabase`, `PriceObservation` | Room / SQLite / JSON | NOT_STARTED | PriceHistoryTest | Retention and privacy limits |
| `app/src/main/java/.../ui/` | Jetpack Compose screens & design system | `SearchScreen`, `ResultsScreen`, `HistoryScreen`, `Components` | Compose M3, ViewModels | NOT_STARTED | Compose unit tests | Responsiveness |
| `docs/engineering/` | Canonical engineering documentation | 16 Markdown files | Markdown | IN_PROGRESS | Verification audit | None |
