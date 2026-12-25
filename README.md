# Atomic Clock 6 — Weather Edition

<p>
  <strong>🇬🇧 English</strong> &nbsp;|&nbsp;
  <a href="README.de.md">🇩🇪 Deutsch</a> &nbsp;|&nbsp;
  <a href="README.pl.md">🇵🇱 Polski</a>
</p>

**High-contrast, NTP-synchronized Android desk & bedside clock built with Kotlin, Jetpack Compose, and Material 3 — featuring live local weather, rolling hourly forecasts, smart 24-hour location detection, interactive city search, a single-app multi-language calendar (`EN | DE | PL`) with all 16 German Bundesländer, manual region override dialog, 6 AMOLED themes, synthesized chimes, and battery-aware Eco brightness.**

![Atomic Clock 6 Weather — Cyberpunk Cyan Landscape](docs/01-landscape-weather-cyan.png)

---

## ✨ Key Features

- **Atomic NTP Time Sync (`NtpTimeProvider`)** — queries `time.google.com`, `time.cloudflare.com`, and `pool.ntp.org` with an HTTPS `Date`-header fallback so displayed time stays accurate independently of device clock drift.
- **Single-App Multi-Language Calendar (`EN | DE | PL`):**
  - Localized weekday, month, date format, 366/366 daily name days (including Feb 29), and fixed + Easter-based movable holidays (Meeus/Jones/Butcher algorithm) built into `MultiCalendarHelper.kt`.
  - **German (`DE`) — All 16 Bundesländer:** nationwide holidays plus state-specific statutory holidays (`Heilige Drei Könige`, `Internationaler Frauentag`, `Ostersonntag` & `Pfingstsonntag`, `Fronleichnam`, `Mariä Himmelfahrt`, `Weltkindertag`, `Reformationstag`, `Allerheiligen`, `Buß- und Bettag`) for `BW`, `BY`, `BE`, `BB`, `HB`, `HH`, `HE`, `MV`, `NI`, `NW`, `RP`, `SL`, `SN`, `ST`, `SH`, `TH`, and `ALL` (nationwide only).
  - **English (`EN`):** selectable `INTL`, `US`, and `UK` holiday sets plus daily name days.
  - **Polish (`PL`):** full Polish holidays and traditional daily name days.
- **Location-Synced Calendar + Manual Override Dialog (`CalendarSettingsDialog`):**
  - When **`AUTO`** is enabled, the calendar automatically tracks your country and German Bundesland from the existing 24-hour GPS/Geocoder/BigDataCloud/`ipwho.is` detection **and** whenever you pick a new city via manual search.
  - Tap the discrete bottom-left badge (`◎ AUTO` / `⚙ manual` + language/region code; disabled while screen is locked) to open the Material 3 dialog and toggle **`AUTO` ↔ manual**, switch **`EN | DE | PL`**, or choose any German Bundesland / `INTL` / `US` / `UK` region (persisted in `SharedPreferences`).
- **Live Local Weather & Hourly Forecast (`WeatherManager` + Open-Meteo REST API, no API key):**
  - Displays current temperature, apparent ("feels like") temperature, daily min/max, humidity, wind speed, WMO weather condition icon/label, and rolling hourly forecast chips with precipitation probability.
  - Refreshes weather automatically every **30 minutes** (`WEATHER_REFRESH_INTERVAL_MS`).
  - Automatically adapts between dedicated **`PortraitWeatherSection`** and **`LandscapeWeatherSection`** layouts.
- **Smart 24-Hour Location Detection & IP Fallback:**
  - Checks device location once every **24 hours** (`LOCATION_CHECK_INTERVAL_MS`) via Android `LocationManager` + `Geocoder` / **BigDataCloud** reverse geocoding (returning city, country code, and administrative region/state), with **`ipwho.is`** IP geolocation fallback when GPS/location permission is unavailable.
  - Shows a discrete **`LocationChangeProposal`** confirmation banner only when moved `>= 10 km` or when the city changes `>= 4 km` (auto-confirms after 15 s).
