# HopShare Architecture & File Map

## 1. Architecture Overview
1. **Architecture**: Unidirectional Data Flow (UDF) clean architecture organized in strict horizontal layers.
2. **UI Layer** (`ui/*`): Composable screens, map views, bottom sheets, route panels, and dialog components.
3. **ViewModel Layer** (`ui/viewmodel/*`): StateFlow holders (`RideSearchViewModel`, `HistoryViewModel`) coordinating UI interactions.
4. **Domain UseCase Layer** (`domain/usecase/*`): Pure business logic coordinators (`CompareRidesUseCase`, `GetPriceHistoryUseCase`).
5. **Domain Engine & Models** (`domain/fare/*`, `domain/booking/*`, `domain/model/*`): `FareEngine` and booking state machines.
6. **Data Provider Layer** (`data/provider/*`): `ProviderManager` querying 6 provider adapters via `TariffEngine`.
7. **Data Location Layer** (`data/location/*`): `LocationService` (Fused/GPS), candidate generation, and places search.
8. **Data Local Layer** (`data/local/*`): File-backed price observation store (`FilePriceHistoryRepository`) and DataStore user preferences repository.
9. **Dependency Injection** (`di/AppContainer.kt`): Manual service locator supplying singletons (`DefaultAppContainer`).
10. **Data Flow**: UI Event -> ViewModel -> UseCase -> Provider/Location/Local Repositories -> StateFlow -> UI Render.

## 2. Engineering Documentation (`docs/engineering/*`)
- `00_MASTER_CONTEXT.md`: System mission, business goals, core algorithms, execution guidelines.
- `01_FILE_MAP.md`: Legacy module map and component responsibility tracking.
- `02_IMPLEMENTATION_PLAN.md`: Phased roadmap and delivery milestones.
- `03_IMPLEMENTATION_LOG.md`: Step-by-step progress and implementation change logs.
- `04_ARCHITECTURE_AND_DATA_FLOW.md`: Component topology, data flow diagrams, boundaries.
- `05_PROVIDER_INTEGRATIONS.md`: Deep link specifications, provider capabilities, integration rules.
- `06_TESTING_AND_QUALITY.md`: Test suite documentation, verification criteria, and quality standards.
- `07_DECISIONS_AND_ADR.md`: Architecture Decision Records (ADR-001 through ADR-005).
- `08_KNOWN_ISSUES_AND_RISKS.md`: Risk assessment, known defects, and mitigations.
- `09_RELEASE_READINESS.md`: Pre-flight checklist, build verification, and signing status.
- `10_NEXT_ACTION.md`: Active milestone status and recommended future priorities.
- `11_PRODUCT_REQUIREMENTS.md`: Product requirements, user personas, and acceptance criteria.
- `12_UI_UX_SPECIFICATION.md`: Visual design language, typography, interactions, design tokens.
- `13_FARE_ENGINE_SPECIFICATION.md`: Normalization logic, tier structures, and ranking algorithms.
- `14_DATA_GOVERNANCE.md`: Privacy safeguards, telemetry policies, and anonymization hashing.
- `15_ADAPTIVE_PLAN_HISTORY.md`: Retrospective log of plan pivots and architecture decisions.
- `16_ADS_SETUP_GUIDE.md`: Google AdMob account provisioning, ad unit setup, and compliance steps.

## 3. Package File Registry

### Root & Manifest
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `app/build.gradle.kts` | 70 | App module Gradle build config, dependencies, SDK targets, and manifest placeholders | plugins, android, dependencies |
| `AndroidManifest.xml` | 56 | Android app manifest declaring permissions, activities, application class, and package queries | HopShareApplication, MainActivity |

### com.sushanth.hopshare
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `HopShareApplication.kt` | 22 | Application class creating the DI container and the ads consent manager | HopShareApplication, appContainer, adsConsentManager |
| `MainActivity.kt` | 95 | Activity host: gathers ad consent, connects billing, re-checks purchases on resume, composes HopShareApp | MainActivity |

