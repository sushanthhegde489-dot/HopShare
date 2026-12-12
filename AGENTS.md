# HopShare — agent guide

Android (Kotlin, Jetpack Compose) app: compares ride fares across Uber, Ola, Rapido, Namma Yatri, BluSmart and Shoffr,
searches cheaper pickup points within a walking radius, picks the best ride for a group size, records price history,
and earns revenue through light ads.

## Read this first (saves tokens)
- `docs/FILE_MAP.md` — every source file with purpose + key symbols, a feature → files index, and known gaps.
  Use it to find the 1–3 files you need instead of scanning the tree. Update it when you add/rename/delete a file.
- Deeper design docs live in `docs/engineering/00_*.md` … `15_*.md`; open only the one you need.

## Layout
`ui/` (Compose screens, components, map, ads) → `ui/viewmodel/` → `domain/` (usecase, fare, booking, model)
→ `data/` (provider adapters + TariffEngine, location, local storage). Manual DI in `di/AppContainer.kt`.

## Build & test
- JDK is not on PATH: `export JAVA_HOME=/opt/android-studio/jbr` (fish: `set -x JAVA_HOME /opt/android-studio/jbr`).
- Unit tests: `./gradlew testDebugUnitTest` (JVM only, ~30 s). Tests in `app/src/test/java/com/sushanth/hopshare/`.
- Never modify the build environment or stub dependencies to make tests pass.

## Conventions
- Fares are estimated by `data/provider/TariffEngine.kt`; providers have no public fare APIs. Booking hands off via deep links.
- Ads: `ui/ads/HopShareAdBanner.kt` (AdMob, test IDs) and `ui/components/SponsoredPlacementCard.kt`. Keep ads non-intrusive:
  no interstitials, no ads over the map or booking flow.
- Price history is anonymized to area hashes (`LocationPoint.toPrivacyAreaHash`); never store raw coordinates.
