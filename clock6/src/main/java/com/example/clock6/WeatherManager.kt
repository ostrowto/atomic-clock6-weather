package com.example.clock6

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class HourlyWeatherPoint(
    val timeLabel: String,
    val hourOfDay: Int,
    val tempC: Double,
    val weatherCode: Int,
    val precipProb: Int,
    val isDay: Boolean
)

data class WeatherState(
    val cityName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val currentTempC: Double? = null,
    val apparentTempC: Double? = null,
    val tempMinC: Double? = null,
    val tempMaxC: Double? = null,
    val windKmh: Double? = null,
    val humidityPct: Int? = null,
    val weatherCode: Int = 0,
    val isDay: Boolean = true,
    val hourly: List<HourlyWeatherPoint> = emptyList(),
    val updatedAtMs: Long = 0L,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isManual: Boolean = false
)

data class SavedLocation(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val isManual: Boolean,
    val lastCheckMs: Long
)

data class DetectedLocationResult(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val sourceLabel: String,
    val isIpFallback: Boolean = false,
    val countryCode: String? = null,
    val regionName: String? = null,
    val regionCode: String? = null
)

data class LocationChangeProposal(
    val oldCity: String,
    val newCity: String,
    val newLat: Double,
    val newLon: Double,
    val distanceKm: Double
)

data class CitySearchResult(
    val id: Long,
    val name: String,
    val admin1: String?,
    val country: String?,
    val countryCode: String? = null,
    val latitude: Double,
    val longitude: Double
) {
    fun displayLabel(): String {
        return buildString {
            append(name)
            if (!admin1.isNullOrBlank() && !admin1.equals(name, ignoreCase = true)) {
                append(", ").append(admin1)
            }
            if (!country.isNullOrBlank()) {
                append(" (").append(country).append(")")
            }
        }
    }
}

object WeatherManager {
    const val LOCATION_CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L // 24 godziny
    const val WEATHER_REFRESH_INTERVAL_MS = 30L * 60L * 1000L    // 30 minut

    private const val KEY_CITY = "confirmed_city"
    private const val KEY_LAT = "confirmed_lat"
    private const val KEY_LON = "confirmed_lon"
    private const val KEY_IS_MANUAL = "is_manual_location"
    private const val KEY_LAST_LOC_CHECK = "last_location_check_ms"