- **Interactive Manual City Search** — tap the city name (disabled while screen is locked) to search and select any city worldwide via the **Open-Meteo Geocoding API**.
- **Two Display Modes:**
  - **`STANDARD`** — full view with hours, minutes, seconds, sub-second indicator, localized date, holidays/name days, rotating landscape status strip, and live weather panel.
  - **`BLOCK`** — ultra-bold 50/50 hours & minutes view that **hides the weather panel** for maximum across-the-room legibility.
- **6 Selectable AMOLED Color Themes:** `NEON GREEN`, `CYBERPUNK CYAN`, `AMBER GOLD`, `STEALTH RED`, `INVERTED GREEN`, and `DARK GREY OUTLINE`.
- **4 Invisible Touch Quadrants (Full-Screen Ergonomics):**
  - **Top-Left:** Lock / Unlock screen (prevents accidental taps on bedside tables and disables city search & region badge).
  - **Top-Right:** Cycle to the next color theme (persisted in `SharedPreferences`).
  - **Bottom-Left:** Toggle `STANDARD` ↔ `BLOCK` mode.
  - **Bottom-Right:** Show brightness slider (auto-hides after 5 s) or hold to dim/brighten smoothly (`1%`–`100%`).
- **Synthesized Hourly Chimes (`ChimePlayer`)** — pure `AudioTrack` waveform synthesis (no audio assets required), with distinct chime cues for noon and midnight.
- **Battery-Aware Eco Brightness & Safe Discharge Protection:**
  - On charger: uses the user's selected brightness.
  - On battery: switches automatically to `28%` daytime (`07:00–20:00`) / `12%` nighttime for low LCD/AMOLED power draw.
  - Keeps the screen awake continuously (`FLAG_KEEP_SCREEN_ON`) until battery drops to `<= 10%`, displaying a warning banner and releasing wake lock safely.
- **Immersive Edge-to-Edge UI & Full-Sensor Rotation** — automatically adapts between portrait and landscape (`fullSensor`) with transient hidden system bars.

---

## 📸 Screenshots (Real Android Device, 2412×1084)

### 1. Standard Mode + Live Weather — Cyberpunk Cyan
![Cyberpunk Cyan Standard Mode with Live Weather](docs/01-landscape-weather-cyan.png)

### 2. Standard Mode + Live Weather — Amber Gold
![Amber Gold Standard Mode with Live Weather](docs/02-landscape-weather-amber.png)

### 3. Standard Mode + Live Weather — Stealth Red (Night Vision Friendly)
![Stealth Red Standard Mode with Live Weather](docs/03-landscape-weather-red.png)

### 4. Block Mode — Stealth Red (Distraction-Free, Weather Hidden)
![Stealth Red Block Mode](docs/04-block-mode-red.png)

### 5. English Mode (`EN / US`) — Holiday & Name Days + Live Weather
![English US Holiday and Name Days with Live Weather](docs/05-landscape-weather-en-holiday.png)

### 6. English Mode (`EN / US`) — Full Localized Date + Live Weather
![English US Full Date with Live Weather](docs/05b-landscape-weather-en-date.png)

### 7. German Mode (`DE / BY`) — Bavaria Holiday & Name Days + Live Weather
![German Bavaria Holiday and Name Days with Live Weather](docs/06-landscape-weather-de-holiday.png)

### 8. German Mode (`DE / BY`) — Full Localized Date + Live Weather
![German Bavaria Full Date with Live Weather](docs/06b-landscape-weather-de-date.png)

### 9. Material 3 Language & Region Picker (All 16 German States)
![Language and 16 German States Dialog](docs/07-region-dialog-de.png)

---

## 🏗️ Architecture & Tech Stack

- **Language:** Kotlin `2.2.10`
- **UI Framework:** Jetpack Compose (`composeBom 2026.02.01`) + Material 3 + Edge-to-Edge
- **Networking & JSON:** `HttpURLConnection` + `org.json.JSONObject` (zero heavy third-party HTTP/JSON dependencies)
- **External APIs (Keyless):**
  - Weather & forecast: `api.open-meteo.com/v1/forecast`
  - City search: `geocoding-api.open-meteo.com/v1/search`
  - Reverse geocoding: Android `Geocoder` + `api.bigdatacloud.net/data/reverse-geocode-client`
  - IP fallback: `ipwho.is`