### com.sushanth.hopshare.di
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `AppContainer.kt` | 76 | Manual dependency injection container declaring lazy singleton repositories, services, and orchestrators | AppContainer, DefaultAppContainer |

### com.sushanth.hopshare.domain.booking
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `BookingModels.kt` | 46 | Domain models and enums for booking state machine, capabilities, and active bookings | BookingState, BookingMethodType, ProviderBookingCapability, ActiveBooking |
| `BookingOrchestrator.kt` | 198 | Coordinates booking lifecycles, provider capability lookups, and direct Beckn booking simulation | BookingOrchestrator, DefaultBookingOrchestrator |

### com.sushanth.hopshare.domain.fare
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `FareEngine.kt` | 162 | Pure fare ranking, capacity filtering, walking radius enforcement, and net savings calculation | FareEngine, filterByCapacity, filterByWalkingDistance, computeSavings, rankAndRecommend, rankAndRecommendWithPreference |

### com.sushanth.hopshare.domain.model
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `FareEstimate.kt` | 31 | Data model representing fare currency, amounts, components, and surge multipliers | FareEstimate |
| `LocationPoint.kt` | 39 | Geographic coordinate model with distance calculation and privacy area hashing | LocationPoint, distanceToMeters, toPrivacyAreaHash |
| `PickupPoint.kt` | 29 | Represents baseline or alternative candidate pickup points with walking metrics | PickupPoint |
| `PriceObservation.kt` | 32 | Telemetry observation model for historical price trends and corridor aggregates | PriceObservation, RoutePriceSummary |
| `ProviderType.kt` | 49 | Enum of 6 supported mobility providers with display names and branding | ProviderType |
| `RideComparisonResult.kt` | 23 | Aggregated result model containing ranked rides, recommendation, candidate pickups, and statuses | RideComparisonResult |
| `RideOption.kt` | 46 | Domain representation of a specific bookable provider vehicle tier option | EstimateSource, RideOption |
| `VehicleCategory.kt` | 48 | Enum of vehicle categories with passenger limits and localized display names | VehicleCategory |

### com.sushanth.hopshare.domain.usecase
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `CompareRidesUseCase.kt` | 114 | Orchestrates concurrent provider fetching, candidate generation, ranking, and history recording | CompareRidesUseCase, execute |
| `GetPriceHistoryUseCase.kt` | 20 | Fetches route price observation summaries and handles clearing historical records | GetPriceHistoryUseCase, execute, clearHistory |

### com.sushanth.hopshare.data.billing
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `ProRepository.kt` | 200 | Play Billing "HopShare Pro" one-time remove-ads purchase: price, buy, restore, acknowledge | ProRepository, PlayBillingProRepository, NoOpProRepository, ProEntitlement, OwnedProduct |

### com.sushanth.hopshare.data.local
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `PriceHistoryRepository.kt` | 165 | Interface and bounded in-memory implementation storing anonymized historical fare observations | PriceHistoryRepository, InMemoryPriceHistoryRepository |
| `FilePriceHistoryRepository.kt` | 125 | Persistent price history (TSV in filesDir) wrapping the in-memory store; used by AppContainer | FilePriceHistoryRepository |
| `UserPreferencesRepository.kt` | 210 | DataStore-backed repository persisting themes, passenger counts, walking radius, and preferences | RidePreferenceMode, UserPreferencesRepository, DataStoreUserPreferencesRepository |

