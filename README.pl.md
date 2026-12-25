# Atomic Clock 6 — Edycja Pogodowa

<p>
  <a href="README.md">🇬🇧 English</a> &nbsp;|&nbsp;
  <a href="README.de.md">🇩🇪 Deutsch</a> &nbsp;|&nbsp;
  <strong>🇵🇱 Polski</strong>
</p>

**Wysokokontrastowy, synchronizowany z NTP zegar biurkowy i nocny na Androida napisany w Kotlin, Jetpack Compose i Material 3 — wzbogacony o pogodę na żywo, prognozę godzinową, inteligentne wykrywanie lokalizacji co 24 godziny, wyszukiwarkę miast, wielojęzyczny kalendarz (`EN | DE | PL`) ze wszystkimi 16 niemieckimi landami, okno ręcznego wyboru regionu, 6 motywów AMOLED, syntezowane kuranty oraz tryb Eco zależny od baterii.**

![Atomic Clock 6 Pogoda — Cyberpunk Cyan Poziomo](docs/01-landscape-weather-cyan.png)

---

## ✨ Główne funkcje

- **Atomowa synchronizacja czasu NTP (`NtpTimeProvider`)** — odpytuje `time.google.com`, `time.cloudflare.com` oraz `pool.ntp.org`, a w razie potrzeby korzysta z zapasowego nagłówka `Date` przez HTTPS, dzięki czemu czas pozostaje dokładny niezależnie od rozjazdu zegara systemowego.
- **Jedna aplikacja z wielojęzycznym kalendarzem (`EN | DE | PL`):**
  - Zlokalizowane nazwy dni tygodnia, miesięcy, format daty, 366/366 codziennych imienin (z 29 lutego) oraz święta stałe i ruchome liczone algorytmem Wielkanocy Meeusa/Jonesa/Butchera w `MultiCalendarHelper.kt`.
  - **Niemiecki (`DE`) — wszystkie 16 krajów związkowych (Bundesländer):** święta ogólnokrajowe oraz regionalne (`Heilige Drei Könige`, `Internationaler Frauentag`, `Ostersonntag` i `Pfingstsonntag`, `Fronleichnam`, `Mariä Himmelfahrt`, `Weltkindertag`, `Reformationstag`, `Allerheiligen`, `Buß- und Bettag`) dla `BW`, `BY`, `BE`, `BB`, `HB`, `HH`, `HE`, `MV`, `NI`, `NW`, `RP`, `SL`, `SN`, `ST`, `SH`, `TH` oraz `ALL` (tylko ogólnoniemieckie).
  - **Angielski (`EN`):** wybór zestawu świąt `INTL`, `US` lub `UK` oraz codzienne imieniny.
  - **Polski (`PL`):** pełna baza polskich świąt i tradycyjnych imienin.
- **Kalendarz zsynchronizowany z lokalizacją + okno ręcznej zmiany (`CalendarSettingsDialog`):**
  - W trybie **`AUTO`** kalendarz automatycznie dopasowuje kraj i niemiecki land na podstawie wykrywania lokalizacji co 24 h (GPS/Geocoder/BigDataCloud/`ipwho.is`) **oraz** po ręcznym wyborze miasta w wyszukiwarce.
  - Dotknięcie dyskretnej plakietki w lewym dolnym rogu (`◎ AUTO` / `⚙ ręczny` + kod języka i regionu; zablokowane przy blokadzie ekranu) otwiera okno Material 3 do przełączania **`AUTO` ↔ ręcznie**, **`EN | DE | PL`** oraz landu / `INTL` / `US` / `UK` (zapisywane w `SharedPreferences`).
- **Pogoda na żywo i prognoza godzinowa (`WeatherManager` + Open-Meteo REST API, bez klucza API):**
  - Wyświetla temperaturę bieżącą, odczuwalną, dzienne minimum i maksimum, wilgotność, prędkość wiatru, ikonę oraz opis zjawiska WMO, a także przewijane kafelki prognozy godzinowej z prawdopodobieństwem opadów.
  - Automatycznie odświeża pogodę co **30 minut** (`WEATHER_REFRESH_INTERVAL_MS`).
  - Dopasowuje układ między dedykowanymi sekcjami **`PortraitWeatherSection`** oraz **`LandscapeWeatherSection`**.
