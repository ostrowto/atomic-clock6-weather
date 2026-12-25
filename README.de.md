# Atomic Clock 6 — Wetter-Edition

<p>
  <a href="README.md">🇬🇧 English</a> &nbsp;|&nbsp;
  <strong>🇩🇪 Deutsch</strong> &nbsp;|&nbsp;
  <a href="README.pl.md">🇵🇱 Polski</a>
</p>

**Kontrastreiche, NTP-synchronisierte Android-Tisch- und Nachttischuhr mit Kotlin, Jetpack Compose und Material 3 — erweitert um lokales Live-Wetter, stündliche Vorhersage, intelligente 24-Stunden-Standorterkennung, interaktive Stadtsuche, Mehrsprachen-Kalender (`EN | DE | PL`) inklusive aller 16 deutschen Bundesländer, manuelles Regions-Menü, 6 AMOLED-Farbthemen, synthetisierte Stundenschläge und akkuschonende Eco-Helligkeit.**

![Atomic Clock 6 Wetter — Cyberpunk Cyan Querformat](docs/01-landscape-weather-cyan.png)

---

## ✨ Hauptfunktionen

- **Atomare NTP-Zeitsynchronisation (`NtpTimeProvider`)** — fragt `time.google.com`, `time.cloudflare.com` und `pool.ntp.org` ab, mit HTTPS-`Date`-Header-Fallback, sodass die angezeigte Zeit unabhängig vom Uhrendrift des Geräts exakt bleibt.
- **Eine App mit Mehrsprachen-Kalender (`EN | DE | PL`):**
  - Lokalisierte Wochentage, Monate, Datumsformate, 366/366 tägliche Namenstage (inkl. 29. Februar) sowie feste und bewegliche Osterfeiertage (Meeus/Jones/Butcher-Algorithmus) direkt in `MultiCalendarHelper.kt`.
  - **Deutsch (`DE`) — Alle 16 Bundesländer:** bundeseinheitliche Feiertage plus länderspezifische gesetzliche Feiertage (`Heilige Drei Könige`, `Internationaler Frauentag`, `Ostersonntag` & `Pfingstsonntag`, `Fronleichnam`, `Mariä Himmelfahrt`, `Weltkindertag`, `Reformationstag`, `Allerheiligen`, `Buß- und Bettag`) für `BW`, `BY`, `BE`, `BB`, `HB`, `HH`, `HE`, `MV`, `NI`, `NW`, `RP`, `SL`, `SN`, `ST`, `SH`, `TH` sowie `ALL` (nur bundesweit).
  - **Englisch (`EN`):** wählbare Regionen `INTL`, `US` und `UK` samt täglichen Namenstagen.
  - **Polnisch (`PL`):** vollständige polnische Feiertage und traditionelle Namenstage.
- **Standort-synchronisierter Kalender + manueller Dialog (`CalendarSettingsDialog`):**
  - Im Modus **`AUTO`** folgt der Kalender automatisch Land und Bundesland aus der bestehenden 24-Stunden-GPS/Geocoder/BigDataCloud/`ipwho.is`-Erkennung **sowie** bei manueller Stadtauswahl.
  - Ein Tipp auf das dezente Badge unten links (`◎ AUTO` / `⚙ manuell` + Sprach-/Regionscode; bei gesperrtem Bildschirm deaktiviert) öffnet den Material-3-Dialog zum Umschalten **`AUTO` ↔ manuell**, **`EN | DE | PL`** sowie Bundesland / `INTL` / `US` / `UK` (gespeichert in `SharedPreferences`).
- **Lokales Live-Wetter & Stundenvorhersage (`WeatherManager` + Open-Meteo REST-API, ohne API-Schlüssel):**
  - Zeigt aktuelle Temperatur, gefühlte Temperatur, Tagesminimum/-maximum, Luftfeuchtigkeit, Windgeschwindigkeit, WMO-Wettersymbol/-text sowie fortlaufende stündliche Vorhersage-Chips inklusive Niederschlagswahrscheinlichkeit.
  - Aktualisiert die Wetterdaten automatisch alle **30 Minuten** (`WEATHER_REFRESH_INTERVAL_MS`).
  - Passt sich automatisch zwischen dedizierten **`PortraitWeatherSection`**- und **`LandscapeWeatherSection`**-Layouts an.