### com.sushanth.hopshare.data.location
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `LocationService.kt` | 261 | Wraps FusedLocationProviderClient and LocationManager for GPS coordinates and permissions | LocationService, DefaultLocationService, NoOpLocationService |
| `PedestrianRoutingService.kt` | 123 | Calculates pedestrian walking routes, waypoints, and distance using heuristic winding models | PedestrianRouteResult, PedestrianRoutingService, DefaultPedestrianRoutingService |
| `PickupCandidateGenerator.kt` | 96 | Generates walking-radius candidate pickup locations using trigonometric radial offsets | PickupCandidateGenerator, generateCandidates |
| `PlacesSearchService.kt` | 413 | Place search: instant curated matches + online results (Google Places if keyed, else device geocoder + Photon) merged, `resolve` fetches a Google result's coordinates, saved recents (SharedPreferences), reverse geocode | SearchResultItem, PlacesSearchService, DefaultPlacesSearchService |
| `DeviceGeocoderSearch.kt` | 130 | Free keyless search via Android `Geocoder` (Google data on Play-services phones): Bengaluru box, city hint, name cleanup (no house numbers/plus codes) | DeviceGeocoderSearch, toResult, withCityHint |
| `GooglePlacesClient.kt` | 187 | Google Places API (New) REST: autocomplete (India, pickup-biased, session token) + location-only Place Details; sends X-Android-Package/Cert for key restriction | GooglePlacesClient, HttpTransport |
| `PhotonGeocoder.kt` | 200 | Photon (OSM) search/reverse client: Bengaluru bbox, pickup-biased ranking, relevance filter, GeoJSON parsing | PhotonGeocoder |

### com.sushanth.hopshare.data.provider
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `BluSmartAdapter.kt` | 64 | BluSmart provider adapter computing EV sedan/XL fares and intent deep links | BluSmartAdapter |
| `NammaYatriAdapter.kt` | 64 | Namma Yatri adapter computing auto/cab fares and Beckn booking links | NammaYatriAdapter |
| `OlaAdapter.kt` | 69 | Ola provider adapter computing auto, cab, and SUV fares with deep links | OlaAdapter |
| `ProviderManager.kt` | 72 | Dispatches concurrent fare queries across all adapters with 4-second timeouts | ProviderManager, ProviderQueryResult |
| `RapidoAdapter.kt` | 68 | Rapido provider adapter computing bike, auto, and cab fares with deep links | RapidoAdapter |
| `RideProviderAdapter.kt` | 42 | Common interface contract for mobility provider adapters and booking deep links | RideProviderAdapter |
| `ShoffrAdapter.kt` | 59 | Shoffr provider adapter computing luxury EV airport fares and web links | ShoffrAdapter |
| `TariffEngine.kt` | 111 | Calculates realistic base, per-km, per-minute, and surge tariffs per vehicle category | TariffEngine, calculateFare |
| `UberAdapter.kt` | 71 | Uber provider adapter computing auto, cab, and XL fares with deep links | UberAdapter |

### com.sushanth.hopshare.ui
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `HopShareApp.kt` | 375 | Main application composable managing navigation tabs, scaffolds, overlays, and permissions | HopShareNavTab, HopShareApp |

### com.sushanth.hopshare.ui.ads
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `HopShareAdBanner.kt` | 190 | Adaptive AdMob banner (consent-gated, hidden for Pro) with "Go ad-free" house promo fallback | AdConfig, HopShareAdBanner, GoAdFreePromo |
| `AdsConsentManager.kt` | 90 | Google UMP consent: shows form where required, inits Ads SDK after consent, privacy options | AdsConsentManager |
| `MonetizationUi.kt` | 13 | UI state + callbacks for ads and Pro passed from MainActivity | MonetizationUi |

### com.sushanth.hopshare.ui.components
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `DirectBookingDialog.kt` | 387 | Dialog handling simulated Beckn in-app bookings and external provider deep-link handoffs | DirectBookingDialog |
| `FilterTabPill.kt` | 44 | Composable chip pill for vehicle category and filter tab selections | FilterTabPill |
| `RouteElements.kt` | 98 | Rapido-style pickup/drop dots, dotted connector, vehicle icons, distance formatting | PickupDot, DropDot, DottedConnector, icon, formatDistance |
| `RouteHeader.kt` | 150 | Top bar: pickup pill (home) and pickup→drop summary card (ride list) | PickupPill, RouteSummaryCard |
| `HeroRecommendationCard.kt` | 250 | Prominent hero card highlighting cheapest eligible ride option and walk savings | HeroRecommendationCard |
| `InteractivePinDropOverlay.kt` | 160 | Rapido-style "Select on map": fixed centre pin, place card, confirm button | InteractivePinDropOverlay |
| `PrimaryRidePreferenceSelector.kt` | 362 | Toggle selector for Passenger Count (1-6) vs Ride Type with bike safety checks | PrimaryRidePreferenceSelector |
| `RideDiscoveryBottomSheet.kt` | 640 | Bottom sheet: home ("Where are you going?" + recents), ride preferences, ride list with sticky Book button | BottomSheetState, RideDiscoveryBottomSheet |
| `RideOptionCard.kt` | 150 | Selectable ride row: vehicle icon, provider, wait, walk savings, fare, BEST tag | RideOptionCard |