- **Inteligentne wykrywanie lokalizacji co 24 h i fallback po IP:**
  - Sprawdza lokalizację urządzenia raz na **24 godziny** (`LOCATION_CHECK_INTERVAL_MS`) przez Android `LocationManager` + `Geocoder` / **BigDataCloud** (zwracając miasto, kod kraju i region/land), z fallbackiem po adresie IP (**`ipwho.is`**), gdy brak uprawnień GPS lub lokalizacji.
  - Wyświetla dyskretny baner potwierdzenia **`LocationChangeProposal`** wyłącznie po przemieszczeniu `>= 10 km` lub zmianie miasta przy odległości `>= 4 km` (automatyczne potwierdzenie po 15 s).
- **Interaktywna ręczna wyszukiwarka miast** — kliknięcie nazwy miasta (zablokowane przy włączonej blokadzie ekranu) pozwala wyszukać i ustawić dowolne miasto na świecie przez **Open-Meteo Geocoding API**.
- **Dwa tryby wyświetlania:**
  - **`STANDARD`** — pełny widok z godzinami, minutami, sekundami, wskaźnikiem części sekundy, zlokalizowaną datą, świętami i imieninami, rotującym paskiem statusu w poziomie oraz panelem pogodowym.
  - **`BLOCK`** — bardzo duży układ 50/50 dla godzin i minut, który **ukrywa panel pogody**, zapewniając maksymalną czytelność z daleka.
- **6 motywów kolorystycznych AMOLED:** `NEON GREEN`, `CYBERPUNK CYAN`, `AMBER GOLD`, `STEALTH RED`, `INVERTED GREEN` oraz `DARK GREY OUTLINE`.
- **4 niewidoczne kwadranty dotykowe (ergonomia pełnoekranowa):**
  - **Lewy górny:** Blokada / odblokowanie ekranu (chroni przed przypadkowym dotknięciem na stoliku nocnym i blokuje wyszukiwarkę miast oraz plakietkę regionu).
  - **Prawy górny:** Przełączenie na kolejny motyw kolorystyczny (zapisywany w `SharedPreferences`).
  - **Lewy dolny:** Przełączenie trybu `STANDARD` ↔ `BLOCK`.
  - **Prawy dolny:** Wyświetlenie suwaka jasności (chowa się po 5 s) lub przytrzymanie w celu płynnego ściemniania / rozjaśniania (`1%`–`100%`).
- **Syntezowane kuranty godzinowe (`ChimePlayer`)** — czysta synteza fali przez `AudioTrack` (bez dodatkowych plików dźwiękowych), z osobnym sygnałem na południe i północ.
- **Tryb Eco i ochrona przed rozładowaniem:**
  - Pod ładowarką: używa jasności ustawionej przez użytkownika.
  - Na baterii: automatycznie przełącza na `28%` w dzień (`07:00–20:00`) / `12%` w nocy dla niższego zużycia energii.
  - Utrzymuje ekran wybudzony (`FLAG_KEEP_SCREEN_ON`) do spadku baterii do `<= 10%`, po czym wyświetla ostrzeżenie i bezpiecznie zwalnia blokadę wygaszania.
- **Pełnoekranowy tryb Edge-to-Edge i obrót `fullSensor`** — automatyczne przełączanie między pionem i poziomem z ukrywaniem pasków systemowych.

---

## 📸 Zrzuty ekranu (prawdziwy telefon Android, 2412×1084)

### 1. Tryb Standard + pogoda na żywo — Cyberpunk Cyan
![Cyberpunk Cyan tryb Standard z pogodą na żywo](docs/01-landscape-weather-cyan.png)

