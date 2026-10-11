# 12 — UI/UX SPECIFICATION: HOPSHARE

## 1. Visual Design Philosophy & Design System
HopShare follows a minimal, functional, and information-dense design language inspired by modern mobility tools and aviation displays:
- **Clean Contrast**: Deep slate backgrounds in dark mode (`#0B0F17`), crisp elevated cards (`#151C28`), and high-legibility typography.
- **Accents**:
  - Primary Brand Accent: Emerald green (`#10B981`) for verified savings and cheapest recommendations.
  - Secondary: Electric Cyan (`#06B6D4`) for walking discovery.
  - Warning/Caveats: Amber (`#F59E0B`).
  - Sponsored Badge: Subtle Slate/Muted Grey (`#64748B`) with small, crisp outline.
- **Typography Hierarchy**:
  - Headline: Clean sans-serif (Inter/Roboto), 22sp bold for key recommendations.
  - Fares: Large prominent numerals (28sp bold) with explicit currency prefix (`₹`).
  - Badges: 11sp uppercase tracking for provider names and capacity (`AUTORICKSHAW • 3 SEATS`).

## 2. Screen Hierarchy & Navigation
1. **Search & Plan Screen (`SearchScreen`)**:
   - Origin / Pickup selector (with "Use My Current Location" button and fast presets: Indiranagar, Koramangala, Airport, Railway Station).
   - Destination selector.
   - Passenger Group Selector (1 to 6+ with interactive chips/stepper).
   - Maximum Walking Radius (Chips: `0m`, `150m`, `300m`, `500m`, `800m`).
   - "Compare Rides" prominent primary action button.
2. **Comparison & Discovery Screen (`ResultsScreen`)**:
   - **Hero Recommendation Banner**: Prominently highlights the cheapest overall choice.
     - E.g.: *"Walk 120m to Corner Bakery — Save ₹65 with Rapido Auto"*.
   - **Pickup Point Filter Tabs**: Toggle between "At Current Pickup" vs "Best Nearby Pickups".
   - **Provider Comparison Cards**:
     - Provider logo/badge (Uber, Ola, Rapido, Namma Yatri, BluSmart, Shoffr).
     - Vehicle type & capacity (`Sedan • 4 Seats`).
     - Estimated arrival / pickup wait (`ETA 3 mins`).
     - Total Fare (`₹215`).
     - Walking distance & estimated time (`120m • ~2 min walk`).
     - "Book Ride" CTA button triggering native app intent or web fallback.
   - **Sponsored Placement Card**: Clearly designated `SPONSORED` card cleanly separated from organic results.
3. **Price History & Trends Screen (`HistoryScreen`)**:
   - Route selector.
   - Historical fare distribution (Lowest recorded, Median, Highest recorded).
   - Sample recency & surge hour indicators.
   - Transparent disclaimer: *"Historical data is observational and does not guarantee current provider pricing"*.

## 3. Responsive States & Accessibility
- **Loading State**: Shimmer cards with subtle animation; no infinite blocking spinner.
- **Partial Failure State**: If Ola or BluSmart times out, display an alert chip: *"BluSmart timed out. Showing remaining 5 providers."*
- **Empty State**: If passenger count is 6 and no 6-seater vehicles are available within the walking limit, clearly state: *"No single vehicle fits 6 passengers within 300m. Consider booking 2 standard cabs."*
- **Accessibility**: Screen reader semantics on all buttons; high-contrast ratios (≥ 4.5:1).