### com.sushanth.hopshare.ui.map
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `GoogleMapsCanvas.kt` | 170 | Google Maps Compose canvas rendering route polylines and pickup markers | GoogleMapsCanvas |
| `HopShareMapView.kt` | 63 | Map facade: MapLibre by default, OsmMapView/GoogleMapsCanvas/InteractiveMapCanvas as fallbacks | HopShareMapView |
| `InteractiveMapCanvas.kt` | 694 | Custom gesture-driven Compose Canvas drawing vector map nodes, polylines, and pins | InteractiveMapCanvas, CanvasProjection |
| `MapCredentialsHelper.kt` | 26 | Validates Google Maps API key presence and placeholder format in Manifest | MapCredentialsHelper, hasValidGoogleMapsKey |
| `MapLibreMapView.kt` | 640 | Default map: MapLibre + OpenFreeMap (Positron/Dark), POIs hidden, GeoJSON route/pickup overlays, centre-pin picker, route framing | MapLibreMapView |
| `MapModels.kt` | 19 | State holder data class for map pins, walking paths, and candidate points | MapOverlayState |
| `OsmConfig.kt` | 21 | Initializes osmdroid configuration, cache directories, and custom HTTP user-agent | OsmConfig, initializeOsm |
| `OsmMapView.kt` | 345 | OpenStreetMap Android view rendering CartoDB Positron vector map tiles, walking paths, markers, and gestures | OsmMapView |

### com.sushanth.hopshare.ui.screen
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `HistoryScreen.kt` | 302 | Renders price trends, historical corridor statistics, and observation log items | HistoryScreen |
| `LocationSelectionScreen.kt` | 400 | Rapido-style place search: stacked pickup/drop fields, quick chips, recents with distances | LocationSelectionScreen |
| `ResultsScreen.kt` | 337 | Alternative standalone screen showing ranked ride list and provider health banners | ResultsScreen |
| `SearchScreen.kt` | 337 | Alternative standalone search screen with passenger chips, sliders, and hub shortcuts | SearchScreen |
| `SettingsScreen.kt` | 520 | Settings: theme, ride mode, walking radius, location, HopShare Pro, ad privacy, privacy policy, disclaimer | SettingsScreen |

### com.sushanth.hopshare.ui.theme
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `Color.kt` | 125 | PopLauncher-shared maroon palette, canvas tokens, semantic colours, contrast/blend helpers | MaroonPrimary, PickupGreen, DropRed, bestOnColor, blend |
| `ThemePalette.kt` | 30 | Selectable accent palettes (same set as PopLauncher) | ThemePalette |
| `Theme.kt` | 150 | Maroon light/dark schemes from PopLauncher, palette blending, monochrome mode | ThemeMode, HopShareTheme |
| `Type.kt` | 32 | Full type scale shared with PopLauncher (SemiBold headings) | Typography |

### com.sushanth.hopshare.ui.viewmodel
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `HistoryViewModel.kt` | 65 | ViewModel loading route price observations, computing statistics, and clearing history | HistoryViewModel, HistoryUiState |
| `RideSearchViewModel.kt` | 509 | Main coordinator managing ride search, candidate filters, bottom sheets, and bookings | SearchUiState, RideSearchViewModel |

