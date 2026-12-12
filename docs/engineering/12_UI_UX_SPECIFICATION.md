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
1. **Map-First Ride Discovery Home (`HopShareApp` / `HopShareMapView`)**:
   - **Dominant Map Canvas**: Occupies full screen behind floating controls.
     - Supports live Google Maps Compose when API key is provided.
     - High-contrast interactive vector map canvas (`InteractiveMapCanvas`) fallback when uncredentialed: pan & pinch-to-zoom gestures, planar Mercator projection, animated pulsing pickup pin, cyan destination marker, route connector line, walking radius boundary ring, and candidate pickup markers with distance/savings tags.
   - **Floating Route Search Panel (`FloatingRoutePanel`)**:
     - Elevated card floating at the top of the canvas.
     - Editable pickup field with location icon, GPS / Manual indicator badges, and one-tap current GPS trigger.
     - Editable destination field with destination icon.
     - Visual route connector with quick swap button.
     - Popular transit hub quick selection chips (Indiranagar, Koramangala, MG Road, Majestic, Whitefield, Kempegowda Airport BLR).
   - **Draggable Bottom Sheet (`RideDiscoveryBottomSheet`)**:
     - **Collapsed State**: "Find your best ride" header, group size & walking distance badges, prominent emerald "Compare" CTA.
     - **Expanded State**: Group size passenger selector (1 to 6+), walking radius tolerance chips (0m to 800m), nearby candidate pickup discovery strip, and "Compare Rides" CTA.
     - **Results State (Map Preserved Underneath)**:
       - Header with route summary, passenger count, refresh action, and back button.
       - **Hero Recommendation Banner**: Prominently highlights the cheapest overall choice with massive fare typography and net walking savings.
       - **Pickup Savings Filter Tabs / Carousel**: Toggle between doorstep and nearby candidate spots with walking minutes and savings.
       - **Vehicle Category Filter Pills**: Filter by Auto, Cab, EV, XL.
       - **Compact Ride Option Rows**: Consistent provider badges, vehicle capacity, ETA, walking distance, total fare, and "Book" button.
       - **Sponsored Placement Card**: Clearly designated `SPONSORED` card isolated from organic fare rankings.
2. **Price History & Trends Screen (`HistoryScreen`)**:
   - Route selector.
   - Historical fare distribution (Lowest recorded, Median, Highest recorded).
   - Provider average fare breakdown.
   - Transparent disclaimer: *"Historical data is observational and does not guarantee current provider pricing"*.
   - Local data clear action.
3. **Settings & Data Governance Screen (`SettingsScreen`)**:
   - Application integrity and build verification.
   - Privacy guarantees (zero background location, 1km spatial truncation).
   - Local storage records count and immediate data purge button.

## 3. Responsive States & Accessibility
- **Loading State**: Subtle spinner with scanning indicators for all 6 providers.
- **Partial Failure State**: If a provider times out, display an alert chip without blocking remaining provider results.
- **Empty State**: If no vehicles match the passenger group size within walking limits, state clearly: *"No single vehicle fits your party within the walking limit."*
- **Accessibility**: Screen reader semantics on all buttons; high-contrast ratios (≥ 4.5:1); minimum 48dp touch targets.
