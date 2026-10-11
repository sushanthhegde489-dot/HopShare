# 14 — DATA GOVERNANCE & PRIVACY: HOPSHARE

This document outlines privacy boundaries, location data handling, analytics governance, and user controls.

## 1. Principles
1. **Zero Tracking**: HopShare does not operate a background location tracking service. Location is requested exclusively while using the application (`ACCESS_FINE_LOCATION` or `ACCESS_COARSE_LOCATION`).
2. **Manual Fallback**: Users can decline location permission at any time and still access 100% of the app's features by manually typing or selecting landmarks.
3. **Local Spatial Anonymization**: When price observations are recorded for historical trend analysis, coordinates are truncated to a ~1.1km grid (2 decimal places) or geohash 5. Precise house numbers or exact street addresses are discarded.
4. **Third-Party Isolation**: No GPS coordinates or origin/destination pairs are shared with ad networks or non-mobility third parties.

## 2. Retention & User Controls
- **History Retention Limit**: 90 days maximum for local aggregated price observations.
- **Data Purge**: Users have a single-tap "Clear All Historical Data" button in Settings.
- **Export**: Users can view the number of stored historical price observations.

## 3. Compliance Alignment
- Aligned with the Digital Personal Data Protection Act (DPDP Act, India) and GDPR principles: purpose limitation, data minimization, storage limitation, and confidentiality.
