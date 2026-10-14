# 14 — DATA GOVERNANCE & PRIVACY: HOPSHARE

This document outlines privacy boundaries, location data handling, analytics governance, and user controls.

## 1. Principles
1. **Zero Tracking**: HopShare does not operate a background location tracking service. Location is requested exclusively while using the application (`ACCESS_FINE_LOCATION` or `ACCESS_COARSE_LOCATION`).
2. **Manual Fallback**: Users can decline location permission at any time and still access 100% of the app's features by manually typing or selecting landmarks.
3. **Local Spatial Anonymization**: When price observations are recorded for historical trend analysis, coordinates are truncated to a ~1.1km grid (2 decimal places) or geohash 5. Precise house numbers or exact street addresses are discarded.
4. **Third-Party Isolation**: No GPS coordinates or origin/destination pairs are shared with ad networks or non-mobility third parties.

## 2. Retention & User Controls
- **DataStore Preferences**: Preferences (theme, ride mode, group size, walking radius, saved home/work, currency, distance units) are stored locally in Jetpack DataStore Preferences (`hopshare_preferences.preferences_pb`).
- **History Retention Limit**: 90 days maximum for local aggregated price observations and recent transit searches.
- **Data Purge**: Users have a single-tap "Clear All Stored Data" action in Settings that immediately purges recent searches, saved places, and historical price records.
- **Export**: Users can view stored observations directly in the Trends tab.

## 3. OpenStreetMap & Tile Policy Compliance
- **Tile Usage Policy Compliance**: Follows the official OpenStreetMap Foundation Tile Usage Policy.
- **Attribution**: Clearly visible on map canvas and in Settings (`© OpenStreetMap contributors`).
- **User-Agent Header**: Configured with unique identification (`HopShare-Android/1.0`).
- **No Prohibited Prefetching**: Tiles are fetched on-demand based on viewport; bulk downloading and automated tile scraping are strictly prohibited.

## 4. Advertising & Monetization Governance
- **Zero Coordinate Sharing**: No location coordinates or route endpoints are sent to Google Mobile Ads.
- **Targeting Isolation**: Banner ads are non-personalized or use Google UMP consent framework.
- **Transaction Concealment**: Ads are concealed during booking confirmation dialogs and active driver tracking.

## 5. Compliance Alignment
- Aligned with the Digital Personal Data Protection Act (DPDP Act, India) and GDPR principles: purpose limitation, data minimization, storage limitation, and confidentiality.