- **Intelligente 24-Stunden-Standorterkennung & IP-Fallback:**
  - Prüft den Gerätestandort alle **24 Stunden** (`LOCATION_CHECK_INTERVAL_MS`) über Android `LocationManager` + `Geocoder` / **BigDataCloud** Reverse-Geocoding (inkl. Stadt, Ländercode und Region/Bundesland), mit **`ipwho.is`**-IP-Fallback, wenn keine GPS- oder Standortberechtigung vorhanden ist.
  - Zeigt ein dezentes **`LocationChangeProposal`**-Bestätigungsbanner nur bei Ortswechsel `>= 10 km` oder Stadtwechsel `>= 4 km` an (automatische Bestätigung nach 15 s).
- **Interaktive manuelle Stadtsuche** — durch Tippen auf den Stadtnamen (bei gesperrtem Bildschirm deaktiviert) lässt sich weltweit jede Stadt über die **Open-Meteo Geocoding API** suchen und auswählen.
- **Zwei Anzeigemodi:**
  - **`STANDARD`** — Vollansicht mit Stunden, Minuten, Sekunden, Sekundenbruchteil-Indikator, lokalisiertem Datum, Feiertagen und Namenstagen, rotierender Statusleiste im Querformat und Live-Wetterpanel.
  - **`BLOCK`** — extrem große 50/50-Ansicht für Stunden und Minuten, die **das Wetterpanel ausblendet**, für maximale Lesbarkeit aus der Ferne.
- **6 wählbare AMOLED-Farbthemen:** `NEON GREEN`, `CYBERPUNK CYAN`, `AMBER GOLD`, `STEALTH RED`, `INVERTED GREEN` und `DARK GREY OUTLINE`.
- **4 unsichtbare Touch-Quadranten (Vollbild-Ergonomie):**
  - **Oben links:** Bildschirm sperren / entsperren (verhindert versehentliche Eingaben auf dem Nachttisch und deaktiviert Stadtsuche sowie Regions-Badge).
  - **Oben rechts:** Zum nächsten Farbthema wechseln (gespeichert in `SharedPreferences`).
  - **Unten links:** Zwischen `STANDARD` und `BLOCK` umschalten.
  - **Unten rechts:** Helligkeitsregler anzeigen (blendet sich nach 5 s automatisch aus) oder gedrückt halten für stufenloses Dimmen/Aufhellen (`1%`–`100%`).
- **Synthetisierte Stundenschläge (`ChimePlayer`)** — reine `AudioTrack`-Wellenformsynthese (keine Audiodateien nötig), mit eigenen Signaltönen für Mittag und Mitternacht.
- **Akkuschonende Eco-Helligkeit & Tiefentladeschutz:**
  - Am Ladegerät: verwendet die vom Benutzer gewählte Helligkeit.
  - Im Akkubetrieb: schaltet automatisch auf `28%` tagsüber (`07:00–20:00`) / `12%` nachts um, für geringen LCD-/AMOLED-Stromverbrauch.
  - Hält den Bildschirm dauerhaft aktiv (`FLAG_KEEP_SCREEN_ON`), bis der Akku auf `<= 10%` fällt; danach erscheint ein Warnbanner und der Wake-Lock wird sicher freigegeben.
- **Immersives Edge-to-Edge-UI & Vollsensor-Rotation** — passt sich automatisch zwischen Hoch- und Querformat (`fullSensor`) mit vorübergehend ausgeblendeten Systemleisten an.

---

## 📸 Screenshots (Echtes Android-Gerät, 2412×1084)

### 1. Standardmodus + Live-Wetter — Cyberpunk Cyan
![Cyberpunk Cyan Standardmodus mit Live-Wetter](docs/01-landscape-weather-cyan.png)

