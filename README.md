# Mandi Online

**An Android marketplace where farmers post crops for sale and nearby buyers find them, see the price and reach the seller directly.**

Android 8.0+ (minSdk 26) | Kotlin + Jetpack Compose | English and Hindi complete, 8 more Indian languages planned | Current build: v1.001 (test)

## What it does

Farmers post the crop they want to sell. Buyers choose their district or tehsil, pick a crop, and see a **mandi price board**: crop, quantity, price per quintal and how far each lot is from them. A listing shows photos and the seller's details, and opens Google Maps directions to the exact spot.

Selling is quick: pick the crop, enter quantity and price, stand at the crop and capture the GPS point, add photos, and post.

## Key features

**For buyers**
- Search by district or tehsil (English or local script), or browse state, then district.
- Price board with crop, variety, quantity, price, place and how long ago it was posted.
- Distance from you, calculated on your own phone (straight-line km).
- Sort by nearest, newest, price (low to high or high to low) and quantity.
- Crop catalogue in 12 categories with search.
- Navigate to the crop's GPS point with Google Maps.
- Browse without an account; sign-in is needed only to sell.

**For sellers**
- Post a crop: variety, quantity (kg, quintal, tonne, crate, piece), price, negotiable or fixed.
- Capture the exact GPS point, with accuracy shown.
- Photos from camera or gallery, compressed before upload.
- My listings: mark as sold, renew or delete.
- Listings expire automatically so the board stays fresh.

**Account and safety**
- Google sign-in, no separate password.
- Delete-my-account option.
- Posting limits and per-user access rules are enforced on the server (row-level security).

## Languages

Hindi, English, Marathi, Gujarati, Punjabi, Bengali, Tamil, Telugu, Kannada, Malayalam. English and Hindi are complete; the other eight are being translated.

## Screenshots

| Home | Price board | Listing details |
|:---:|:---:|:---:|
| <img src="docs/screenshots/02-home.png" width="220" alt="Home: choose district and crop" /> | <img src="docs/screenshots/03-price-board.png" width="220" alt="Price board with filters" /> | <img src="docs/screenshots/04-detail.png" width="220" alt="Listing details with Navigate" /> |

| Search | Hindi | Language choice |
|:---:|:---:|:---:|
| <img src="docs/screenshots/05-search.png" width="220" alt="Search district or tehsil" /> | <img src="docs/screenshots/06-home-hindi.png" width="220" alt="Home screen in Hindi" /> | <img src="docs/screenshots/01-language.png" width="220" alt="Choose your language" /> |

Screenshots are from a test build with sample listings.

## Download / install

Test APKs are published on the [Releases page](https://github.com/drajaytripathi/mandi-online/releases/latest). Install over the previous version; settings are kept. The published release is a test build (v1.000, sample data). The app is in testing, not yet on the Play Store.

## Roadmap

| Version | What's new | Status |
|---|---|---|
| v1.000 | Languages, district/tehsil search, home and price board, distance on phone (sample data) | Released (test) |
| v1.001 | Google sign-in, sell with GPS and photos, My listings, auto-expiry, delete account | Built, server setup in progress |
| v1.002 | Call / WhatsApp seller, price and quantity filters, report / block, free alerts | Planned |
| v1.003 | Ads | Planned |
| v1.004 | Optional paid plans for buyers and sellers (featured listings, state-wide search) | Planned |
| v1.005 | All 10 languages, privacy policy, Play Store closed test | Planned |

## Tech stack

- **App:** Kotlin, Jetpack Compose, minSdk 26, target SDK 36, Gradle (Kotlin DSL)
- **Server:** Supabase (Postgres, Google login, row-level security); schema in `supabase/schema.sql`
- **Photos:** Cloudflare R2 behind a small Worker; code in `worker/photo-worker.js`
- **CI:** GitHub Actions builds an APK on every push; a `vX.XXX` tag publishes a release

## How to build

Requires JDK 17 and the Android SDK.

1. Copy `secrets.properties.example` to `secrets.properties` and fill in your own values (`SUPABASE_URL`, `SUPABASE_ANON_KEY`, `GOOGLE_WEB_CLIENT_ID`, `PHOTO_WORKER_URL`). This file is git-ignored. With the values left empty, the app runs on bundled sample data only.
2. The debug build signs with `keystore/debug.keystore` (key alias `androiddebugkey`, standard Android debug credentials). Key files are git-ignored, so create it once, for example by copying your own `~/.android/debug.keystore` there.
3. Build the debug APK:

```
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
```

For your own backend, run `supabase/schema.sql` in a Supabase SQL editor and deploy `worker/photo-worker.js` as a Cloudflare Worker. Cloud builds read the same four values from GitHub repository secrets.

## Project structure

```
app/src/main/java/com/mandionline/app/
  data/     backend, models, repositories, preferences
  ui/       view model, screens (home, results, detail, sell, account), theme
  util/     geo distance, Google login, photo handling
app/src/main/assets/   crops, locations and sample listings (JSON)
app/src/main/res/      strings (English, Hindi), themes, icons
supabase/   database schema
worker/     photo upload worker
docs/       screenshots
```

## Privacy and data

Browsing needs no account, and distance is computed on your own phone, so your location is not sent while browsing. Signing in uses Google; the seller's own location is captured only when posting a listing. A seller can delete their account from the app. A published privacy policy is planned for v1.005.

## License

All rights reserved.
