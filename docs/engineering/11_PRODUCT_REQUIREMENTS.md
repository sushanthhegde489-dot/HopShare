# 11 — PRODUCT REQUIREMENTS & TRACEABILITY REGISTER: HOPSHARE

This register provides bidirectional traceability from requirements to implementation and verification.

| Req ID | Title | Description | Priority | Target Module | Status | Verification Evidence |
|---|---|---|---|---|---|---|
| **REQ-01** | Multi-Provider Comparison | Support Uber, Ola, Rapido, Namma Yatri, BluSmart, Shoffr in a unified list | P0 | `domain`, `data.provider` | IN_PROGRESS | `ProviderAdapterTest` |
| **REQ-02** | Fare Normalization | Compare total payable estimates, explicit currency, fee breakdown, no fake zero fees | P0 | `domain.fare` | IN_PROGRESS | `FareEngineTest` |
| **REQ-03** | Group-Size First Selection | Direct passenger selector (1-6+), enforce vehicle passenger capacity | P0 | `domain.fare`, `ui` | IN_PROGRESS | `FareEngineTest` |
| **REQ-04** | Nearby Cheaper Pickup Discovery | Search pickup points within user-defined walking radius (0-800m), show net savings | P0 | `data.location`, `domain` | IN_PROGRESS | `PickupDiscoveryTest` |
| **REQ-05** | Deep Link App Handoff | Direct booking intent handoff with origin/destination coordinates pre-filled | P0 | `data.provider`, `ui` | IN_PROGRESS | Deep-link unit tests |
| **REQ-06** | Price History Insights | Track anonymized price observations, display median/range and route trends | P1 | `data.local`, `ui` | NOT_STARTED | `PriceHistoryTest` |
| **REQ-07** | Non-Intrusive Sponsored Card | Sponsored card strictly isolated from organic fare rankings and recommendations | P1 | `ui.components` | NOT_STARTED | UI inspection & rankings tests |
| **REQ-08** | Offline / Partial Resilience | If one provider times out or fails, others continue without blocking UI | P0 | `data.provider` | IN_PROGRESS | Timeout resilience unit test |
| **REQ-09** | Privacy & Permission Controls | Coarse/fine location with full manual selection fallback; zero coordinate tracking | P0 | `ui`, `data.location` | IN_PROGRESS | Manual search tests |
| **REQ-10** | Polish & Accessibility | Material 3, dark/light theme, high contrast, TalkBack labels, responsive layout | P0 | `ui.theme`, `ui.screen` | IN_PROGRESS | Layout verification |
