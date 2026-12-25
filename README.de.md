# Atomic Clock 6 — Wetter-Edition

<p>
  <a href="README.md">🇬🇧 English</a> &nbsp;|&nbsp;
  <strong>🇩🇪 Deutsch</strong> &nbsp;|&nbsp;
  <a href="README.pl.md">🇵🇱 Polski</a>
</p>

**Kontrastreiche, NTP-synchronisierte Android-Tisch- und Nachttischuhr mit Kotlin, Jetpack Compose und Material 3 — erweitert um lokales Live-Wetter, stündliche Vorhersage, intelligente 24-Stunden-Standorterkennung, interaktive Stadtsuche, 6 AMOLED-Farbthemen, synthetisierte Stundenschläge und akkuschonende Eco-Helligkeit.**

![Atomic Clock 6 Wetter — Cyberpunk Cyan Querformat](docs/01-landscape-weather-cyan.png)

---

## ✨ Hauptfunktionen

- **Atomare NTP-Zeitsynchronisation (`NtpTimeProvider`)** — fragt `time.google.com`, `time.cloudflare.com` und `pool.ntp.org` ab, mit HTTPS-`Date`-Header-Fallback, sodass die angezeigte Zeit unabhängig vom Uhrendrift des Geräts exakt bleibt.
- **Lokales Live-Wetter & Stundenvorhersage (`WeatherManager` + Open-Meteo REST-API, ohne API-Schlüssel):**
  - Zeigt aktuelle Temperatur, gefühlte Temperatur, Tagesminimum/-maximum, Luftfeuchtigkeit, Windgeschwindigkeit, WMO-Wettersymbol/-text sowie fortlaufende stündliche Vorhersage-Chips inklusive Niederschlagswahrscheinlichkeit.
  - Aktualisiert die Wetterdaten automatisch alle **30 Minuten** (`WEATHER_REFRESH_INTERVAL_MS`).
  - Passt sich automatisch zwischen dedizierten **`PortraitWeatherSection`**- und **`LandscapeWeatherSection`**-Layouts an.
- **Intelligente 24-Stunden-Standorterkennung & IP-Fallback:**
  - Prüft den Gerätestandort alle **24 Stunden** (`LOCATION_CHECK_INTERVAL_MS`) über Android `LocationManager` + `Geocoder` / **BigDataCloud** Reverse-Geocoding, mit **`ipwho.is`**-IP-Fallback, wenn keine GPS- oder Standortberechtigung vorhanden ist.
  - Zeigt ein dezentes **`LocationChangeProposal`**-Bestätigungsbanner nur bei Ortswechsel `>= 10 km` oder Stadtwechsel `>= 4 km` an (automatische Bestätigung nach 15 s).
- **Interaktive manuelle Stadtsuche** — durch Tippen auf den Stadtnamen (bei gesperrtem Bildschirm deaktiviert) lässt sich weltweit jede Stadt über die **Open-Meteo Geocoding API** suchen und auswählen.
- **Zwei Anzeigemodi:**
  - **`STANDARD`** — Vollansicht mit Stunden, Minuten, Sekunden, Sekundenbruchteil-Indikator, Datum, polnischen Feiertagen und Namenstagen (Osterberechnung nach Meeus/Jones/Butcher), rotierender Statusleiste im Querformat und Live-Wetterpanel.
  - **`BLOCK`** — extrem große 50/50-Ansicht für Stunden und Minuten, die **das Wetterpanel ausblendet**, für maximale Lesbarkeit aus der Ferne.
- **6 wählbare AMOLED-Farbthemen:** `NEON GREEN`, `CYBERPUNK CYAN`, `AMBER GOLD`, `STEALTH RED`, `INVERTED GREEN` und `DARK GREY OUTLINE`.
- **4 unsichtbare Touch-Quadranten (Vollbild-Ergonomie):**
  - **Oben links:** Bildschirm sperren / entsperren (verhindert versehentliche Eingaben auf dem Nachttisch und deaktiviert die Stadtsuche).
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
- **SDK-Ziele:** `minSdk 26` (Android 8.0+) • `targetSdk 36` • `compileSdk 37` • `versionName "6.0"`

