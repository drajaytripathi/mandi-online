<div align="center">

# 🌾 Mandi Online

### Buy and sell grain and crops directly, near you

**Farmers · Traders · Wholesalers** · Android · 10 Indian languages

`Status: test builds (v1.001)` · `Android 8.0+` · `Free with optional Premium`

</div>

---

## About this app

**Mandi Online** is a simple marketplace where farmers post the crop they want to sell, and buyers nearby find it, check the price and reach the farm or godown directly, with no middlemen.

Choose your **district or tehsil**, pick a crop, and see every lot on a clear **mandi price board**: crop, quantity, price per quintal and **how far it is from you**. Tap a listing to see photos and the seller's details, and open **Google Maps directions** to the exact spot.

Selling takes less than a minute: pick the crop, enter quantity and price, stand at your crop and tap **Capture GPS here**, add photos, and post.

---

## ✨ Features

### For buyers
- 📍 **Search by district or tehsil**: type the name in English or your own script, or browse state → district. One tap shows **all listings in the district**.
- 📋 **Mandi price board**: crop, variety, quantity, price per unit, place and how long ago it was posted, all in one line.
- 📏 **Distance from you**: calculated on your own phone (straight-line km). Your location never leaves your phone while browsing.
- 🔃 **Sort**: nearest, newest, price low → high, price high → low, biggest quantity.
- 🌱 **Every crop**: 12 categories and 60+ crops (grains, pulses, oilseeds, vegetables, fruits, spices, fibre, cash crops, dry fruits, fodder / bhusa, flowers and more), each with a search.
- 🧭 **Navigate**: Google Maps directions to the crop's exact GPS point.
- 👀 **Browse without an account**: sign-in is needed only to sell or contact a seller.

### For sellers
- ➕ **Post a crop in one page**: crop, variety, quantity (kg / quintal / tonne / crate / piece), price, negotiable or fixed.
- 🛰️ **Exact GPS point** of your crop, with accuracy shown and a "Check on map" button.
- 📷 **Photos from camera or gallery**, automatically made small so they upload fast on slow networks.
- 🗂️ **My listings**: see days left, mark **Sold**, **Renew**, or **Delete** any time.
- ⏳ **Auto-expiry** keeps the board fresh: vegetables, fruits and flowers after 5 days; grains and other crops after 30 days.

### Safe and simple
- 🔐 **Google sign-in**: no new password to remember. Your email is never shown to anyone.
- 📞 Your mobile number is shown **only to signed-in users** who want to contact you.
- 🗑️ **Delete my account** removes your profile, listings and photos for ever.
- 🛡️ Spam limits on posting, and only you can change your own listings.

---

## 🗣️ Languages

हिन्दी · English · मराठी · ગુજરાતી · ਪੰਜਾਬੀ · বাংলা · தமிழ் · తెలుగు · ಕನ್ನಡ · മലയാളം

*(English and Hindi are complete; the other eight are being translated.)*

---

## 💎 Plans

| | **Free** | **Buyer Premium** | **Seller Premium** |
|---|:---:|:---:|:---:|
| Price | ₹0 | ₹50 / month or ₹500 / year | ₹100 / month or ₹1,000 / year |
| Search any district or tehsil in India | ✅ | ✅ | ✅ |
| All filters and sorting | ✅ | ✅ | ✅ |
| One-tap **whole state / all-India** search | | ✅ | |
| Instant alerts for new listings | | ✅ | |
| Google ads removed | | ✅ | |
| Listing shown in matching crop searches **all over India** with a ⭐ badge | | | ✅ |
| Upload more photos | | | ✅ |

**Mandi Online Assisted** (our team helps you sell to big wholesalers and explore export): *launching soon*, state by state.

*Premium plans arrive in a later version.*

---

## 📱 Screenshots

| Home | Mandi price board | Listing details |
|:---:|:---:|:---:|
| <img src="docs/screenshots/02-home.png" width="220" alt="Home: choose district and crop" /> | <img src="docs/screenshots/03-price-board.png" width="220" alt="Price board with tehsil and crop filters" /> | <img src="docs/screenshots/04-detail.png" width="220" alt="Listing details with Navigate" /> |
| **Pick your district, tap a crop** | **Tehsil and crop filters, sorting** | **Price, quantity, place, Navigate** |

| Search district or tehsil | हिन्दी में | Choose your language |
|:---:|:---:|:---:|
| <img src="docs/screenshots/05-search.png" width="220" alt="Search district or tehsil" /> | <img src="docs/screenshots/06-home-hindi.png" width="220" alt="Home screen in Hindi" /> | <img src="docs/screenshots/01-language.png" width="220" alt="Choose your language" /> |
| **Type a few letters** | **Full Hindi app** | **10 Indian languages** |

*Screenshots from the test build with sample listings.*

---

## 🗺️ Roadmap

| Version | What's new | Status |
|---|---|---|
| v1.000 | Languages, district/tehsil search, home + price board, distance on phone (sample data) | ✅ Released (test) |
| v1.001 | Google sign-in, sell with GPS + photos, My listings, auto-expiry, delete account | 🔨 Built, server setup in progress |
| v1.002 | Call / WhatsApp seller, price and quantity filters, report / block, free alerts | Planned |
| v1.003 | Ads (Google + our own local "Sponsored" ads) | Planned |
| v1.004 | Buyer and Seller Premium, featured listings, state / all-India search | Planned |
| v1.005 | All 10 languages, Assisted waitlist, privacy policy, Play Store closed test | Planned |

---

## 📥 Download (testers)

Test APKs are attached to each [release](../../releases). Install over the previous version; your settings are kept.

---

<details>
<summary><b>For developers</b></summary>

- **App:** Kotlin + Jetpack Compose, minSdk 26, target 36
- **Server:** Supabase (Postgres, Google login, row-level security), see `supabase/schema.sql`
- **Photos:** Cloudflare R2 behind a small Worker, see `worker/photo-worker.js`
- **Builds:** GitHub Actions builds an APK on every push; a `vX.XXX` tag publishes a release
- **Keys:** copy `secrets.properties.example` to `secrets.properties` (never committed); cloud builds read GitHub repository secrets

</details>

<div align="center">

Made in India for Indian farmers 🇮🇳

</div>
