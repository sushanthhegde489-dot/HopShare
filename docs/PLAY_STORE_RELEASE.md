# HopShare — Play Store release & monetization guide

How HopShare earns money, what you must set up before publishing, and the answers for Play Console forms.

## 1. How the app earns money

| Stream | How it works | Where in code | What you set up |
|---|---|---|---|
| **AdMob banner** | One adaptive banner in its own slot below the map. Hidden during booking, on the map picker, in place search and for Pro users. Requested only after Google's consent form (UMP) allows it. | `ui/ads/HopShareAdBanner.kt`, `ui/ads/AdsConsentManager.kt` | AdMob app + banner unit, GDPR message |
| **HopShare Pro** | One-time Google Play in-app purchase that removes ads. Restorable, acknowledged automatically, re-checked on every resume (handles refunds). | `data/billing/ProRepository.kt`, Settings → HopShare Pro, banner "Go ad-free" promo | In-app product in Play Console |
| **Uber referrals (optional)** | Uber ride-request links carry your `client_id`, so referred riders are credited to you. Never changes prices or ranking. | `data/provider/UberAdapter.kt` | Uber developer / affiliate account |

Rough expectations: banner eCPM in India is low (often ₹10–40 per 1,000 views), so Pro and referrals usually matter
more per engaged user. Price Pro around ₹79–149; Play sets local prices for other countries.

Ideas for later (not built): a "Pro" price-alert feature (needs background work and a notifications permission), and
referral codes for Ola/Rapido if they open affiliate programmes. Avoid interstitial or rewarded ads in the booking
flow: they hurt ratings and risk Play's "disruptive ads" policy.

## 2. Configure the release build

All secrets go in a git-ignored `keystore.properties` (or `local.properties`, Gradle `-P` flags or environment
variables) at the repo root. Debug builds always use Google's test ad IDs.

```properties
# keystore.properties  (never commit this file)
RELEASE_STORE_FILE=keystore/hopshare-upload.jks
RELEASE_STORE_PASSWORD=...
RELEASE_KEY_ALIAS=upload
RELEASE_KEY_PASSWORD=...

ADMOB_APP_ID=ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY
ADMOB_BANNER_ID=ca-app-pub-XXXXXXXXXXXXXXXX/ZZZZZZZZZZ
PRO_PRODUCT_ID=hopshare_pro
PRIVACY_POLICY_URL=https://<your-github-user>.github.io/<repo>/privacy-policy.html
SUPPORT_EMAIL=sushanthhegde489@gmail.com
# Optional
UBER_CLIENT_ID=
MAPS_API_KEY=
# Optional: Google Places key for autocomplete-style search (falls back to MAPS_API_KEY; empty = free search)
PLACES_API_KEY=
```

- If `ADMOB_APP_ID` or `ADMOB_BANNER_ID` is missing, the release build keeps the **test** IDs. That is safe but earns
  nothing, and Settings shows "Test ads build".
- Create an upload key once:
  `keytool -genkeypair -v -keystore keystore/hopshare-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000`
  and enrol in **Play App Signing** (default for new apps). Back the keystore up somewhere safe.
- Build the bundle: `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`.
- Bump `versionCode` (and `versionName`) in `app/build.gradle.kts` for every upload.

## 3. One-time account setup

1. **Privacy policy** — host `docs/privacy-policy.html` publicly (e.g. GitHub Pages: Settings → Pages → deploy from
   `main` / `docs`). Put the URL in `PRIVACY_POLICY_URL` *and* in Play Console → App content → Privacy policy.
   Review the text and adjust it if you add features.
2. **AdMob** (admob.google.com) — add the app, create a **Banner** unit, copy both IDs into `keystore.properties`.
   Under **Privacy & messaging**, create a **GDPR** message (and the US-states message if offered) and publish it;
   the in-app consent form comes from here. After the app is live, link it to its Play listing and publish an
   `app-ads.txt` file on your developer website.
3. **Play Console → Monetize → Products → In-app products** — create `hopshare_pro` (one-time, non-consumable),
   set a price, activate it. A Payments profile (merchant account) is required.