### 2. Standardmodus + Live-Wetter — Amber Gold
![Amber Gold Standardmodus mit Live-Wetter](docs/02-landscape-weather-amber.png)

### 3. Standardmodus + Live-Wetter — Stealth Red (Nachtsicht-freundlich)
![Stealth Red Standardmodus mit Live-Wetter](docs/03-landscape-weather-red.png)

### 4. Block-Modus — Stealth Red (Ablenkungsfrei, Wetter ausgeblendet)
![Stealth Red Block-Modus](docs/04-block-mode-red.png)

### 5. Englischer Modus (`EN / US`) — Feiertag, Namenstage & Live-Wetter
![Englisch US Feiertag und Namenstage mit Live-Wetter](docs/05-landscape-weather-en-holiday.png)

### 6. Englischer Modus (`EN / US`) — Vollständiges Datum & Live-Wetter
![Englisch US Vollständiges Datum mit Live-Wetter](docs/05b-landscape-weather-en-date.png)

### 7. Deutscher Modus (`DE / BY`) — Bayern Feiertag, Namenstage & Live-Wetter
![Deutsch Bayern Feiertag und Namenstage mit Live-Wetter](docs/06-landscape-weather-de-holiday.png)

### 8. Deutscher Modus (`DE / BY`) — Vollständiges Datum & Live-Wetter
![Deutsch Bayern Vollständiges Datum mit Live-Wetter](docs/06b-landscape-weather-de-date.png)

### 9. Material-3-Auswahldialog (Sprache & alle 16 Bundesländer)
![Auswahldialog für Sprache und 16 Bundesländer](docs/07-region-dialog-de.png)

---

## 🏗️ Architektur & Technologie-Stack

- **Sprache:** Kotlin `2.2.10`
- **UI-Framework:** Jetpack Compose (`composeBom 2026.02.01`) + Material 3 + Edge-to-Edge
- **Netzwerk & JSON:** `HttpURLConnection` + `org.json.JSONObject` (keine schweren externen HTTP-/JSON-Bibliotheken)
- **Externe APIs (ohne API-Schlüssel):**
  - Wetter & Vorhersage: `api.open-meteo.com/v1/forecast`
  - Stadtsuche: `geocoding-api.open-meteo.com/v1/search`
  - Reverse-Geocoding: Android `Geocoder` + `api.bigdatacloud.net/data/reverse-geocode-client`
  - IP-Fallback: `ipwho.is`
- **Nebenläufigkeit:** Kotlin Coroutines (`Dispatchers.IO` für NTP, Wetter, Geocoding und Klangsynthese)
- **Build-System:** Gradle Kotlin DSL + Version Catalog (`gradle/libs.versions.toml`), AGP `9.5.3`
- **SDK-Ziele:** `minSdk 26` (Android 8.0+) • `targetSdk 36` • `compileSdk 37` • `versionName "6.1"`

```mermaid
flowchart LR
    UI["Jetpack Compose UI<br/>Clock6App (Hoch- / Querformat)"] --> Q["4 Touch-Quadranten<br/>Sperre / Thema / Modus / Helligkeit"]
    NTP["NtpTimeProvider<br/>Google / Cloudflare / Pool NTP<br/>+ HTTPS-Date-Fallback"] --> UI
    WTH["WeatherManager<br/>30m Refresh / 24h Ortsprüfung"] --> UI
    API1["Open-Meteo API<br/>Vorhersage + Geocoding"] <--> WTH
    API2["LocationManager + Geocoder<br/>BigDataCloud / ipwho.is"] <--> WTH
    WTH --> CAL["MultiCalendarHelper<br/>EN / DE (16 Länder) / PL<br/>+ 366 Namenstage"]
    CAL --> UI
    DLG["CalendarSettingsDialog<br/>Auto (GPS/IP/Stadt) / Manuell"] <--> CAL
    SND["ChimePlayer<br/>AudioTrack PCM-Synthesizer"] --> UI
    BAT["BatteryManager & Eco-Logik<br/>28% Tag / 12% Nacht / <=10% Schutz"] --> UI
    PREF["SharedPreferences<br/>Thema / Modus / Stadt / Region"] <--> UI
```

