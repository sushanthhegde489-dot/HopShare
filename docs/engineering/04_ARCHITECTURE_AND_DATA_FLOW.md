# 04 — ARCHITECTURE AND DATA FLOW: HOPSHARE

## 1. High-Level Architectural Layers

HopShare is built using a clean layered architecture adhering to Android modern architecture guidelines:

```mermaid
flowchart TD
    subgraph UI ["Presentation Layer (Jetpack Compose - Map-First)"]
        Activity[MainActivity]
        AppScaffold[HopShareApp]
        MapView[HopShareMapView]
        MapCanvas[InteractiveMapCanvas / GoogleMapsCanvas]
        RoutePanel[FloatingRoutePanel]
        BottomSheet[RideDiscoveryBottomSheet (Collapsed/Expanded/Results)]
        SearchVM[RideSearchViewModel]
        HistoryVM[HistoryViewModel]
    end

    subgraph Domain ["Domain Layer (Business Logic & Pure Kotlin)"]
        CompareRidesUC[CompareRidesUseCase]
        FareEngine[FareEngine & Normalizer]
        HistoryUC[GetPriceHistoryUseCase]
        Models[Domain Models: RideOption, LocationPoint, PickupPoint, etc.]
    end

    subgraph Data ["Data Layer (Repositories & Adapters)"]
        CandidateGen[PickupCandidateGenerator]
        LocService[LocationService / DefaultLocationService]
        ProviderManager[ProviderManager (Bounded Concurrency)]
        HistoryRepo[PriceHistoryRepository / InMemoryPriceHistoryRepository]
    end

    subgraph Providers ["External Provider Adapters"]
        Uber[UberAdapter]
        Ola[OlaAdapter]
        Rapido[RapidoAdapter]
        NY[NammaYatriAdapter]
        BluSmart[BluSmartAdapter]
        Shoffr[ShoffrAdapter]
    end

    Activity --> AppScaffold
    AppScaffold --> MapView & RoutePanel & BottomSheet
    MapView --> MapCanvas
    AppScaffold --> SearchVM & HistoryVM
    SearchVM --> CompareRidesUC
    SearchVM --> LocService
    HistoryVM --> HistoryUC

    CompareRidesUC --> FareEngine
    CompareRidesUC --> CandidateGen
    CompareRidesUC --> ProviderManager
    CompareRidesUC --> HistoryRepo
    HistoryUC --> HistoryRepo

    ProviderManager --> Uber & Ola & Rapido & NY & BluSmart & Shoffr
```

## 2. Core Data Flow: Search to Recommendation

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant UI as ResultsScreen / ViewModel
    participant UC as CompareRidesUseCase
    participant CandGen as CandidateDiscovery
    participant PM as ProviderManager
    participant Engine as FareEngine
    participant Adapters as Provider Adapters (x6)

    User->>UI: Enter Pickup, Destination, 3 Passengers, 300m Walking Radius
    UI->>UC: execute(origin, destination, passengers=3, walkingRadius=300m)
    UC->>CandGen: generateCandidates(origin, maxRadiusMeters=300m)
    CandGen-->>UC: [Origin, Cand_A(120m), Cand_B(240m)]
    
    par For Each Candidate Point
        UC->>PM: fetchEstimates(candidate, destination, passengers=3)
        PM->>Adapters: fetch in parallel (with 4s timeout)
        Adapters-->>PM: Normalized Estimates / Errors
        PM-->>UC: Candidate Estimates List
    end

    UC->>Engine: normalizeAndRank(candidateEstimates, passengers=3, maxRadius=300m)
    Note over Engine: 1. Filter out capacity < 3<br/>2. Exclude walking > 300m<br/>3. Compute Total Fare<br/>4. Rank by Savings & Price
    Engine-->>UC: Ranked RideComparisonResult
    UC-->>UI: emit(Success(result))
    UI-->>User: Display Hero "Walk 120m to save ₹65" + Full Ranked List
```

## 3. Resilience & Failure Isolation
1. **Per-Provider Timeouts**: Each adapter network call is bounded to a maximum of 4 seconds using Kotlin coroutine `withTimeoutOrNull`.
2. **Partial Result Fallback**: If 1 or 2 providers fail or timeout, the remaining providers are ranked without failing the user request. A subtle warning banner indicates which provider timed out.
3. **Structured Concurrency**: Navigating away or changing search queries immediately cancels in-flight jobs via `viewModelScope`.

## 4. Privacy Boundaries
- Precise coordinates are stored only in volatile memory during the active session.
- Historical route observations truncate coordinates to a privacy-preserving ~1km spatial bucket (geohash 5 / 2 decimal places) before local storage.
- External analytics or ad components never receive ride coordinates or destination addresses.