### 2. Tryb Standard + pogoda na żywo — Amber Gold
![Amber Gold tryb Standard z pogodą na żywo](docs/02-landscape-weather-amber.png)

### 3. Tryb Standard + pogoda na żywo — Stealth Red (przyjazny dla wzroku w nocy)
![Stealth Red tryb Standard z pogodą na żywo](docs/03-landscape-weather-red.png)

### 4. Tryb Block — Stealth Red (maksymalna czytelność, bez pogody)
![Stealth Red tryb Block](docs/04-block-mode-red.png)

### 5. Tryb angielski (`EN / US`) — święto, imieniny i pogoda na żywo
![Angielski US święto i imieniny z pogodą na żywo](docs/05-landscape-weather-en-holiday.png)

### 6. Tryb angielski (`EN / US`) — pełna data i pogoda na żywo
![Angielski US pełna data z pogodą na żywo](docs/05b-landscape-weather-en-date.png)

### 7. Tryb niemiecki (`DE / BY`) — Bawaria: święto, imieniny i pogoda na żywo
![Niemiecki Bawaria święto i imieniny z pogodą na żywo](docs/06-landscape-weather-de-holiday.png)

### 8. Tryb niemiecki (`DE / BY`) — pełna data i pogoda na żywo
![Niemiecki Bawaria pełna data z pogodą na żywo](docs/06b-landscape-weather-de-date.png)

### 9. Okno wyboru Material 3 (język i wszystkie 16 landów)
![Okno wyboru języka i 16 landów](docs/07-region-dialog-de.png)

---

## 🏗️ Architektura i technologie

- **Język:** Kotlin `2.2.10`
- **Warstwa UI:** Jetpack Compose (`composeBom 2026.02.01`) + Material 3 + Edge-to-Edge
- **Sieć i JSON:** `HttpURLConnection` + `org.json.JSONObject` (bez ciężkich zewnętrznych bibliotek HTTP/JSON)
- **Zewnętrzne API (bez kluczy API):**
  - Pogoda i prognoza: `api.open-meteo.com/v1/forecast`
  - Wyszukiwarka miast: `geocoding-api.open-meteo.com/v1/search`
  - Geokodowanie odwrotne: Android `Geocoder` + `api.bigdatacloud.net/data/reverse-geocode-client`
  - Fallback po IP: `ipwho.is`
- **Współbieżność:** Kotlin Coroutines (`Dispatchers.IO` dla NTP, pogody, geokodowania i syntezy dźwięku)
- **System budowania:** Gradle Kotlin DSL + Version Catalog (`gradle/libs.versions.toml`), AGP `9.5.3`
- **Wersje SDK:** `minSdk 26` (Android 8.0+) • `targetSdk 36` • `compileSdk 37` • `versionName "6.1"`

```mermaid
flowchart LR
    UI["Interfejs Jetpack Compose<br/>Clock6App (Pion / Poziom)"] --> Q["4 kwadranty dotykowe<br/>Blokada / Motyw / Tryb / Jasność"]
    NTP["NtpTimeProvider<br/>Google / Cloudflare / Pool NTP<br/>+ fallback HTTPS Date"] --> UI
    WTH["WeatherManager<br/>Odświeżanie 30 min / Lokalizacja 24 h"] --> UI
    API1["Open-Meteo API<br/>Prognoza + Geokodowanie"] <--> WTH
    API2["LocationManager + Geocoder<br/>BigDataCloud / ipwho.is"] <--> WTH
    WTH --> CAL["MultiCalendarHelper<br/>EN / DE (16 landów) / PL<br/>+ 366 imienin"]
    CAL --> UI
    DLG["CalendarSettingsDialog<br/>Auto (GPS/IP/Miasto) / Ręczny"] <--> CAL
    SND["ChimePlayer<br/>Syntezator PCM AudioTrack"] --> UI
    BAT["BatteryManager i logika Eco<br/>28% dzień / 12% noc / ochrona <=10%"] --> UI
    PREF["SharedPreferences<br/>Motyw / Tryb / Miasto / Region"] <--> UI
```