### com.sushanth.hopshare (test)
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `BookingOrchestratorTest.kt` | 125 | Tests provider booking capabilities, Beckn simulation, idempotency, and cancellation | BookingOrchestratorTest |
| `CompareRidesUseCaseTest.kt` | 77 | Tests ride comparison execution, multi-candidate queries, and historical recording | CompareRidesUseCaseTest |
| `MonetizationTest.kt` | 60 | Pro entitlement rules and Uber affiliate client_id in deep links | MonetizationTest |
| `BugFixRegressionTest.kt` | 120 | Startup GPS once, preferences return to ride list, clear-data scope, Save ₹0 rounding | BugFixRegressionTest |
| `ExampleUnitTest.kt` | 17 | Sanity unit test asserting arithmetic correctness on local JVM test runner | ExampleUnitTest |
| `FareEnginePreferenceTest.kt` | 143 | Tests preference mode ranking, bike capacity safety rejections, and group filtering | FareEnginePreferenceTest |
| `FareEngineTest.kt` | 201 | Tests capacity filtering, walking radius limits, savings calculations, and deterministic ranking | FareEngineTest |
| `MapArchitectureTest.kt` | 80 | Tests map credential verification, state mapping, and coordinate projections | MapArchitectureTest |
| `PickupDiscoveryTest.kt` | 54 | Tests radial candidate generation and walking distance constraint enforcement | PickupDiscoveryTest |
| `PlacesSearchServiceTest.kt` | 115 | Offline search, no invented places, merge de-dup, offline fallback, recents | PlacesSearchServiceTest |
| `FreePlaceSearchTest.kt` | 99 | Device geocoder name/address mapping, city hint, device+Photon merge, partial/total failure | FreePlaceSearchTest |
| `GooglePlacesSearchTest.kt` | 210 | Google parsing/request/session token, Photon fallback, name de-dup, ViewModel resolve-on-pick + offline | GooglePlacesSearchTest |
| `PhotonGeocoderTest.kt` | 230 | Photon parsing, categories, URL building, relevance filter, IOException handling | PhotonGeocoderTest |
| `PlacesSearchFlowTest.kt` | 120 | ViewModel search flow: instant local, merged online, debounce, offline flag | PlacesSearchFlowTest |
| `PriceHistoryTest.kt` | 131 | Tests in-memory history capacity bounds, corridor summaries, and retention purging | PriceHistoryTest |
| `FilePriceHistoryRepositoryTest.kt` | 70 | Persistence round-trip, no reseed after clear, corrupt-row skipping | FilePriceHistoryRepositoryTest |
| `ProviderAdapterTest.kt` | 138 | Tests 6 provider adapters for fare generation and deep-link URI construction | ProviderAdapterTest |
| `RideSearchViewModelTest.kt` | 163 | Tests ViewModel state transitions, passenger count boundaries, and search execution | RideSearchViewModelTest |

### com.sushanth.hopshare (androidTest)
| File | Lines | Purpose (<=15 words) | Key public symbols (classes/functions, comma separated) |
|---|---|---|---|
| `ExampleInstrumentedTest.kt` | 24 | Instrumented test verifying Android package context and application ID on device | ExampleInstrumentedTest |