---

## 🔐 Berechtigungen & Datenschutz

| Berechtigung | Zweck |
| :--- | :--- |
| `INTERNET` & `ACCESS_NETWORK_STATE` | NTP-Zeitsynchronisation, Open-Meteo Wetter/Geocoding und Reverse-Geocoding-Fallback |
| `ACCESS_COARSE_LOCATION` & `ACCESS_FINE_LOCATION` | Optionale lokale Stadt- und Regionserkennung (einmal alle 24 h; manuelle Suche und IP-Fallback funktionieren auch ohne) |

Es werden keine API-Schlüssel, keine Analyse-Tools, keine Benutzerkonten und kein Backend-Server benötigt. Alle Einstellungen sowie die zuletzt bestätigte Stadt/Region werden ausschließlich lokal in `SharedPreferences` gespeichert.

---

## 📁 Projektstruktur

```text
atomic-clock6-weather/
├── clock6/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/clock6/
│       │   ├── MainActivity.kt            # UI, Modi, Themen, Quadranten, Wetterpanels, NTP, Gong, Akkuschutz
│       │   ├── WeatherManager.kt          # Open-Meteo-Client, Stundenvorhersage, 24h-Orts-/Regionsprüfung, Stadtsuche
│       │   ├── MultiCalendarHelper.kt     # EN/DE/PL-Feiertage, 16 Bundesländer, 366 Namenstage & Osterformel
│       │   ├── CalendarSettingsDialog.kt  # Badge unten links & Material-3-Auswahldialog
│       │   └── PolishCalendarHelper.kt    # Bisheriger polnischer Helfer als Referenz
│       └── res/                           # Adaptive App-Icons, Theme & Strings
├── docs/                                  # Screenshots vom echten Gerät (2412×1084)
├── gradle/                                # Gradle-Wrapper & libs.versions.toml
├── build.gradle.kts
├── settings.gradle.kts
├── LICENSE                                # MIT
├── README.md                              # Englische Dokumentation
├── README.de.md                           # Deutsche Dokumentation
└── README.pl.md                           # Polnische Dokumentation
```

---

## 📱 Getestete Hardware & Android-Kompatibilitätsmatrix

Getestet auf **5 echten physischen Android-Geräten** von **Android 9 → Android 17** (`API 28` → `API 37`), **3 GB → 8 GB RAM**, **HD+ → FHD+** sowie **Qualcomm / MediaTek / Exynos**-Plattformen (`minSdk 26`):

| Gerät | Modellcode | Android / API | OS-Build / Oberfläche | SoC / ABI | RAM | Display | Getestete Schwerpunkte |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Nothing Phone (2a)** | `A142` (`Pacman`) | **Android 17** (`API 37`) | Nothing OS `C5.0-261203-1127` (Patch `2026-11-01`) | MediaTek `MT6886` (`arm64-v8a`) | ~8 GB (`7.2 GiB`) | `1084×2412` (`420 dpi`) | Referenzgerät, Screenshots & Live-Wetter |
| **Samsung Galaxy S20 FE 5G** | `SM-G781B` (`r8q`) | **Android 13** (`API 33`) | One UI `5.1` (`G781BXXSIHYJ1`, Patch `2025-10-01`) | Snapdragon 865 `SM8250` (`arm64-v8a`) | ~8 GB (`7.4 GiB`) | `1080×2400` (`480 dpi`) | Dauerbetrieb (Always-On) & adaptive Rotation |
| **Samsung Galaxy A21s** | `SM-A217F` (`a21s`) | **Android 12** (`API 31`) | One UI (`A217FXXSCDXE2`, Patch `2024-05-01`) | Samsung `Exynos 850` (`arm64-v8a`) | ~3 GB (`2.6 GiB`) | `720×1600` (`280 dpi`) | Lesbarkeit bei wenig RAM & niedriger DPI |
| **Xiaomi Redmi Note 8T** | `Redmi Note 8T` | **Android 11** (`API 30`) | **MIUI 12.5** (`V125`) | `arm64-v8a` | ~4 GB (`3.55 GiB`) | FHD+-Klasse | Manuelles APK-Sideloading & MIUI-Hintergrundverhalten |
| **ASUS ZenFone Max Pro M1** | `ASUS_X00TD` | **Android 9** (`API 28`) | Stock-nah (`WW_X00TD`) | Snapdragon `SDM636` (`arm64-v8a`) | ~4 GB (`3.66 GiB`) | `1080×2160` (`480 dpi`) | Legacy-API 28 & 3-Tasten-Navigationsleiste |