    fun loadSavedLocation(prefs: SharedPreferences): SavedLocation? {
        val city = prefs.getString(KEY_CITY, null)?.takeIf { it.isNotBlank() } ?: return null
        val lat = prefs.getString(KEY_LAT, null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString(KEY_LON, null)?.toDoubleOrNull() ?: return null
        val isManual = prefs.getBoolean(KEY_IS_MANUAL, false)
        val lastCheck = prefs.getLong(KEY_LAST_LOC_CHECK, 0L)
        return SavedLocation(city, lat, lon, isManual, lastCheck)
    }

    fun saveConfirmedLocation(
        prefs: SharedPreferences,
        cityName: String,
        lat: Double,
        lon: Double,
        isManual: Boolean,
        checkTimeMs: Long = System.currentTimeMillis()
    ) {
        prefs.edit()
            .putString(KEY_CITY, cityName)
            .putString(KEY_LAT, lat.toString())
            .putString(KEY_LON, lon.toString())
            .putBoolean(KEY_IS_MANUAL, isManual)
            .putLong(KEY_LAST_LOC_CHECK, checkTimeMs)
            .apply()
    }

    fun markLocationCheckedNow(prefs: SharedPreferences, nowMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_LOC_CHECK, nowMs).apply()
    }

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    fun wmoToPolishIconAndLabel(code: Int, isDay: Boolean): Pair<String, String> {
        return when (code) {
            0 -> (if (isDay) "☀️" else "🌙") to "Bezchmurnie"
            1 -> (if (isDay) "🌤️" else "🌙") to "Pogodnie"
            2 -> (if (isDay) "⛅" else "☁️") to "Lekkie zachm."
            3 -> "☁️" to "Pochmurno"
            45, 48 -> "🌫️" to "Mgła"
            51, 53, 55 -> "🌦️" to "Mżawka"
            56, 57 -> "🌧️" to "Marzn. mżawka"
            61 -> "🌧️" to "Lekki deszcz"
            63 -> "🌧️" to "Deszcz"
            65 -> "🌧️" to "Ulewa"
            66, 67 -> "🌨️" to "Marzn. deszcz"
            71, 73, 75, 77 -> "❄️" to "Śnieg"
            80, 81, 82 -> "🌦️" to "Przelotny deszcz"
            85, 86 -> "🌨️" to "Przelotny śnieg"
            95 -> "⛈️" to "Burza"
            96, 99 -> "⛈️" to "Burza z gradem"
            else -> "🌡️" to "Pogoda"
        }
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    suspend fun detectDeviceLocation(context: Context): DetectedLocationResult? {
        // 1. Próba przez GPS / Sieć Androida jeśli mamy zgodę
        if (hasLocationPermission(context)) {
            val androidLoc = getAndroidDeviceLocation(context)
            if (androidLoc != null) {
                val geo = reverseGeocodeLocation(context, androidLoc.latitude, androidLoc.longitude)
                val city = geo.first
                    ?: String.format(Locale.US, "%.2f, %.2f", androidLoc.latitude, androidLoc.longitude)
                return DetectedLocationResult(
                    cityName = city,
                    latitude = androidLoc.latitude,
                    longitude = androidLoc.longitude,
                    sourceLabel = "GPS/Sieć",
                    countryCode = geo.second,
                    regionName = geo.third
                )
            }
        }

        // 2. Fallback przez przybliżoną lokalizację IP (gdy brak GPS lub odmówiono zgody)
        val ipLoc = detectLocationViaIp()
        if (ipLoc != null) {
            return ipLoc
        }

        return null
    }

    @SuppressLint("MissingPermission")
    private suspend fun getAndroidDeviceLocation(context: Context): Location? {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }.filter {
            try {
                lm.allProviders.contains(it)
            } catch (_: Exception) {
                false
            }
        }

        // Sprawdź najpierw czy jest w miarę świeża ostatnia znana lokalizacja (< 1h)
        var bestCached: Location? = null
        val nowMs = System.currentTimeMillis()
        for (provider in providers) {
            try {
                val loc = lm.getLastKnownLocation(provider)
                if (loc != null && (bestCached == null || loc.time > bestCached.time)) {
                    bestCached = loc
                }
            } catch (_: Exception) {}
        }
        if (bestCached != null && (nowMs - bestCached.time) < 3_600_000L) {
            return bestCached
        }

        // Jeśli brak świeżej lokalizacji w cache, poproś o pojedynczy aktualny odczyt (max 5s)
        val activeProvider = providers.firstOrNull { provider ->
            provider != LocationManager.PASSIVE_PROVIDER && try {
                lm.isProviderEnabled(provider)
            } catch (_: Exception) {
                false
            }
        }

        if (activeProvider != null) {
            val fresh = withTimeoutOrNull(5500L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        try {
                            lm.getCurrentLocation(
                                activeProvider,
                                signal,
                                ContextCompat.getMainExecutor(context)
                            ) { loc ->
                                if (cont.isActive) cont.resume(loc)
                            }
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    } else {
                        val listener = object : LocationListener {
                            override fun onLocationChanged(location: Location) {
                                try { lm.removeUpdates(this) } catch (_: Exception) {}
                                if (cont.isActive) cont.resume(location)
                            }
                            @Deprecated("Deprecated in Java")
                            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                            override fun onProviderEnabled(provider: String) {}
                            override fun onProviderDisabled(provider: String) {}
                        }
                        cont.invokeOnCancellation {
                            try { lm.removeUpdates(listener) } catch (_: Exception) {}
                        }
                        try {
                            @Suppress("DEPRECATION")
                            lm.requestSingleUpdate(activeProvider, listener, Looper.getMainLooper())
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
            }
            if (fresh != null) return fresh
        }

        return bestCached
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeLocation(context: Context, lat: Double, lon: Double): Triple<String?, String?, String?> =
        withContext(Dispatchers.IO) {
            // 1. Android Geocoder
            try {
                if (Geocoder.isPresent()) {
                    val geocoder = Geocoder(context, Locale.forLanguageTag("pl-PL"))
                    val addresses = geocoder.getFromLocation(lat, lon, 1)
                    val addr = addresses?.firstOrNull()
                    val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
                    if (!city.isNullOrBlank()) {
                        return@withContext Triple(city, addr?.countryCode, addr?.adminArea)
                    }
                }
            } catch (_: Exception) {}

            // 2. Fallback online: BigDataCloud
            try {
                val urlStr = String.format(
                    Locale.US,
                    "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.5f&longitude=%.5f&localityLanguage=pl",
                    lat,
                    lon
                )
                val raw = httpGetString(urlStr, timeoutMs = 4500)
                if (raw != null) {
                    val json = JSONObject(raw)
                    val city = json.optString("city").ifBlank {
                        json.optString("locality").ifBlank {
                            json.optString("principalSubdivision")
                        }
                    }
                    if (city.isNotBlank()) {
                        return@withContext Triple(
                            city,
                            json.optString("countryCode").takeIf { it.isNotBlank() },
                            json.optString("principalSubdivision").takeIf { it.isNotBlank() }
                        )
                    }
                }
            } catch (_: Exception) {}

            Triple(null, null, null)
        }

    private suspend fun detectLocationViaIp(): DetectedLocationResult? = withContext(Dispatchers.IO) {
        try {
            val raw = httpGetString("https://ipwho.is/", timeoutMs = 4500) ?: return@withContext null
            val json = JSONObject(raw)
            if (!json.optBoolean("success", false)) return@withContext null
            val lat = json.optDouble("latitude", Double.NaN)
            val lon = json.optDouble("longitude", Double.NaN)
            val city = json.optString("city").ifBlank { json.optString("region") }
            if (lat.isNaN() || lon.isNaN() || city.isBlank()) return@withContext null
            DetectedLocationResult(
                cityName = city,
                latitude = lat,
                longitude = lon,
                sourceLabel = "IP",
                isIpFallback = true,
                countryCode = json.optString("country_code").takeIf { it.isNotBlank() },
                regionName = json.optString("region").takeIf { it.isNotBlank() },
                regionCode = json.optString("region_code").takeIf { it.isNotBlank() }
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun searchCities(query: String): List<CitySearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val urlStr = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=pl&format=json"
            val raw = httpGetString(urlStr, timeoutMs = 5500) ?: return@withContext emptyList()
            val json = JSONObject(raw)
            val results = json.optJSONArray("results") ?: return@withContext emptyList()
            buildList {
                for (i in 0 until results.length()) {
                    val obj = results.getJSONObject(i)
                    add(
                        CitySearchResult(
                            id = obj.optLong("id", i.toLong()),
                            name = obj.optString("name", ""),
                            admin1 = obj.optString("admin1").takeIf { it.isNotBlank() },
                            country = obj.optString("country").takeIf { it.isNotBlank() },
                            countryCode = obj.optString("country_code").takeIf { it.isNotBlank() },
                            latitude = obj.optDouble("latitude", 0.0),
                            longitude = obj.optDouble("longitude", 0.0)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchWeather(
        cityName: String,
        lat: Double,
        lon: Double,
        isManual: Boolean
    ): Result<WeatherState> = withContext(Dispatchers.IO) {
        try {
            val urlStr = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                    "&current=temperature_2m,apparent_temperature,relative_humidity_2m,is_day,weather_code,wind_speed_10m" +
                    "&hourly=temperature_2m,weather_code,precipitation_probability,is_day" +
                    "&daily=temperature_2m_max,temperature_2m_min" +
                    "&timezone=auto&forecast_days=2",
                lat,
                lon
            )
            val raw = httpGetString(urlStr, timeoutMs = 7000)
                ?: return@withContext Result.failure(IllegalStateException("Brak odpowiedzi z Open-Meteo"))

            val json = JSONObject(raw)
            val current = json.getJSONObject("current")
            val currentTimeStr = current.optString("time", "")
            val currentTemp = current.optDouble("temperature_2m")
            val apparentTemp = current.optDouble("apparent_temperature")
            val humidity = current.optInt("relative_humidity_2m")
            val currentCode = current.optInt("weather_code", 0)
            val windKmh = current.optDouble("wind_speed_10m")
            val isDayNow = current.optInt("is_day", 1) == 1

            val daily = json.optJSONObject("daily")
            val minTemp = daily?.optJSONArray("temperature_2m_min")?.optDouble(0)
            val maxTemp = daily?.optJSONArray("temperature_2m_max")?.optDouble(0)

            val hourlyObj = json.getJSONObject("hourly")
            val timesArr = hourlyObj.getJSONArray("time")
            val tempsArr = hourlyObj.getJSONArray("temperature_2m")
            val codesArr = hourlyObj.getJSONArray("weather_code")
            val precipArr = hourlyObj.optJSONArray("precipitation_probability")
            val isDayArr = hourlyObj.optJSONArray("is_day")

            // Określ bieżącą pełną godzinę, żeby pokazać kolejne godziny dnia / najbliższe godziny
            val nowIsoPrefix = parseOpenMeteoCurrentHourPrefix(currentTimeStr)

            val hourlyPoints = mutableListOf<HourlyWeatherPoint>()
            for (i in 0 until timesArr.length()) {
                val timeIso = timesArr.getString(i)
                if (nowIsoPrefix != null && timeIso <= nowIsoPrefix) continue

                val parsedTime = try {
                    LocalDateTime.parse(timeIso, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                } catch (_: Exception) {
                    null
                } ?: continue

                val label = String.format(Locale.US, "%02d:00", parsedTime.hour)
                hourlyPoints.add(
                    HourlyWeatherPoint(
                        timeLabel = label,
                        hourOfDay = parsedTime.hour,
                        tempC = tempsArr.getDouble(i),
                        weatherCode = codesArr.getInt(i),
                        precipProb = precipArr?.optInt(i, 0) ?: 0,
                        isDay = (isDayArr?.optInt(i, 1) ?: 1) == 1
                    )
                )
                if (hourlyPoints.size >= 8) break
            }

            Result.success(
                WeatherState(
                    cityName = cityName,
                    latitude = lat,
                    longitude = lon,
                    currentTempC = currentTemp,
                    apparentTempC = apparentTemp,
                    tempMinC = minTemp?.takeIf { !it.isNaN() },
                    tempMaxC = maxTemp?.takeIf { !it.isNaN() },
                    windKmh = windKmh,
                    humidityPct = humidity,
                    weatherCode = currentCode,
                    isDay = isDayNow,
                    hourly = hourlyPoints,
                    updatedAtMs = System.currentTimeMillis(),
                    isLoading = false,
                    errorMessage = null,
                    isManual = isManual
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseOpenMeteoCurrentHourPrefix(currentTimeStr: String): String? {
        if (currentTimeStr.length >= 13) {
            return currentTimeStr.substring(0, 13) + ":00"
        }
        return null
    }

    private fun httpGetString(urlStr: String, timeoutMs: Int): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("User-Agent", "Clock6-Android/6.0")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun formatTemp(temp: Double?): String {
        if (temp == null || temp.isNaN()) return "--°"
        return "${temp.roundToInt()}°"
    }
}