## 4. Feature -> Files Index
- **Multi-provider cheapest fare (Uber, Ola, Rapido, Namma Yatri, BluSmart, Shoffr)**: `data/provider/ProviderManager.kt`, `data/provider/RideProviderAdapter.kt`, `data/provider/TariffEngine.kt`, `data/provider/UberAdapter.kt`, `data/provider/OlaAdapter.kt`, `data/provider/RapidoAdapter.kt`, `data/provider/NammaYatriAdapter.kt`, `data/provider/BluSmartAdapter.kt`, `data/provider/ShoffrAdapter.kt`, `domain/usecase/CompareRidesUseCase.kt`, `domain/fare/FareEngine.kt`, `domain/model/RideOption.kt`, `domain/model/FareEstimate.kt`, `domain/model/ProviderType.kt`, `ui/components/RideOptionCard.kt`, `ui/components/DirectBookingDialog.kt`, `domain/booking/BookingOrchestrator.kt`.
- **Walk-radius cheaper pickup search**: `data/location/PickupCandidateGenerator.kt`, `data/location/PedestrianRoutingService.kt`, `domain/model/PickupPoint.kt`, `domain/usecase/CompareRidesUseCase.kt`, `domain/fare/FareEngine.kt`, `ui/components/HeroRecommendationCard.kt`, `ui/components/RideDiscoveryBottomSheet.kt`, `ui/map/InteractiveMapCanvas.kt`, `ui/map/OsmMapView.kt`, `ui/viewmodel/RideSearchViewModel.kt`.
- **Revenue (ads, Pro purchase, referrals)**: `ui/ads/HopShareAdBanner.kt`, `ui/ads/AdsConsentManager.kt`, `ui/ads/MonetizationUi.kt`, `data/billing/ProRepository.kt`, `data/provider/UberAdapter.kt` (affiliate `client_id`), `ui/screen/SettingsScreen.kt`, `MainActivity.kt`, `app/build.gradle.kts` (BuildConfig ids, signing). Setup and Play forms: `docs/PLAY_STORE_RELEASE.md`; privacy policy: `docs/privacy-policy.html`.
- **Price history collection**: `domain/model/PriceObservation.kt`, `data/local/PriceHistoryRepository.kt`, `data/local/FilePriceHistoryRepository.kt`, `domain/usecase/GetPriceHistoryUseCase.kt`, `domain/usecase/CompareRidesUseCase.kt`, `ui/viewmodel/HistoryViewModel.kt`, `ui/screen/HistoryScreen.kt`.
- **Simple UI**: `ui/HopShareApp.kt`, `ui/components/RouteHeader.kt`, `ui/components/RouteElements.kt`, `ui/components/RideDiscoveryBottomSheet.kt`, `ui/screen/LocationSelectionScreen.kt`, `ui/components/InteractivePinDropOverlay.kt`, `ui/screen/SettingsScreen.kt`, `ui/map/HopShareMapView.kt`, `ui/map/MapLibreMapView.kt`, `ui/map/OsmMapView.kt`, `ui/screen/SearchScreen.kt`, `ui/screen/ResultsScreen.kt`, `ui/theme/Theme.kt`, `ui/theme/Color.kt`, `ui/theme/ThemePalette.kt`.
- **Pick ride by number of passengers (auto-select vehicle)**: `ui/components/PrimaryRidePreferenceSelector.kt`, `domain/fare/FareEngine.kt`, `domain/model/VehicleCategory.kt`, `domain/usecase/CompareRidesUseCase.kt`, `ui/viewmodel/RideSearchViewModel.kt`, `data/local/UserPreferencesRepository.kt`.

## 5. Gaps / TODO
_Last audited 2026-10-23 (Antigravity sweep + Claude verification)._

Open:
- **Estimated fares**: all 6 adapters use `TariffEngine.calculateFare`; no provider offers a public fare API.
- **Guessed deep links**: `rapido://`, `nammayatri://`, `blusmart://` schemes and the BluSmart/Shoffr package names
  (`ProviderType.kt`, `AndroidManifest.xml` `<queries>`) are unverified. `DirectBookingDialog.dispatchProviderHandoff`
  falls back deep link -> installed app -> website, so a wrong link degrades instead of failing.
- **In-app booking is simulation only**: `DefaultBookingOrchestrator` production capabilities hand off for every provider;
  `SIMULATED_NAMMA_YATRI_CAPABILITIES` (tests) drives the mock Beckn flow until a real BAP gateway is integrated.
- **Ads/Pro**: release builds use test ad IDs until `ADMOB_APP_ID`/`ADMOB_BANNER_ID` are supplied (see
  `docs/PLAY_STORE_RELEASE.md`). Consent comes from Google UMP; the old `personalizedAdsConsentFlow` pref is unused.
