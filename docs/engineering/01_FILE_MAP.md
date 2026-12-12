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
│   │   │   │   │   └── AppContainer.kt
│   │   │   │   ├── domain/
│   │   │   │   │   ├── fare/
│   │   │   │   │   │   └── FareEngine.kt
│   │   │   │   │   ├── model/
│   │   │   │   │   │   ├── LocationPoint.kt
│   │   │   │   │   │   ├── ProviderType.kt
│   │   │   │   │   │   ├── VehicleCategory.kt
│   │   │   │   │   │   ├── FareEstimate.kt
│   │   │   │   │   │   ├── PickupPoint.kt
│   │   │   │   │   │   ├── RideOption.kt
│   │   │   │   │   │   ├── RideComparisonResult.kt
│   │   │   │   │   │   └── PriceObservation.kt
│   │   │   │   │   └── usecase/
│   │   │   │   │       ├── CompareRidesUseCase.kt
│   │   │   │   │       └── GetPriceHistoryUseCase.kt
│   │   │   │   ├── data/
│   │   │   │   │   ├── local/
│   │   │   │   │   │   └── PriceHistoryRepository.kt
│   │   │   │   │   ├── location/
│   │   │   │   │   │   ├── LocationService.kt
│   │   │   │   │   │   └── PickupCandidateGenerator.kt
│   │   │   │   │   └── provider/
│   │   │   │   │       ├── RideProviderAdapter.kt
│   │   │   │   │       ├── TariffEngine.kt
│   │   │   │   │       ├── UberAdapter.kt
│   │   │   │   │       ├── OlaAdapter.kt
│   │   │   │   │       ├── RapidoAdapter.kt
│   │   │   │   │       ├── NammaYatriAdapter.kt
│   │   │   │   │       ├── BluSmartAdapter.kt
│   │   │   │   │       ├── ShoffrAdapter.kt
│   │   │   │   │       └── ProviderManager.kt
│   │   │   │   └── ui/
│   │   │   │       ├── HopShareApp.kt
│   │   │   │       ├── components/
│   │   │   │       │   ├── FilterTabPill.kt
│   │   │   │       │   ├── FloatingRoutePanel.kt
│   │   │   │       │   ├── HeroRecommendationCard.kt
│   │   │   │       │   ├── RideDiscoveryBottomSheet.kt
│   │   │   │       │   ├── RideOptionCard.kt
│   │   │   │       │   └── SponsoredPlacementCard.kt
│   │   │   │       ├── map/
│   │   │   │       │   ├── GoogleMapsCanvas.kt
│   │   │   │       │   ├── HopShareMapView.kt
│   │   │   │       │   ├── InteractiveMapCanvas.kt
│   │   │   │       │   ├── MapCredentialsHelper.kt
│   │   │   │       │   └── MapModels.kt
│   │   │   │       ├── screen/
│   │   │   │       │   ├── SearchScreen.kt
│   │   │   │       │   ├── ResultsScreen.kt
│   │   │   │       │   ├── HistoryScreen.kt
│   │   │   │       │   └── SettingsScreen.kt
│   │   │   │       ├── theme/
│   │   │   │       │   ├── Color.kt
│   │   │   │       │   ├── Theme.kt
│   │   │   │       │   └── Type.kt
│   │   │   │       └── viewmodel/
│   │   │   │           ├── RideSearchViewModel.kt
│   │   │   │           └── HistoryViewModel.kt
│   │   │   └── res/
│   │   └── test/
│   │       └── java/com/sushanth/hopshare/
│   │           ├── CompareRidesUseCaseTest.kt
│   │           ├── ExampleUnitTest.kt
│   │           ├── FareEngineTest.kt
│   │           ├── MapArchitectureTest.kt
│   │           ├── PickupDiscoveryTest.kt
│   │           ├── PriceHistoryTest.kt
│   │           ├── ProviderAdapterTest.kt
│   │           └── RideSearchViewModelTest.kt
│   └── build.gradle.kts
├── docs/engineering/
├── gradle/
├── build.gradle.kts
└── settings.gradle.kts
```

## Detailed File Registry

| Path | Responsibility | Components / Classes | Status | Relevant Tests |
|------|---------------|----------------------|--------|----------------|
| `build.gradle.kts` | Root build configuration | Plugins definition | VERIFIED | Baseline build |
| `app/build.gradle.kts` | App module build config | SDK versions, dependencies | VERIFIED | `assembleDebug` |
| `app/src/main/AndroidManifest.xml` | App manifest & queries | `HopShareApplication`, `MainActivity`, queries | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../HopShareApplication.kt` | Application class & DI | `HopShareApplication`, `appContainer` | VERIFIED | App launch |
| `app/src/main/java/.../MainActivity.kt` | Main host activity & edge-to-edge | `MainActivity` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../di/AppContainer.kt` | Dependency injection container | `AppContainer`, `DefaultAppContainer` | VERIFIED | Unit tests |
| `app/src/main/java/.../domain/model/LocationPoint.kt` | Geographic point & distance | `LocationPoint` | VERIFIED | `PickupDiscoveryTest` |
| `app/src/main/java/.../domain/model/ProviderType.kt` | Supported mobility providers | `ProviderType` | VERIFIED | `ProviderAdapterTest` |
| `app/src/main/java/.../domain/model/VehicleCategory.kt` | Vehicle classes & capacity | `VehicleCategory` | VERIFIED | `FareEngineTest` |
| `app/src/main/java/.../domain/model/FareEstimate.kt` | Normalized fare structure | `FareEstimate` | VERIFIED | `FareEngineTest` |
| `app/src/main/java/.../domain/model/PickupPoint.kt` | Candidate pickup model | `PickupPoint` | VERIFIED | `PickupDiscoveryTest` |
| `app/src/main/java/.../domain/model/RideOption.kt` | Normalized ride option | `RideOption`, `EstimateSource` | VERIFIED | `FareEngineTest` |
| `app/src/main/java/.../domain/model/RideComparisonResult.kt` | Full search result wrapper | `RideComparisonResult` | VERIFIED | `CompareRidesUseCaseTest` |
| `app/src/main/java/.../domain/model/PriceObservation.kt` | Historical data models | `PriceObservation`, `RoutePriceSummary` | VERIFIED | `PriceHistoryTest` |
| `app/src/main/java/.../domain/fare/FareEngine.kt` | Fare ranking & filter engine | `FareEngine` | VERIFIED | `FareEngineTest` |
| `app/src/main/java/.../domain/usecase/CompareRidesUseCase.kt` | Search orchestration use case | `CompareRidesUseCase` | VERIFIED | `CompareRidesUseCaseTest` |
| `app/src/main/java/.../domain/usecase/GetPriceHistoryUseCase.kt` | History summary use case | `GetPriceHistoryUseCase` | VERIFIED | `PriceHistoryTest` |
| `app/src/main/java/.../data/provider/RideProviderAdapter.kt` | Provider adapter contract | `RideProviderAdapter` | VERIFIED | `ProviderAdapterTest` |
| `app/src/main/java/.../data/provider/TariffEngine.kt` | Regional tariff calculator | `TariffEngine` | VERIFIED | `ProviderAdapterTest` |
| `app/src/main/java/.../data/provider/UberAdapter.kt` | Uber deep link & estimates | `UberAdapter` | VERIFIED | `ProviderAdapterTest` |
| `app/src/main/java/.../data/provider/OlaAdapter.kt` | Ola deep link & estimates | `OlaAdapter` | VERIFIED | `ProviderAdapterTest` |
| `app/src/main/java/.../data/provider/RapidoAdapter.kt` | Rapido deep link & estimates | `RapidoAdapter` | VERIFIED | `ProviderAdapterTest` |
| `app/src/main/java/.../data/provider/NammaYatriAdapter.kt` | Namma Yatri Beckn estimates | `NammaYatriAdapter` | VERIFIED | `ProviderAdapterTest` |
| `app/src/main/java/.../data/provider/BluSmartAdapter.kt` | BluSmart zero-surge EV estimates | `BluSmartAdapter` | VERIFIED | `ProviderAdapterTest` |
| `app/src/main/java/.../data/provider/ShoffrAdapter.kt` | Shoffr premium EV estimates | `ShoffrAdapter` | VERIFIED | `ProviderAdapterTest` |
| `app/src/main/java/.../data/provider/ProviderManager.kt` | Bounded concurrency orchestrator | `ProviderManager` | VERIFIED | `ProviderAdapterTest` |
| `app/src/main/java/.../data/location/LocationService.kt` | Location service boundary | `LocationService`, `DefaultLocationService`, `NoOpLocationService` | VERIFIED | `RideSearchViewModelTest` |
| `app/src/main/java/.../data/location/PickupCandidateGenerator.kt` | Radial walking candidate generator | `PickupCandidateGenerator` | VERIFIED | `PickupDiscoveryTest` |
| `app/src/main/java/.../data/local/PriceHistoryRepository.kt` | Anonymized historical repo | `InMemoryPriceHistoryRepository` | VERIFIED | `PriceHistoryTest` |
| `app/src/main/java/.../ui/HopShareApp.kt` | Map-first app host & intent dispatch | `HopShareApp`, `launchProviderBooking` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/map/MapCredentialsHelper.kt` | Maps API key validation | `MapCredentialsHelper` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/map/MapModels.kt` | Map state encapsulation | `MapOverlayState` | VERIFIED | `MapArchitectureTest` |
| `app/src/main/java/.../ui/map/InteractiveMapCanvas.kt` | Gesture vector map canvas | `InteractiveMapCanvas`, `CanvasProjection` | VERIFIED | `MapArchitectureTest` |
| `app/src/main/java/.../ui/map/GoogleMapsCanvas.kt` | Native Google Maps Compose | `GoogleMapsCanvas` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/map/HopShareMapView.kt` | Unified map facade | `HopShareMapView` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/components/FloatingRoutePanel.kt` | Floating route selector | `FloatingRoutePanel` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/components/RideDiscoveryBottomSheet.kt` | Draggable 3-state bottom sheet | `RideDiscoveryBottomSheet`, `BottomSheetState` | VERIFIED | `RideSearchViewModelTest` |
| `app/src/main/java/.../ui/components/HeroRecommendationCard.kt` | Top recommendation hero | `HeroRecommendationCard` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/components/RideOptionCard.kt` | Ride card component | `RideOptionCard` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/components/FilterTabPill.kt` | Reusable filter pill | `FilterTabPill` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/components/SponsoredPlacementCard.kt` | Non-intrusive sponsored ad card | `SponsoredPlacementCard` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/screen/SearchScreen.kt` | Search & discovery inputs | `SearchScreen` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/screen/ResultsScreen.kt` | Comparison results & filtering | `ResultsScreen` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/screen/HistoryScreen.kt` | Route price trends & analytics | `HistoryScreen` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../domain/booking/BookingModels.kt` | Booking state & capability contracts | `BookingState`, `BookingMethodType`, `ActiveBooking`, `ProviderBookingCapability` | VERIFIED | `BookingOrchestratorTest` |
| `app/src/main/java/.../domain/booking/BookingOrchestrator.kt` | Booking lifecycle & Beckn direct booking | `BookingOrchestrator`, `DefaultBookingOrchestrator` | VERIFIED | `BookingOrchestratorTest` |
| `app/src/main/java/.../data/local/UserPreferencesRepository.kt` | Persistent user preferences | `UserPreferencesRepository`, `DataStoreUserPreferencesRepository` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../data/location/PedestrianRoutingService.kt` | Pedestrian foot routing & walkability | `PedestrianRoutingService`, `DefaultPedestrianRoutingService` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../data/location/PlacesSearchService.kt` | Transit hub search & recent history | `PlacesSearchService`, `DefaultPlacesSearchService`, `SearchResultItem` | VERIFIED | `PlacesSearchServiceTest` |
| `app/src/main/java/.../ui/map/OsmConfig.kt` | OpenStreetMap configuration & attribution | `OsmConfig` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/map/OsmMapView.kt` | OpenStreetMap osmdroid Compose wrapper | `OsmMapView` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/ads/HopShareAdBanner.kt` | AdMob anchored adaptive banner & fallback | `HopShareAdBanner`, `FallbackSponsorBanner`, `AdConfig` | VERIFIED | `assembleDebug` |
| `app/src/main/java/.../ui/components/PrimaryRidePreferenceSelector.kt` | Group Size vs Ride Type segmented toggle | `PrimaryRidePreferenceSelector`, `VehicleChip` | VERIFIED | `FareEnginePreferenceTest` |
| `app/src/main/java/.../ui/components/DirectBookingDialog.kt` | Direct booking & partner handoff dialog | `DirectBookingDialog` | VERIFIED | `BookingOrchestratorTest` |
| `app/src/main/java/.../ui/screen/LocationSelectionScreen.kt` | Uber-style location search & route lines | `LocationSelectionScreen`, `LocationRowItem` | VERIFIED | `PlacesSearchServiceTest` |
| `docs/engineering/16_ADS_SETUP_GUIDE.md` | Google AdMob setup & monetization guide | Complete developer guide (Sections A–F) | VERIFIED | Documentation |
| `app/src/test/java/.../BookingOrchestratorTest.kt` | Booking orchestration test suite | Tests for capabilities, lifecycle, idempotency | VERIFIED | `BookingOrchestratorTest` |
| `app/src/test/java/.../FareEnginePreferenceTest.kt` | Preference modes & safety rules suite | Tests for Group Size, Ride Type, safety rules | VERIFIED | `FareEnginePreferenceTest` |
| `app/src/test/java/.../PlacesSearchServiceTest.kt` | Search and autocomplete test suite | Tests for transit hubs, custom query, history | VERIFIED | `PlacesSearchServiceTest` |