---

## 🔐 Uprawnienia i prywatność

| Uprawnienie | Zastosowanie |
| :--- | :--- |
| `INTERNET` i `ACCESS_NETWORK_STATE` | Synchronizacja NTP, pobieranie pogody i wyszukiwanie miast (Open-Meteo) oraz geokodowanie odwrotne |
| `ACCESS_COARSE_LOCATION` i `ACCESS_FINE_LOCATION` | Opcjonalne automatyczne wykrywanie miasta i regionu (raz na 24 h; ręczna wyszukiwarka i fallback po IP działają bez nich) |

Aplikacja nie wymaga kluczy API, analityki, kont użytkowników ani własnego backendu. Wszystkie ustawienia oraz ostatnio potwierdzone miasto/region są zapisywane wyłącznie lokalnie w `SharedPreferences`.

---

## 📁 Struktura projektu

```text
atomic-clock6-weather/
├── clock6/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/clock6/
│       │   ├── MainActivity.kt            # UI, tryby, motywy, kwadranty, panele pogody, NTP, kurant, ochrona baterii
│       │   ├── WeatherManager.kt          # Klient Open-Meteo, prognoza godzinowa, lokalizacja/region 24 h, wyszukiwarka
│       │   ├── MultiCalendarHelper.kt     # Święta EN/DE/PL, 16 landów, 366 imienin i algorytm Wielkanocy
│       │   ├── CalendarSettingsDialog.kt  # Plakietka w lewym dolnym rogu i okno wyboru Material 3
│       │   └── PolishCalendarHelper.kt    # Dotychczasowy moduł polski (referencja)
│       └── res/                           # Adaptacyjne ikony, motyw i teksty
├── docs/                                  # Zrzuty ekranu z prawdziwego telefonu (2412×1084)
├── gradle/                                # Gradle Wrapper i libs.versions.toml
├── build.gradle.kts
├── settings.gradle.kts
├── LICENSE                                # MIT
├── README.md                              # Dokumentacja po angielsku
├── README.de.md                           # Dokumentacja po niemiecku
└── README.pl.md                           # Dokumentacja po polsku
```

---

## 📱 Testowany sprzęt i kompatybilność z Androidem

Przetestowane na **5 fizycznych telefonach z Androidem** w zakresie **Android 9 → Android 17** (`API 28` → `API 37`), **3 GB → 8 GB RAM**, **HD+ → FHD+** oraz na układach **Qualcomm / MediaTek / Exynos** (`minSdk 26`):

| Urządzenie | Kod modelu | Android / API | Wersja systemu / nakładka | SoC / ABI | RAM | Ekran | Zweryfikowane obszary |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Nothing Phone (2a)** | `A142` (`Pacman`) | **Android 17** (`API 37`) | Nothing OS `C5.0-261203-1127` (łatki `2026-11-01`) | MediaTek `MT6886` (`arm64-v8a`) | ~8 GB (`7.2 GiB`) | `1084×2412` (`420 dpi`) | Urządzenie referencyjne, zrzuty ekranu i pogoda na żywo |
| **Samsung Galaxy S20 FE 5G** | `SM-G781B` (`r8q`) | **Android 13** (`API 33`) | One UI `5.1` (`G781BXXSIHYJ1`, łatki `2025-10-01`) | Snapdragon 865 `SM8250` (`arm64-v8a`) | ~8 GB (`7.4 GiB`) | `1080×2400` (`480 dpi`) | Ciągły tryb podglądu i adaptacyjny obrót |
| **Samsung Galaxy A21s** | `SM-A217F` (`a21s`) | **Android 12** (`API 31`) | One UI (`A217FXXSCDXE2`, łatki `2024-05-01`) | Samsung `Exynos 850` (`arm64-v8a`) | ~3 GB (`2.6 GiB`) | `720×1600` (`280 dpi`) | Test czytelności przy mniejszym RAM i niższym DPI |
| **Xiaomi Redmi Note 8T** | `Redmi Note 8T` | **Android 11** (`API 30`) | **MIUI 12.5** (`V125`) | `arm64-v8a` | ~4 GB (`3.55 GiB`) | klasa FHD+ | Ręczna instalacja APK i działanie w tle pod MIUI |
| **ASUS ZenFone Max Pro M1** | `ASUS_X00TD` | **Android 9** (`API 28`) | Czysty Android (`WW_X00TD`) | Snapdragon `SDM636` (`arm64-v8a`) | ~4 GB (`3.66 GiB`) | `1080×2160` (`480 dpi`) | Starsze API 28 i pasek nawigacji 3-przyciskowej |