- **Synthetic pickup candidates**: fixed offset templates in `PickupCandidateGenerator.kt`, not real street nodes.
- **Map tiles**: OpenFreeMap public server (free, no key; check its terms before release). MapLibre falls back to
  osmdroid if the style fails to load. Centre-pin panning works on MapLibre and OSM; the Google Maps and vector
  fallbacks still move the pin by tap. Pin and GPS pickup names come from Photon reverse geocoding (nearest curated place as instant fallback).
- **Unused settings**: currency/distance-unit prefs still exist in the repository/ViewModel but their (non-working)
  Settings controls were removed; Home/Work have no editing UI.
- **Fallback maps**: `GoogleMapsCanvas` (unreachable: nothing sets `preferGoogleMapsIfConfigured`) still ignores `showRoute`.
- **Strings**: ~210 user-facing strings are hardcoded in Compose (no `strings.xml`), so the app can't be translated yet.
- **Dead code**: `PedestrianRoutingService.kt`, `SearchScreen.kt`, `ResultsScreen.kt`, `HeroRecommendationCard.kt` (only ResultsScreen uses it).

Fixed 2026-10-25 (UI pass): status/nav bar icons follow the in-app theme; no ad banner on the ride list (sat under
Book); Book button clears the gesture bar; map-picker Back returns to place search; trips > 150 km show an error
instead of absurd fares; map attribution moved top-left (sheet hid it); recenter respects the sheet and pin start;
OSM/canvas fallbacks draw pickup only at home and hide FABs on the ride list; booking dialog scrolls; duplicate
search results can't crash the list; History asks for a drop instead of showing the placeholder corridor; readable
savings/walk text (`savingsText`/`walkText`) and brand badges; Settings shows "Any" ride type; radio/tab semantics
and 48 dp targets on chips, swatches, sheet handle and map buttons.

Fixed 2026-10-25: rotation no longer re-runs the launch GPS request / permission prompt; preferences opened from the
ride list return to it; "Fastest" keeps no-walk pickups; sheet drag no longer banks wrong-way distance; selected ride
survives pickup-filter switches; "Clear data" keeps settings and resets results; swap cancels a pending GPS fix; GPS
street name refreshes pickup spots; search/reverse-geocode errors other than IOException no longer crash; MapLibre
fit guards a zero-height strip; maps no longer start/resume twice; savings < ₹0.5 not shown as "Save ₹0"; history
summary jobs cancel stale lookups; recents filter, focus crash and TSV `\r` fixed; fake sponsored placements removed.
- **Place search**: Google Places (New) when `PLACES_API_KEY` (or `MAPS_API_KEY`) is set — same coverage as Google
  Maps; Google results have no coordinates until picked (`RideSearchViewModel.selectSearchResult` → `resolve`).
  Without a key (the free default), or if Google fails: Android `Geocoder` (`DeviceGeocoderSearch`, free, Google
  data on Play-services phones, ~5 results) merged with Photon (photon.komoot.io, OSM, fair-use, no key); both limited
  to a Bengaluru box. Reverse geocoding (pin/GPS names) still uses Photon. Saved recents
  keep coordinates on-device (SharedPreferences), separate from anonymized price history.
- **Google Maps key** empty by default -> OSM fallback.

Fixed 2026-10-23: price history persists (`FilePriceHistoryRepository`, background writes); group-size mode lists all
vehicle types (saved category no longer filters results; category pref is nullable); raising passengers clears a too-small
vehicle choice; walking savings compare per vehicle type; stale pickup filter cleared when radius shrinks; route changes
refresh visible results; GPS lookup cancelled by manual pickup; same pickup/drop rejected; map taps only act in pin mode;
location category chips filter; pickup/destination field focus synced with ViewModel; history labels similar-distance
fallback; osmdroid cache in app storage; light-theme colours for filter pills and sponsored card; walk radius capped at
`MAX_WALKING_LIMIT_METERS` (1000 m) everywhere.
