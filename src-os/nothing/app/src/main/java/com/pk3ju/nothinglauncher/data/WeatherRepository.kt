package com.pk3ju.nothinglauncher.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class WeatherCondition {
    CLEAR, PARTLY_CLOUDY, CLOUDY, RAIN, STORM, SNOW, FOG
}

data class HourlyForecastItem(
    val hourLabel: String,
    val tempC: Int,
    val condition: WeatherCondition,
    val rainChancePct: Int = 0
)

data class DailyForecastItem(
    val dayLabel: String,
    val highC: Int,
    val lowC: Int,
    val condition: WeatherCondition
)

data class WeatherSnapshot(
    val city: String,
    val tempC: Int,
    val feelsLikeC: Int,
    val highC: Int,
    val lowC: Int,
    val conditionText: String,
    val condition: WeatherCondition,
    val rainChancePct: Int,
    val windKmh: Int,
    val windDir: String = "N",
    val windGustKmh: Int = 0,
    val cloudCoverPct: Int = 0,
    val aqi: Int,
    val aqiLabel: String,
    val dewPointC: Int,
    val humidityPct: Int,
    val pressureHpa: Int,
    val uvIndex: Int,
    val visibilityKm: Int = 10,
    val precipMm: Double = 0.0,
    val sunrise: String = "--:--",
    val sunset: String = "--:--",
    val isGps: Boolean = false,
    val alertText: String?,
    val hourly: List<HourlyForecastItem>,
    val daily: List<DailyForecastItem>,
    val sourceLabel: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

/**
 * Live Weather Repository for Nothing Weather app & widgets:
 * - Supports live GPS location (via standard Android LocationManager) or custom city.
 * - Uses OpenWeatherMap API when an OpenWeather API key is configured.
 * - Automatically falls back to Open-Meteo (free, zero-key) so live weather always works out of the box!
 */
object WeatherRepository {

    private val _weather = MutableStateFlow<WeatherSnapshot?>(null)
    val weather: StateFlow<WeatherSnapshot?> = _weather.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    suspend fun refresh(
        city: String,
        openWeatherApiKey: String,
        force: Boolean = false,
        context: Context? = null,
        useGps: Boolean = false
    ) {
        if (!useGps && city.isBlank()) return
        val current = _weather.value
        val now = System.currentTimeMillis()
        if (!force && current != null && current.isGps == useGps &&
            (useGps || current.city.equals(city, ignoreCase = true)) &&
            now - current.updatedAtMs < 15 * 60_000L
        ) {
            return
        }
        _isLoading.value = true
        _error.value = null

        val fetched = withContext(Dispatchers.IO) {
            val trimmedKey = openWeatherApiKey.trim()
            if (useGps) {
                val gpsLoc = if (context != null) resolveGpsLocation(context) else null
                if (gpsLoc != null) {
                    val lat = gpsLoc.latitude
                    val lon = gpsLoc.longitude
                    val cityLabel = resolveCityName(context!!, lat, lon) ?: "My Location"
                    if (trimmedKey.isNotEmpty()) {
                        fetchOpenWeatherByCoords(lat, lon, cityLabel, trimmedKey, isGps = true)
                            ?: fetchOpenMeteoByCoords(lat, lon, cityLabel, isGps = true)
                    } else {
                        fetchOpenMeteoByCoords(lat, lon, cityLabel, isGps = true)
                    }
                } else null
            } else {
                if (trimmedKey.isNotEmpty()) {
                    fetchOpenWeather(city, trimmedKey) ?: fetchOpenMeteo(city)
                } else {
                    fetchOpenMeteo(city)
                }
            }
        }

        if (fetched != null) {
            _weather.value = fetched
        } else {
            _error.value = if (useGps) {
                "Could not get GPS weather. Check device Location is ON or enter a city."
            } else {
                "Could not load weather for \"$city\". Check city name or internet."
            }
        }
        _isLoading.value = false
    }

    @SuppressLint("MissingPermission")
    private suspend fun resolveGpsLocation(context: Context): Location? {
        val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted && !coarseGranted) return null
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            var best: Location? = null
            for (p in providers) {
                if (runCatching { lm.isProviderEnabled(p) }.getOrDefault(false)) {
                    val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
                    if (best == null || loc.time > best.time) best = loc
                }
            }
            if (best != null) return best
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val activeProvider = when {
                    runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) -> LocationManager.NETWORK_PROVIDER
                    runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) -> LocationManager.GPS_PROVIDER
                    else -> null
                }
                if (activeProvider != null) {
                    return withTimeoutOrNull(5000L) {
                        suspendCancellableCoroutine { cont ->
                            val signal = CancellationSignal()
                            cont.invokeOnCancellation { signal.cancel() }
                            try {
                                lm.getCurrentLocation(activeProvider, signal, context.mainExecutor) { loc ->
                                    if (cont.isActive) cont.resume(loc)
                                }
                            } catch (_: Exception) {
                                if (cont.isActive) cont.resume(null)
                            }
                        }
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveCityName(context: Context, lat: Double, lon: Double): String? {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())
            val list = geocoder.getFromLocation(lat, lon, 1)
            val addr = list?.firstOrNull()
            addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
        } catch (_: Exception) {
            null
        }
    }

    private fun degToCompass(deg: Double): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = (((deg % 360.0) + 360.0) % 360.0 / 45.0).roundToInt() % 8
        return dirs[idx]
    }

    private fun formatEpochTime(epochSec: Long): String {
        if (epochSec <= 0L) return "--:--"
        return try {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochSec * 1000L))
        } catch (_: Exception) {
            "--:--"
        }
    }

    private fun formatIsoTime(iso: String?): String {
        if (iso.isNullOrBlank()) return "--:--"
        val tIdx = iso.indexOf('T')
        return if (tIdx >= 0 && iso.length >= tIdx + 6) iso.substring(tIdx + 1, tIdx + 6) else "--:--"
    }

    private fun httpGet(urlStr: String): String? {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchOpenWeather(city: String, apiKey: String): WeatherSnapshot? {
        val enc = URLEncoder.encode(city, "UTF-8")
        val curRaw = httpGet("https://api.openweathermap.org/data/2.5/weather?q=$enc&units=metric&appid=$apiKey")
            ?: return null
        val fcRaw = httpGet("https://api.openweathermap.org/data/2.5/forecast?q=$enc&units=metric&appid=$apiKey")
        return parseOpenWeather(curRaw, fcRaw, city, isGps = false)
    }

    private fun fetchOpenWeatherByCoords(
        lat: Double,
        lon: Double,
        fallbackName: String,
        apiKey: String,
        isGps: Boolean
    ): WeatherSnapshot? {
        val curRaw = httpGet("https://api.openweathermap.org/data/2.5/weather?lat=$lat&lon=$lon&units=metric&appid=$apiKey")
            ?: return null
        val fcRaw = httpGet("https://api.openweathermap.org/data/2.5/forecast?lat=$lat&lon=$lon&units=metric&appid=$apiKey")
        return parseOpenWeather(curRaw, fcRaw, fallbackName, isGps = isGps)
    }

    private fun parseOpenWeather(curRaw: String, fcRaw: String?, fallbackCity: String, isGps: Boolean): WeatherSnapshot? {
        return try {
            val curJson = JSONObject(curRaw)
            val main = curJson.getJSONObject("main")
            val wind = curJson.optJSONObject("wind")
            val sys = curJson.optJSONObject("sys")
            val rain = curJson.optJSONObject("rain")
            val wArr = curJson.optJSONArray("weather")
            val wObj = wArr?.optJSONObject(0)
            val owmId = wObj?.optInt("id", 800) ?: 800
            val desc = wObj?.optString("description", "Clear").orEmpty().uppercase()
            val resolvedCity = curJson.optString("name", fallbackCity).ifBlank { fallbackCity }

            val temp = main.optDouble("temp", 20.0).roundToInt()
            val feels = main.optDouble("feels_like", temp.toDouble()).roundToInt()
            val high = main.optDouble("temp_max", (temp + 3).toDouble()).roundToInt()
            val low = main.optDouble("temp_min", (temp - 4).toDouble()).roundToInt()
            val hum = main.optInt("humidity", 50)
            val press = main.optInt("pressure", 1013)
            val windKmh = ((wind?.optDouble("speed", 3.0) ?: 3.0) * 3.6).roundToInt()
            val windGustKmh = ((wind?.optDouble("gust", (wind.optDouble("speed", 3.0))) ?: 3.0) * 3.6).roundToInt()
            val windDir = degToCompass(wind?.optDouble("deg", 0.0) ?: 0.0)
            val cloudCoverPct = curJson.optJSONObject("clouds")?.optInt("all", 0) ?: 0
            val dew = (temp - ((100 - hum) / 5.0)).roundToInt()
            val visKm = (curJson.optInt("visibility", 10000) / 1000.0).roundToInt().coerceAtLeast(1)
            val precipMm = rain?.optDouble("1h", 0.0) ?: 0.0
            val sunrise = formatEpochTime(sys?.optLong("sunrise", 0L) ?: 0L)
            val sunset = formatEpochTime(sys?.optLong("sunset", 0L) ?: 0L)

            val hourly = mutableListOf<HourlyForecastItem>()
            val daily = mutableListOf<DailyForecastItem>()
            if (fcRaw != null) {
                val fcJson = JSONObject(fcRaw)
                val list = fcJson.optJSONArray("list")
                if (list != null) {
                    val hourFmt = SimpleDateFormat("ha", Locale.getDefault())
                    val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
                    for (i in 0 until minOf(8, list.length())) {
                        val item = list.getJSONObject(i)
                        val dt = item.optLong("dt", 0L) * 1000L
                        val t = item.getJSONObject("main").optDouble("temp", temp.toDouble()).roundToInt()
                        val id = item.optJSONArray("weather")?.optJSONObject(0)?.optInt("id", 800) ?: 800
                        val popPct = ((item.optDouble("pop", 0.0)) * 100.0).roundToInt().coerceIn(0, 100)
                        hourly.add(
                            HourlyForecastItem(
                                hourLabel = if (i == 0) "NOW" else hourFmt.format(Date(dt)).uppercase(),
                                tempC = t,
                                condition = mapOwmId(id),
                                rainChancePct = popPct
                            )
                        )
                    }
                    val byDay = LinkedHashMap<String, MutableList<Pair<Int, WeatherCondition>>>()
                    for (i in 0 until list.length()) {
                        val item = list.getJSONObject(i)
                        val dt = item.optLong("dt", 0L) * 1000L
                        val dayKey = dayFmt.format(Date(dt)).uppercase()
                        val t = item.getJSONObject("main").optDouble("temp", temp.toDouble()).roundToInt()
                        val id = item.optJSONArray("weather")?.optJSONObject(0)?.optInt("id", 800) ?: 800
                        byDay.getOrPut(dayKey) { mutableListOf() }.add(t to mapOwmId(id))
                    }
                    byDay.entries.take(7).forEachIndexed { idx, (day, entries) ->
                        daily.add(
                            DailyForecastItem(
                                dayLabel = if (idx == 0) "TODAY" else day,
                                highC = entries.maxOf { it.first },
                                lowC = entries.minOf { it.first },
                                condition = entries[entries.size / 2].second
                            )
                        )
                    }
                }
            }

            WeatherSnapshot(
                city = resolvedCity,
                tempC = temp,
                feelsLikeC = feels,
                highC = high,
                lowC = low,
                conditionText = desc,
                condition = mapOwmId(owmId),
                rainChancePct = if (owmId in 200..699) 70 else 10,
                windKmh = windKmh,
                windDir = windDir,
                windGustKmh = windGustKmh,
                cloudCoverPct = cloudCoverPct,
                aqi = 42,
                aqiLabel = "GOOD",
                dewPointC = dew,
                humidityPct = hum,
                pressureHpa = press,
                uvIndex = 3,
                visibilityKm = visKm,
                precipMm = precipMm,
                sunrise = sunrise,
                sunset = sunset,
                isGps = isGps,
                alertText = if (owmId in 200..299) "THUNDERSTORM WARNING IN AREA" else null,
                hourly = hourly,
                daily = daily,
                sourceLabel = "OPENWEATHER"
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchOpenMeteo(city: String): WeatherSnapshot? {
        return try {
            val enc = URLEncoder.encode(city, "UTF-8")
            val geoRaw = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$enc&count=1&language=en&format=json")
                ?: return null
            val geo = JSONObject(geoRaw)
            val results = geo.optJSONArray("results") ?: return null
            if (results.length() == 0) return null
            val first = results.getJSONObject(0)
            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")
            val resolvedName = first.optString("name", city)
            fetchOpenMeteoByCoords(lat, lon, resolvedName, isGps = false)
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchOpenMeteoByCoords(
        lat: Double,
        lon: Double,
        resolvedName: String,
        isGps: Boolean
    ): WeatherSnapshot? {
        return try {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m,cloud_cover" +
                "&hourly=temperature_2m,precipitation_probability,weather_code,uv_index,visibility" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,uv_index_max,sunrise,sunset" +
                "&timezone=auto&forecast_days=7"

            val raw = httpGet(url) ?: return null
            val root = JSONObject(raw)
            val cur = root.getJSONObject("current")
            val temp = cur.optDouble("temperature_2m", 18.0).roundToInt()
            val feels = cur.optDouble("apparent_temperature", temp.toDouble()).roundToInt()
            val hum = cur.optInt("relative_humidity_2m", 55)
            val press = cur.optDouble("surface_pressure", 1013.0).roundToInt()
            val wind = cur.optDouble("wind_speed_10m", 8.0).roundToInt()
            val windGust = cur.optDouble("wind_gusts_10m", wind.toDouble()).roundToInt()
            val cloudCover = cur.optInt("cloud_cover", 0)
            val windDir = degToCompass(cur.optDouble("wind_direction_10m", 0.0))
            val precipMm = cur.optDouble("precipitation", 0.0)
            val wmoCode = cur.optInt("weather_code", 0)
            val dew = (temp - ((100 - hum) / 5.0)).roundToInt()

            val hourlyObj = root.optJSONObject("hourly")
            val hTimes = hourlyObj?.optJSONArray("time")
            val hTemps = hourlyObj?.optJSONArray("temperature_2m")
            val hCodes = hourlyObj?.optJSONArray("weather_code")
            val hRain = hourlyObj?.optJSONArray("precipitation_probability")
            val hUv = hourlyObj?.optJSONArray("uv_index")
            val hVis = hourlyObj?.optJSONArray("visibility")

            val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val hourly = mutableListOf<HourlyForecastItem>()
            var rainNow = 0
            var uvNow = 2
            var visKm = 10
            if (hTimes != null && hTemps != null && hCodes != null) {
                val startIdx = currentHour.coerceIn(0, (hTimes.length() - 1).coerceAtLeast(0))
                rainNow = hRain?.optInt(startIdx, 0) ?: 0
                uvNow = hUv?.optDouble(startIdx, 2.0)?.roundToInt() ?: 2
                visKm = ((hVis?.optDouble(startIdx, 10000.0) ?: 10000.0) / 1000.0).roundToInt().coerceAtLeast(1)
                for (offset in 0 until 12) {
                    val idx = startIdx + offset
                    if (idx >= hTimes.length()) break
                    val hr = (currentHour + offset) % 24
                    val label = if (offset == 0) "NOW" else "%02d:00".format(hr)
                    hourly.add(
                        HourlyForecastItem(
                            hourLabel = label,
                            tempC = hTemps.optDouble(idx, temp.toDouble()).roundToInt(),
                            condition = mapWmoCode(hCodes.optInt(idx, wmoCode)),
                            rainChancePct = (hRain?.optInt(idx, 0) ?: 0).coerceIn(0, 100)
                        )
                    )
                }
            }

            val dailyObj = root.optJSONObject("daily")
            val dTimes = dailyObj?.optJSONArray("time")
            val dMax = dailyObj?.optJSONArray("temperature_2m_max")
            val dMin = dailyObj?.optJSONArray("temperature_2m_min")
            val dCodes = dailyObj?.optJSONArray("weather_code")
            val dSunrise = dailyObj?.optJSONArray("sunrise")
            val dSunset = dailyObj?.optJSONArray("sunset")
            val sunrise = formatIsoTime(dSunrise?.optString(0))
            val sunset = formatIsoTime(dSunset?.optString(0))
            val daily = mutableListOf<DailyForecastItem>()
            val parseFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val outFmt = SimpleDateFormat("EEE", Locale.getDefault())

            if (dTimes != null && dMax != null && dMin != null && dCodes != null) {
                for (i in 0 until minOf(7, dTimes.length())) {
                    val label = if (i == 0) "TODAY" else try {
                        outFmt.format(parseFmt.parse(dTimes.getString(i))!!).uppercase()
                    } catch (_: Exception) {
                        "D+$i"
                    }
                    daily.add(
                        DailyForecastItem(
                            dayLabel = label,
                            highC = dMax.optDouble(i, (temp + 3).toDouble()).roundToInt(),
                            lowC = dMin.optDouble(i, (temp - 3).toDouble()).roundToInt(),
                            condition = mapWmoCode(dCodes.optInt(i, wmoCode))
                        )
                    )
                }
            }

            val highToday = daily.firstOrNull()?.highC ?: (temp + 3)
            val lowToday = daily.firstOrNull()?.lowC ?: (temp - 3)
            val cond = mapWmoCode(wmoCode)

            WeatherSnapshot(
                city = resolvedName,
                tempC = temp,
                feelsLikeC = feels,
                highC = highToday,
                lowC = lowToday,
                conditionText = wmoDescription(wmoCode),
                condition = cond,
                rainChancePct = rainNow,
                windKmh = wind,
                windDir = windDir,
                windGustKmh = windGust,
                cloudCoverPct = cloudCover,
                aqi = 36,
                aqiLabel = "GOOD",
                dewPointC = dew,
                humidityPct = hum,
                pressureHpa = press,
                uvIndex = uvNow,
                visibilityKm = visKm,
                precipMm = precipMm,
                sunrise = sunrise,
                sunset = sunset,
                isGps = isGps,
                alertText = if (cond == WeatherCondition.STORM) "STORM EXPECTED — CHECK LOCAL ADVISORY" else null,
                hourly = hourly,
                daily = daily,
                sourceLabel = "OPEN-METEO"
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun mapOwmId(id: Int): WeatherCondition = when (id) {
        in 200..299 -> WeatherCondition.STORM
        in 300..599 -> WeatherCondition.RAIN
        in 600..699 -> WeatherCondition.SNOW
        in 700..799 -> WeatherCondition.FOG
        800 -> WeatherCondition.CLEAR
        801, 802 -> WeatherCondition.PARTLY_CLOUDY
        else -> WeatherCondition.CLOUDY
    }

    private fun mapWmoCode(code: Int): WeatherCondition = when (code) {
        0 -> WeatherCondition.CLEAR
        1, 2 -> WeatherCondition.PARTLY_CLOUDY
        3 -> WeatherCondition.CLOUDY
        45, 48 -> WeatherCondition.FOG
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> WeatherCondition.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
        95, 96, 99 -> WeatherCondition.STORM
        else -> WeatherCondition.CLOUDY
    }

    private fun wmoDescription(code: Int): String = when (code) {
        0 -> "CLEAR SKY"
        1 -> "MAINLY CLEAR"
        2 -> "PARTLY CLOUDY"
        3 -> "OVERCAST"
        45, 48 -> "FOGGY"
        51, 53, 55 -> "LIGHT DRIZZLE"
        61, 63, 65 -> "RAINY"
        71, 73, 75 -> "SNOWFALL"
        80, 81, 82 -> "RAIN SHOWERS"
        95, 96, 99 -> "THUNDERSTORM"
        else -> "CLOUDY"
    }

    fun formatTemp(tempC: Int, useFahrenheit: Boolean): String {
        val v = if (useFahrenheit) ((tempC * 9.0 / 5.0) + 32.0).roundToInt() else tempC
        return "${v}°"
    }
}