4. **Testing purchases** — add your Google account under Settings → License testing, upload a build to the
   Internal testing track and install it from Play. Purchases are free for license testers.
5. **Google Places autocomplete (optional)** — not needed: by default search is free, using the phone's built-in
   geocoder (Google data, no key) plus OpenStreetMap. A key adds Google Maps-style as-you-type suggestions. In Google Cloud console: create a project, enable **Places API (New)**, attach billing,
   create an API key and put it in `PLACES_API_KEY`. Restrict the key: *Application restrictions → Android apps*,
   package `com.sushanth.hopshare` with the SHA-1 of your debug key, your upload key **and** Play's app-signing key
   (Play Console → Test and release → App integrity); *API restrictions → Places API (New)* only. Set a daily quota
   cap (e.g. 1,000 autocomplete requests/day) and a budget alert so a spike can't run up a bill. Cost: the app uses
   session tokens and a location-only Place Details call, which Google bills as one cheap session per search; the
   monthly free usage covers a small app.
6. **Uber referrals (optional)** — sign up at developer.uber.com / Uber's affiliate programme and put the
   client id in `UBER_CLIENT_ID`.

## 4. Play Console forms

**App content → Ads:** Yes, the app contains ads.

**Data safety** (based on the current code; re-check if you add features):

| Data type | Collected | Shared | Purpose | Notes |
|---|---|---|---|---|
| Location — approximate and precise | Yes | No | App functionality | Optional. Sent to Google Places (search ranking) and Photon (address lookup) and to the ride app on Book; processed ephemerally, not stored off-device |
| App activity — in-app search history | Yes | No | App functionality | Search text sent to the Play-services geocoder, Photon, and Google Places (if configured); ephemeral |
| Device or other IDs (advertising ID) | Yes | Yes | Advertising | Via Google Mobile Ads SDK |
| App info and performance — diagnostics | Yes | Yes | Advertising, analytics | Collected by the Google Mobile Ads SDK |
| Financial info — purchase history | Yes | No | App functionality | Google Play Billing; HopShare never sees payment details |

- Data is encrypted in transit: **Yes** (all endpoints are HTTPS).
- Users can request deletion: in-app "Clear data" removes on-device data; there are no accounts or servers.
- Google's own guidance for the Mobile Ads SDK's declarations: developers.google.com/admob/android/privacy/play-data-disclosure

**Content rating:** utility / travel, no user-generated content, no gambling → typically "Everyone".
**Target audience:** 18+ (or 13+). Do **not** target children; the ads SDK is not set up for families.
**Permissions:** foreground location only (`ACCESS_FINE/COARSE_LOCATION`), explained in an in-app dialog before
Android's prompt. No background location, so no location declaration form is needed.
**Financial features declaration:** none.

## 5. Store listing guidance (avoid policy rejections)

- Don't use Uber/Ola/Rapido logos or names in the app icon, title or screenshots as if HopShare were theirs.
  Naming them in the description to say which apps are compared is fine.
- Include the disclaimer: *"HopShare is an independent app and is not affiliated with Uber, Ola, Rapido, Namma Yatri,
  BluSmart or Shoffr. Fares shown are estimates; the final price is confirmed in the provider's app."*
- Don't claim "real-time" or "exact" prices: fares come from public tariff estimates (`TariffEngine`).
- Note BluSmart's service status before launch: if a provider no longer operates, remove it so the listing isn't misleading.

Suggested short description (≤80 chars): *Compare estimated cab, auto & bike fares and find cheaper pickup spots.*

## 6. Pre-launch checklist

- [ ] `./gradlew testDebugUnitTest` passes
- [ ] `./gradlew bundleRelease` with live AdMob IDs and signing config
- [ ] Settings no longer shows "Test ads build" in the release build
- [ ] Privacy policy URL opens from Settings
- [ ] Pro purchase + "Restore purchase" tested on the internal track with a license tester
- [ ] Consent form appears when testing from an EEA location (AdMob → Privacy & messaging → test devices)
- [ ] Data safety, Ads, Content rating, Target audience and Privacy policy completed in Play Console
- [ ] Map tile terms checked: OpenFreeMap (main map) and CARTO basemaps (fallback map; commercial use may need a CARTO licence)