- **Concurrency:** Kotlin Coroutines (`Dispatchers.IO` for NTP, weather, geocoding, and chime synthesis)
- **Build System:** Gradle Kotlin DSL + Version Catalog (`gradle/libs.versions.toml`), AGP `9.5.3`
- **SDK Targets:** `minSdk 26` (Android 8.0+) • `targetSdk 36` • `compileSdk 37` • `versionName "6.1"`

```mermaid
flowchart LR
    UI["Jetpack Compose UI<br/>Clock6App (Portrait / Landscape)"] --> Q["4 Touch Quadrants<br/>Lock / Theme / Mode / Brightness"]
    NTP["NtpTimeProvider<br/>Google / Cloudflare / Pool NTP<br/>+ HTTPS Date Fallback"] --> UI
    WTH["WeatherManager<br/>30m Refresh / 24h Loc Check"] --> UI
    API1["Open-Meteo API<br/>Forecast + Geocoding"] <--> WTH
    API2["LocationManager + Geocoder<br/>BigDataCloud / ipwho.is"] <--> WTH
    WTH --> CAL["MultiCalendarHelper<br/>EN / DE (16 States) / PL<br/>+ 366 Daily Name Days"]
    CAL --> UI
    DLG["CalendarSettingsDialog<br/>Auto (GPS/IP/City) / Manual"] <--> CAL
    SND["ChimePlayer<br/>AudioTrack PCM Synthesizer"] --> UI
    BAT["BatteryManager & Eco Logic<br/>28% Day / 12% Night / <=10% Guard"] --> UI
    PREF["SharedPreferences<br/>Theme / Mode / City / Region"] <--> UI
```

---

## 🔐 Permissions & Privacy

| Permission | Purpose |
| :--- | :--- |
| `INTERNET` & `ACCESS_NETWORK_STATE` | NTP time sync, Open-Meteo weather/geocoding, and reverse-geocoding fallback |
| `ACCESS_COARSE_LOCATION` & `ACCESS_FINE_LOCATION` | Optional local city & region detection (checked once per 24 h; manual search or IP fallback works without it) |

No API keys, no analytics, no accounts, and no server backend are required. All preferences and the last confirmed city/region are stored locally on the device in `SharedPreferences`.

---

## 📁 Project Structure

```text
atomic-clock6-weather/
├── clock6/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/clock6/
│       │   ├── MainActivity.kt            # UI, modes, themes, quadrants, weather panels, NTP, chime, battery guard
│       │   ├── WeatherManager.kt          # Open-Meteo client, hourly forecast, 24h location/region check, city search
│       │   ├── MultiCalendarHelper.kt     # EN/DE/PL holidays, 16 German Bundesländer, 366 name days & Easter algo
│       │   ├── CalendarSettingsDialog.kt  # Bottom-left region pill & Material 3 Language/Region picker
│       │   └── PolishCalendarHelper.kt    # Legacy Polish helper kept for reference
│       └── res/                           # Adaptive launcher icons, theme & strings
├── docs/                                  # Real-device screenshots (2412×1084)
├── gradle/                                # Gradle wrapper & libs.versions.toml
├── build.gradle.kts
├── settings.gradle.kts
├── LICENSE                                # MIT
├── README.md                              # English documentation
├── README.de.md                           # German documentation
└── README.pl.md                           # Polish documentation
```

---

## 📱 Tested Hardware & Android Compatibility Matrix

Tested across **5 real physical Android devices** spanning **Android 9 → Android 17** (`API 28` → `API 37`), **3 GB → 8 GB RAM**, **HD+ → FHD+**, and **Qualcomm / MediaTek / Exynos** chipsets (`minSdk 26`):

