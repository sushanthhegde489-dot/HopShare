# 06 — TESTING AND QUALITY: HOPSHARE

This document outlines the testing strategy, quality gates, test execution log, and verification standards.

## 1. Testing Strategy

1. **Unit Tests (JVM / Test Suite)**:
   - `FareEngineTest`: Validates sorting, group-size eligibility, walking distance limits, tie-breaking, fee calculation, and currency sanity.
   - `PickupDiscoveryTest`: Validates candidate generation, spatial offsets, distance filtering, and savings math.
   - `ProviderAdapterTest`: Validates deep-link formatting, error resilience, timeout handling, and capability modeling.
   - `PriceHistoryTest`: Validates observation recording, spatial hashing, median and min/max aggregation, and data purge.
2. **Integration Tests**:
   - `CompareRidesUseCaseTest`: Validates end-to-end coordination of candidate generation, provider querying, normalization, and ranking.
3. **Quality Gates**:
   - Every domain business rule must have direct automated assertions.
   - Zero test flakiness (deterministic fixtures, fixed timestamps).
   - Clean compilation under Kotlin 2.2 and AGP 9.4 with zero warnings.

## 2. Test Execution Commands
```bash
# Set JDK environment
export JAVA_HOME=/opt/android-studio/jbr
export PATH=$JAVA_HOME/bin:$PATH

# Run all unit tests
./gradlew test

# Run assemble debug build
./gradlew assembleDebug
```

## 3. Test Verification Matrix

| Component | Target Test Class | Scope | Status |
|---|---|---|---|
| Fare Normalization & Ranking | `FareEngineTest` | JVM Unit Test | PENDING IMPLEMENTATION |
| Group Capacity Rules | `FareEngineTest` | JVM Unit Test | PENDING IMPLEMENTATION |
| Walking Distance & Routing | `PickupDiscoveryTest` | JVM Unit Test | PENDING IMPLEMENTATION |
| Provider Deep Links & Adapters | `ProviderAdapterTest` | JVM Unit Test | PENDING IMPLEMENTATION |
| Price History Aggregation | `PriceHistoryTest` | JVM Unit Test | PENDING IMPLEMENTATION |
| End-to-End Search Orchestration | `CompareRidesUseCaseTest` | JVM Unit Test | PENDING IMPLEMENTATION |
| Baseline Android Test | `ExampleUnitTest` | Baseline JVM | VERIFIED (PASSING) |
