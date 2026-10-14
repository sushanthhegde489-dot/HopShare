# 05 — PROVIDER INTEGRATIONS: HOPSHARE

This document records the exact capability, technical specifications, authentication status, deep-link format, and operational boundaries for each mobility provider.

## 1. Provider Capabilities Matrix

| Provider | Status | Live Estimate API | Deep-Link Booking | Capacity Data | Supported Cities | Verified Format / URI Scheme |
|---|---|---|---|---|---|---|
| **Uber** | `DEEPLINK_ONLY` / `SIMULATED_ESTIMATE` | Restricted Partner API (OAuth 2.0 / Uber Rides API) | YES | Yes (Auto: 3, Uber Go: 4, XL: 6) | Nationwide (India + Global) | `uber://?action=setPickup&pickup[latitude]=...&pickup[longitude]=...&dropoff[latitude]=...` / `https://m.uber.com/ul/` |
| **Ola** | `DEEPLINK_ONLY` / `SIMULATED_ESTIMATE` | Private / No Public Consumer API | YES | Yes (Auto: 3, Mini: 4, Prime Sedan: 4, Prime SUV: 6) | Nationwide (India) | `olacabs://app/launch?lat=...&lng=...&drop_lat=...&drop_lng=...` |
| **Rapido** | `DEEPLINK_ONLY` / `SIMULATED_ESTIMATE` | Private Mobile Backend (App only) | YES | Yes (Bike: 1, Auto: 3, Cab Economy: 4) | 100+ Indian cities | `rapido://ride?pickup_lat=...&pickup_lng=...&drop_lat=...&drop_lng=...` |
| **Namma Yatri** | `PARTIAL` / `OPEN_SPEC` | Beckn Protocol / Moving Tech Open Mobility APIs | YES | Yes (Auto: 3, Cab AC: 4, Non-AC: 4, XL: 6) | Bengaluru, Mysuru, Kochi, Delhi, Kolkata | `nammayatri://ride?pickup=...&drop=...` / Open Mobility Specs |
| **BluSmart** | `DEEPLINK_ONLY` / `SIMULATED_ESTIMATE` | Private Fleet Dispatch API | YES | Yes (Blu EV Sedan: 4, Blu XL: 6) | Delhi-NCR, Bengaluru | `blusmart://` / Play Store fallback |
| **Shoffr** | `DEEPLINK_ONLY` / `SIMULATED_ESTIMATE` | Web booking engine (Shoffr.in) | YES | Yes (EV SUV / BYD Atto3: 4 passengers + luggage) | Bengaluru (Airport & Intercity) | `https://shoffr.in/book?pickup=...&destination=...` |

---

## 2. Honest Integration Rules

1. **Strict Transparency**: Because Uber, Ola, Rapido, and BluSmart do not offer open, unauthenticated public consumer rate APIs without strict commercial partner agreements, HopShare uses:
   - Verified deep-link booking triggers directly to the respective apps with pre-filled pickup and drop-off coordinates.
   - Calibrated local heuristic fare calculators based on official published tariff structures (base fare + per km + per minute + peak/surge models for Bengaluru/Delhi/Mumbai).
   - Clear visual badges on every ride card: `[Deep-Link]` and `[Estimated Tariff]`. We never pretend these are real-time locked-in contractual driver bids.
2. **Deep-Link Verification**: When the user taps "Book on Uber" or "Book on Ola", the app directly dispatches the official deep-link intent. If the native provider app is not installed, it falls back gracefully to the mobile web booking URL or Google Play Store listing.
3. **Capacity Constraints**:
   - Auto-rickshaws: strictly max 3 passengers.
   - Standard Cabs / Hatchbacks / Sedans: strictly max 4 passengers.
   - SUVs / XL: 6 passengers.
   - Bikes (Rapido): strictly 1 passenger.

---

## 3. Deep-Link Intent Specifications

### Uber
- Android Package: `com.ubercab`
- Intent URI:
  `https://m.uber.com/ul/?action=setPickup&pickup[latitude]={origin_lat}&pickup[longitude]={origin_lng}&pickup[nickname]={origin_name}&dropoff[latitude]={dest_lat}&dropoff[longitude]={dest_lng}&dropoff[nickname]={dest_name}`

### Ola
- Android Package: `com.olacabs.customer`
- Intent URI:
  `olacabs://app/launch?lat={origin_lat}&lng={origin_lng}&drop_lat={dest_lat}&drop_lng={dest_lng}`

### Rapido
- Android Package: `com.rapido.passenger`
- Intent URI:
  `rapido://ride?pickup_lat={origin_lat}&pickup_lng={origin_lng}&drop_lat={dest_lat}&drop_lng={dest_lng}`

### Namma Yatri
- Android Package: `in.juspay.nammayatri`
- Intent URI:
  `nammayatri://booking?pick_lat={origin_lat}&pick_lng={origin_lng}&drop_lat={dest_lat}&drop_lng={dest_lng}`

### BluSmart
- Android Package: `com.mowbly.blusmart`
- Intent URI:
  `blusmart://book?pickup_lat={origin_lat}&pickup_lng={origin_lng}&dropoff_lat={dest_lat}&dropoff_lng={dest_lng}`

### Shoffr
- Web Fallback:
  `https://shoffr.in/book?pickup={origin_name}&dropoff={dest_name}`

---

## 4. Direct In-App Booking Architecture & Beckn Open Network

### 1. Capability Realities Across Providers
- **Namma Yatri**: Built on the open-source Beckn mobility specification (Beckn BAP/BPP gateway). Direct in-app booking is architecturally supported via open JSON RPC schemas (`/search`, `/select`, `/init`, `/confirm`, `/status`, `/cancel`). Fares are settled directly with driver upon trip completion.
- **Uber**: Consumer booking APIs are strictly gated behind official commercial partner programs requiring OAuth 2.0 user authorization, client credentials, and server-side secret management. HopShare uses transparent deep-link handoff (`OFFICIAL_DEEPLINK_HANDOFF`).
- **Ola / Rapido / BluSmart**: Gated behind private app session tokens and anti-bot protections. HopShare enforces honest deep-link handoff rather than scraping or spoofing private app sessions.
- **Shoffr**: Premium fleet dispatch managed via web portal (`OFFICIAL_WEB_PORTAL`).

### 2. State Progression & Idempotency Safeguards
HopShare manages in-app booking state through `BookingOrchestrator`:
- `INITIALIZING` -> `AWAITING_USER_CONFIRMATION` -> `CONFIRMING` -> `BOOKED` -> `CANCELLED` / `FAILED`.
- Every booking request is accompanied by a unique UUID `idempotencyToken`. Duplicate taps or concurrent requests return the existing active booking instance rather than initiating duplicate orders.