| Device | Model Code | Android / API | OS Build / Skin | SoC / ABI | RAM | Display | Verified Highlights |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Nothing Phone (2a)** | `A142` (`Pacman`) | **Android 17** (`API 37`) | Nothing OS `C5.0-261203-1127` (Patch `2026-11-01`) | MediaTek `MT6886` (`arm64-v8a`) | ~8 GB (`7.2 GiB`) | `1084×2412` (`420 dpi`) | Primary reference, real-device screenshots & live weather |
| **Samsung Galaxy S20 FE 5G** | `SM-G781B` (`r8q`) | **Android 13** (`API 33`) | One UI `5.1` (`G781BXXSIHYJ1`, Patch `2025-10-01`) | Snapdragon 865 `SM8250` (`arm64-v8a`) | ~8 GB (`7.4 GiB`) | `1080×2400` (`480 dpi`) | Continuous always-on display & adaptive rotation |
| **Samsung Galaxy A21s** | `SM-A217F` (`a21s`) | **Android 12** (`API 31`) | One UI (`A217FXXSCDXE2`, Patch `2024-05-01`) | Samsung `Exynos 850` (`arm64-v8a`) | ~3 GB (`2.6 GiB`) | `720×1600` (`280 dpi`) | Low-RAM & low-DPI readability check |
| **Xiaomi Redmi Note 8T** | `Redmi Note 8T` | **Android 11** (`API 30`) | **MIUI 12.5** (`V125`) | `arm64-v8a` | ~4 GB (`3.55 GiB`) | FHD+ class | Manual APK sideloading & MIUI background behavior |
| **ASUS ZenFone Max Pro M1** | `ASUS_X00TD` | **Android 9** (`API 28`) | Stock-like (`WW_X00TD`) | Snapdragon `SDM636` (`arm64-v8a`) | ~4 GB (`3.66 GiB`) | `1080×2160` (`480 dpi`) | Legacy API 28 & 3-button nav bar compatibility |

---

## 📥 Download APK & Install (Android 8.0+)

A ready-to-install debug APK is attached to the latest GitHub Release:

👉 **[Download `clock6-debug.apk` from Releases](https://github.com/ostrowto/atomic-clock6-weather/releases/latest)**

### Install on a Phone (No Computer Required)
1. Open the [Releases page](https://github.com/ostrowto/atomic-clock6-weather/releases/latest) in your phone browser and download **`clock6-debug.apk`**.
2. Tap the downloaded file and allow **"Install unknown apps"** for your browser or file manager when prompted by Android.
3. Confirm installation. If **Google Play Protect** shows a warning (standard for APKs distributed outside Google Play), tap **More details → Install anyway**.
4. Open **Clock6** — grant optional location access for automatic local weather & calendar region, tap the city name to pick a city manually, or tap the bottom-left region pill to override language (`EN | DE | PL`) and German Bundesland / region.

### Install via ADB (Optional)
```bash
adb install -r clock6-debug.apk
```

---

## 🚀 Build & Run

### Option 1 — Android Studio
1. Clone the repository and open the root folder in **Android Studio**.
   ```bash
   git clone https://github.com/ostrowto/atomic-clock6-weather.git
   ```
2. Wait for Gradle Sync to finish and run the **`clock6`** configuration on any Android 8.0+ phone or tablet.

### Option 2 — Command Line (Gradle Wrapper)
```bash
git clone https://github.com/ostrowto/atomic-clock6-weather.git
cd atomic-clock6-weather
./gradlew :clock6:assembleDebug
# Or install directly onto a connected device:
./gradlew :clock6:installDebug
```

> **Note:** On Windows, use `gradlew.bat` instead of `./gradlew`.

---

## 📚 Calendar Data Attribution

Daily English and German name-day lists combine open MIT-licensed datasets with the built-in Polish calendar and Easter rule engine:

- [xnekv03/nameday-api](https://github.com/xnekv03/nameday-api) (MIT)
- [WadohS/hacs-ephemeride](https://github.com/WadohS/hacs-ephemeride) (MIT)

---

## Related Projects

- [**atomic-clock5**](https://github.com/ostrowto/atomic-clock5) — minimal edition without weather APIs, featuring the same multi-language 16-Bundesland calendar.
- [**lg-tv-clock5**](https://github.com/ostrowto/lg-tv-clock5) — LG webOS OLED Smart TV edition with Eco Stealth Block Mode & 16-Bundesland calendar.
- [**stock-clock-one**](https://github.com/ostrowto/stock-clock-one) — dual-timezone market clock & live stock monitor (Top 20 NASDAQ + Warsaw GPW).

---

## License

[MIT](LICENSE) © 2026 ostrowto
