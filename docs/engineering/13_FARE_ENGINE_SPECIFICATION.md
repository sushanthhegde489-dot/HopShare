# 13 — FARE ENGINE & RANKING SPECIFICATION: HOPSHARE

This document formally specifies the mathematical rules, filtering steps, tie-breaking, and ranking criteria of the HopShare Fare Engine.

## 1. Input Parameters
- `origin`: Coordinates & landmark name.
- `destination`: Coordinates & landmark name.
- `passengers`: Integer $\ge 1$ (e.g. 1, 2, 3, 4, 6).
- `maxWalkingDistanceMeters`: Double $\ge 0$ (e.g. 0, 150, 300, 500, 800).
- `luggageRequired`: Boolean (optional).

## 2. Normalization & Filtering Pipeline

```mermaid
flowchart TD
    Raw[Raw Provider Estimates] --> CapFilter[1. Passenger Capacity Filter]
    CapFilter --> WalkFilter[2. Walking Radius Filter]
    WalkFilter --> TotalCostNorm[3. Total Payable Cost Normalization]
    TotalCostNorm --> SavingsCalc[4. Net Walking Savings Calculation]
    SavingsCalc --> Ranking[5. Multi-Criteria Ranking & Tie-Breaker]
    Ranking --> Output[Ranked Ride Options]
```

### Step 1: Passenger Capacity Filter
$$\text{eligible}(\text{option}) = (\text{option.capacity} \ge \text{passengers})$$
- If `passengers == 1`: Bikes, Autos, Sedans, SUVs eligible.
- If `passengers \in \{2, 3\}`: Autos, Sedans, SUVs eligible. (Bikes strictly excluded).
- If `passengers \in \{4\}`: Sedans, Hatchbacks, SUVs eligible. (Autos strictly excluded).
- If `passengers > 4`: SUVs / XL options strictly required (e.g. Uber XL, Ola Prime SUV, BluSmart XL). Standard sedans strictly excluded unless multi-vehicle split is requested.

### Step 2: Walking Radius Filter
$$\text{pedestrianDistance}(\text{candidate}) \le \text{maxWalkingDistanceMeters}$$
Candidates with walking distance exceeding the user-configured limit are strictly excluded from comparison.

### Step 3: Total Payable Cost Normalization
$$\text{TotalFare} = \text{BaseFare} + \text{DistanceFare} + \text{TimeFare} + \text{Tolls} + \text{Taxes} + \text{Surge}$$
- Never treat missing fees as zero. If fee breakdown is uncertain, a confidence score is attached and bounds $[Fare_{min}, Fare_{max}]$ are maintained.

### Step 4: Net Walking Savings Calculation
Let $F_{cur}$ be the cheapest eligible fare at the user's current pickup location.
For any nearby pickup candidate $P_k$ with fare $F(P_k)$:
$$\Delta \text{Savings}(P_k) = F_{cur} - F(P_k)$$
- If $\Delta \text{Savings} > 0$, walking saves money.
- If $\Delta \text{Savings} \le 0$, walking to $P_k$ yields zero financial savings.

### Step 5: Recommendation Ranking & Tie-Breakers
1. **Primary Rank**:
   - For Current Location: Sorted by lowest total fare ascending.
   - For Nearby Discovery: Sorted by net savings $\Delta \text{Savings}$ descending.
2. **Tie-Breaker**:
   If two options have identical total fare (within ₹5 difference):
   1. Lower walking distance wins.
   2. Shorter estimated pickup wait time (ETA) wins.
   3. Greater data freshness / estimate confidence wins.
   4. Stable alphanumeric provider ordering (Uber -> Ola -> Rapido -> Namma Yatri -> BluSmart -> Shoffr).