---

## 📥 APK herunterladen & installieren (ab Android 8.0+)

Ein installationsfertiges Debug-APK ist im neuesten GitHub-Release hinterlegt:

👉 **[`clock6-debug.apk` unter Releases herunterladen](https://github.com/ostrowto/atomic-clock6-weather/releases/latest)**

### Installation auf dem Smartphone (ohne PC)
1. Öffne die [Releases-Seite](https://github.com/ostrowto/atomic-clock6-weather/releases/latest) im Browser deines Smartphones und lade **`clock6-debug.apk`** herunter.
2. Tippe auf die heruntergeladene Datei und erlaube bei Nachfrage **„Unbekannte Apps installieren“** für deinen Browser oder Dateimanager.
3. Bestätige die Installation. Falls **Google Play Protect** eine Warnung anzeigt (üblich bei APKs außerhalb des Play Store), tippe auf **Weitere Details → Trotzdem installieren**.
4. Öffne **Clock6** — erteile optional den Standortzugriff für automatisches Lokalwetter und Kalenderregion, tippe auf den Stadtnamen zur manuellen Suche oder auf das Regions-Badge unten links für Sprache (`EN | DE | PL`) und Bundesland.

### Installation über ADB (optional)
```bash
adb install -r clock6-debug.apk
```

---

## 🚀 Erstellen & Ausführen

### Option 1 — Android Studio
1. Repository klonen und den Hauptordner in **Android Studio** öffnen.
   ```bash
   git clone https://github.com/ostrowto/atomic-clock6-weather.git
   ```
2. Warten, bis Gradle Sync abgeschlossen ist, und die Konfiguration **`clock6`** auf einem beliebigen Gerät ab Android 8.0+ starten.

### Option 2 — Kommandozeile (Gradle Wrapper)
```bash
git clone https://github.com/ostrowto/atomic-clock6-weather.git
cd atomic-clock6-weather
./gradlew :clock6:assembleDebug
# Oder direkt auf einem verbundenen Gerät installieren:
./gradlew :clock6:installDebug
```

> **Hinweis:** Unter Windows `gradlew.bat` anstelle von `./gradlew` verwenden.

---

## 📚 Quellen der Kalenderdaten

Die täglichen deutschen und englischen Namenstagslisten kombinieren freie MIT-lizenzierte Datensätze mit dem integrierten polnischen Kalender und der Osterformel:

- [xnekv03/nameday-api](https://github.com/xnekv03/nameday-api) (MIT)
- [WadohS/hacs-ephemeride](https://github.com/WadohS/hacs-ephemeride) (MIT)

---

## Verwandte Projekte

- [**atomic-clock5**](https://github.com/ostrowto/atomic-clock5) — minimale Edition ohne Wetter-API mit demselben Mehrsprachen- und 16-Bundesländer-Kalender.
- [**lg-tv-clock5**](https://github.com/ostrowto/lg-tv-clock5) — LG webOS OLED-Smart-TV-Edition mit Eco-Stealth-Block-Modus & 16-Bundesländer-Kalender.
- [**stock-clock-one**](https://github.com/ostrowto/stock-clock-one) — Dual-Zeitzonen-Börsenuhr & Live-Aktienmonitor (Top 20 NASDAQ + Warschau GPW).

---

## Lizenz

[MIT](LICENSE) © 2026 ostrowto