---

## 📥 Pobranie i instalacja APK (Android 8.0+)

Gotowy plik APK (wersja `debug`) jest dołączony do najnowszego wydania na GitHubie:

👉 **[Pobierz `clock6-debug.apk` z zakładki Releases](https://github.com/ostrowto/atomic-clock6-weather/releases/latest)**

### Instalacja na telefonie (bez komputera)
1. Otwórz [stronę Releases](https://github.com/ostrowto/atomic-clock6-weather/releases/latest) w przeglądarce na telefonie i pobierz **`clock6-debug.apk`**.
2. Stuknij pobrany plik i zezwól na **„Instalowanie nieznanych aplikacji”** dla przeglądarki lub menedżera plików.
3. Potwierdź instalację. Jeśli **Google Play Protect** wyświetli ostrzeżenie (standard dla plików APK spoza Sklepu Play), wybierz **Więcej szczegółów → Zainstaluj mimo to**.
4. Otwórz **Clock6** — opcjonalnie zezwól na lokalizację dla automatycznej pogody i regionu kalendarza, stuknij nazwę miasta, aby wyszukać je ręcznie, lub kliknij plakietkę regionu w lewym dolnym rogu, aby zmienić język (`EN | DE | PL`) i land.

### Instalacja przez ADB (opcjonalnie)
```bash
adb install -r clock6-debug.apk
```

---

## 🚀 Budowanie i uruchomienie

### Opcja 1 — Android Studio
1. Sklonuj repozytorium i otwórz główny katalog w **Android Studio**.
   ```bash
   git clone https://github.com/ostrowto/atomic-clock6-weather.git
   ```
2. Poczekaj na zakończenie Gradle Sync i uruchom konfigurację **`clock6`** na dowolnym telefonie lub tablecie z Androidem 8.0+.

### Opcja 2 — Wiersz poleceń (Gradle Wrapper)
```bash
git clone https://github.com/ostrowto/atomic-clock6-weather.git
cd atomic-clock6-weather
./gradlew :clock6:assembleDebug
# Lub bezpośrednia instalacja na podłączonym urządzeniu:
./gradlew :clock6:installDebug
```

> **Uwaga:** W systemie Windows użyj `gradlew.bat` zamiast `./gradlew`.

---

## 📚 Źródła danych kalendarza

Listy codziennych imienin angielskich i niemieckich łączą otwarte zbiory na licencji MIT z wbudowanym polskim kalendarzem i algorytmem Wielkanocy:

- [xnekv03/nameday-api](https://github.com/xnekv03/nameday-api) (MIT)
- [WadohS/hacs-ephemeride](https://github.com/WadohS/hacs-ephemeride) (MIT)

---

## Powiązane projekty

- [**atomic-clock5**](https://github.com/ostrowto/atomic-clock5) — minimalna wersja bez API pogodowego z tym samym kalendarzem wielojęzycznym i 16 landami.
- [**lg-tv-clock5**](https://github.com/ostrowto/lg-tv-clock5) — wersja na telewizory LG webOS OLED z trybem Eco Stealth i kalendarzem 16 landów.
- [**stock-clock-one**](https://github.com/ostrowto/stock-clock-one) — podwójny zegar giełdowy i monitor notowań (Top 20 NASDAQ + GPW Warszawa).

---

## Licencja

[MIT](LICENSE) © 2026 ostrowto