```mermaid
flowchart LR
    UI["Jetpack Compose UI<br/>Clock6App (Hoch- / Querformat)"] --> Q["4 Touch-Quadranten<br/>Sperre / Thema / Modus / Helligkeit"]
    NTP["NtpTimeProvider<br/>Google / Cloudflare / Pool NTP<br/>+ HTTPS-Date-Fallback"] --> UI
    WTH["WeatherManager<br/>30m Refresh / 24h Ortsprüfung"] --> UI
    API1["Open-Meteo API<br/>Vorhersage + Geocoding"] <--> WTH
    API2["LocationManager + Geocoder<br/>BigDataCloud / ipwho.is"] <--> WTH
    CAL["PolishCalendarHelper<br/>Feste & bewegliche Feiertage<br/>+ Tägliche Namenstage"] --> UI
    SND["ChimePlayer<br/>AudioTrack PCM-Synthesizer"] --> UI
    BAT["BatteryManager & Eco-Logik<br/>28% Tag / 12% Nacht / <=10% Schutz"] --> UI
    PREF["SharedPreferences<br/>Thema / Modus / Stadt / Helligkeit"] <--> UI
```

---

## 🔐 Berechtigungen & Datenschutz

| Berechtigung | Zweck |
| :--- | :--- |
| `INTERNET` & `ACCESS_NETWORK_STATE` | NTP-Zeitsynchronisation, Open-Meteo Wetter/Geocoding und Reverse-Geocoding-Fallback |
| `ACCESS_COARSE_LOCATION` & `ACCESS_FINE_LOCATION` | Optionale lokale Stadterkennung (einmal alle 24 h; manuelle Suche und IP-Fallback funktionieren auch ohne) |

Es werden keine API-Schlüssel, keine Analyse-Tools, keine Benutzerkonten und kein Backend-Server benötigt. Alle Einstellungen und die zuletzt bestätigte Stadt werden ausschließlich lokal in `SharedPreferences` gespeichert.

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
│       │   ├── WeatherManager.kt          # Open-Meteo-Client, Stundenvorhersage, 24h-Ortsprüfung, Stadtsuche
│       │   └── PolishCalendarHelper.kt    # Osterformel, feste/bewegliche Feiertage, tägliche Namenstage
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

## 📥 APK herunterladen & installieren (ab Android 8.0+)

Ein installationsfertiges Debug-APK ist im neuesten GitHub-Release hinterlegt:

👉 **[`clock6-debug.apk` unter Releases herunterladen](https://github.com/ostrowto/atomic-clock6-weather/releases/latest)**

### Installation auf dem Smartphone (ohne PC)
1. Öffne die [Releases-Seite](https://github.com/ostrowto/atomic-clock6-weather/releases/latest) im Browser deines Smartphones und lade **`clock6-debug.apk`** herunter.
2. Tippe auf die heruntergeladene Datei und erlaube bei Nachfrage **„Unbekannte Apps installieren“** für deinen Browser oder Dateimanager.
3. Bestätige die Installation. Falls **Google Play Protect** eine Warnung anzeigt (üblich bei APKs außerhalb des Play Store), tippe auf **Weitere Details → Trotzdem installieren**.
4. Öffne **Clock6** — erteile optional den Standortzugriff für automatisches Lokalwetter oder tippe auf den Stadtnamen zur manuellen Suche.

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

## Verwandte Projekte

- [**atomic-clock5**](https://github.com/ostrowto/atomic-clock5) — minimale Edition ohne Wetter-API für Offline-Nachttisch- oder Wanddisplays.
- [**stock-clock-one**](https://github.com/ostrowto/stock-clock-one) — Dual-Zeitzonen-Börsenuhr & Live-Aktienmonitor (Top 20 NASDAQ + Warschau GPW).

---

## Lizenz

[MIT](LICENSE) © 2026 ostrowto
