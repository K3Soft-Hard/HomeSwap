package org.homeswap.pixel.ui.weather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.homeswap.pixel.data.LauncherPreferences
import org.homeswap.pixel.data.LauncherSettings
import org.homeswap.pixel.data.SavedWeatherLocation
import org.homeswap.pixel.ui.icons.PixelIcons
import org.json.JSONObject

data class HourlyForecastItem(
    val timeLabel: String,
    val temp: Int,
    val precipProb: Int,
    val weatherCode: Int,
    val isNight: Boolean,
)

data class DailyForecastItem(
    val dayLabel: String,
    val high: Int,
    val low: Int,
    val precipProb: Int,
    val weatherCode: Int,
)

data class PixelWeatherUiState(
    val city: String,
    val updatedLabel: String,
    val condition: String,
    val weatherCode: Int,
    val currentTemp: Int,
    val feelsLike: Int,
    val highTemp: Int,
    val lowTemp: Int,
    val precipitationMm: Double,
    val precipProb: Int,
    val uvIndex: Int,
    val windSpeed: Int,
    val windDirection: String,
    val humidity: Int,
    val dewPoint: Int,
    val visibilityVal: Double,
    val pressureHpa: Int,
    val sunriseLabel: String,
    val sunsetLabel: String,
    val isNight: Boolean,
    val summaryText: String,
    val hourly: List<HourlyForecastItem>,
    val daily: List<DailyForecastItem>,
)

data class GeocodingResult(
    val name: String,
    val country: String,
    val admin1: String,
    val latitude: Double,
    val longitude: Double,
)

private fun degToCompass(deg: Double): String {
    val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val idx = (((deg + 22.5) % 360.0) / 45.0).toInt().coerceIn(0, 7)
    return dirs[idx]
}

private fun wmoDescription(code: Int): String = when (code) {
    0 -> "Clear"
    1, 2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    51, 53, 55, 56, 57 -> "Drizzle"
    61, 63, 65, 66, 67, 80, 81, 82 -> "Rain"
    71, 73, 75, 77, 85, 86 -> "Snow"
    95, 96, 99 -> "Thunderstorm"
    else -> "Cloudy"
}

private fun wmoIcon(code: Int, isNight: Boolean): Pair<ImageVector, Color> = when (code) {
    0 -> PixelIcons.Sun to if (isNight) Color(0xFF9FA8DA) else Color(0xFFFDD835)
    1, 2 -> (if (isNight) PixelIcons.Cloud else PixelIcons.Sun) to if (isNight) Color(0xFFB0BEC5) else Color(0xFFFFCA28)
    else -> PixelIcons.Cloud to Color(0xFFB0BEC5)
}

private fun httpGet(urlString: String): String {
    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 9000
        readTimeout = 9000
    }
    return try {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.use { BufferedReader(InputStreamReader(it)).readText() }.orEmpty()
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        body
    } finally {
        conn.disconnect()
    }
}

internal fun getCoarseLocationSafely(context: Context): Location? {
    return try {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
    } catch (_: Throwable) {
        null
    }
}

private suspend fun searchOpenMeteoCities(query: String): List<GeocodingResult> = withContext(Dispatchers.IO) {
    val encoded = URLEncoder.encode(query.trim(), "UTF-8")
    val json = JSONObject(httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=10"))
    val arr = json.optJSONArray("results") ?: return@withContext emptyList()
    buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            add(
                GeocodingResult(
                    name = obj.optString("name"),
                    country = obj.optString("country"),
                    admin1 = obj.optString("admin1"),
                    latitude = obj.optDouble("latitude"),
                    longitude = obj.optDouble("longitude"),
                ),
            )
        }
    }
}

private suspend fun fetchOpenMeteoForecast(
    location: SavedWeatherLocation,
    useCelsius: Boolean,
): PixelWeatherUiState = withContext(Dispatchers.IO) {
    val tempUnit = if (useCelsius) "celsius" else "fahrenheit"
    val windUnit = if (useCelsius) "kmh" else "mph"
    val url = "https://api.open-meteo.com/v1/forecast" +
        "?latitude=${location.latitude}&longitude=${location.longitude}" +
        "&current=temperature_2m,apparent_temperature,weather_code,relative_humidity_2m,dew_point_2m,pressure_msl,wind_speed_10m,wind_direction_10m,is_day" +
        "&hourly=temperature_2m,weather_code,precipitation_probability,visibility,uv_index" +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_sum,precipitation_probability_max,uv_index_max" +
        "&timezone=auto&forecast_days=10&temperature_unit=$tempUnit&wind_speed_unit=$windUnit"

    val root = JSONObject(httpGet(url))
    val current = root.getJSONObject("current")
    val hourly = root.getJSONObject("hourly")
    val daily = root.getJSONObject("daily")

    val curTemp = current.optDouble("temperature_2m").roundToInt()
    val feels = current.optDouble("apparent_temperature", curTemp.toDouble()).roundToInt()
    val curCode = current.optInt("weather_code", 0)
    val humidity = current.optInt("relative_humidity_2m", 50)
    val dewPoint = current.optDouble("dew_point_2m", curTemp - 4.0).roundToInt()
    val pressure = current.optDouble("pressure_msl", 1013.0).roundToInt()
    val windSpd = current.optDouble("wind_speed_10m", 0.0).roundToInt()
    val windDeg = current.optDouble("wind_direction_10m", 0.0)
    val isNight = current.optInt("is_day", 1) == 0

    // Hourly (next 24 hours)
    val hTimes = hourly.optJSONArray("time")
    val hTemps = hourly.optJSONArray("temperature_2m")
    val hCodes = hourly.optJSONArray("weather_code")
    val hPrecip = hourly.optJSONArray("precipitation_probability")
    val hVis = hourly.optJSONArray("visibility")
    val hUv = hourly.optJSONArray("uv_index")

    val nowHourPrefix = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).format(Date())
    var startHourIdx = 0
    if (hTimes != null) {
        for (i in 0 until hTimes.length()) {
            if (hTimes.optString(i).startsWith(nowHourPrefix)) {
                startHourIdx = i
                break
            }
        }
    }
    val hourlyList = buildList {
        if (hTimes != null && hTemps != null) {
            val end = minOf(hTimes.length(), startHourIdx + 24)
            for (i in startHourIdx until end) {
                val rawTime = hTimes.optString(i)
                val hh = rawTime.substringAfter("T", "00:00").take(5)
                val hourInt = hh.take(2).toIntOrNull() ?: 12
                add(
                    HourlyForecastItem(
                        timeLabel = if (i == startHourIdx) "Now" else hh,
                        temp = hTemps.optDouble(i).roundToInt(),
                        precipProb = hPrecip?.optInt(i, 0) ?: 0,
                        weatherCode = hCodes?.optInt(i, curCode) ?: curCode,
                        isNight = hourInt < 6 || hourInt >= 20,
                    ),
                )
            }
        }
    }

    val visMeters = hVis?.optDouble(startHourIdx, 10000.0) ?: 10000.0
    val visVal = if (useCelsius) visMeters / 1000.0 else visMeters / 1609.34
    val curUv = (hUv?.optDouble(startHourIdx, 0.0) ?: 0.0).roundToInt()

    // 10-day Daily
    val dTimes = daily.optJSONArray("time")
    val dMax = daily.optJSONArray("temperature_2m_max")
    val dMin = daily.optJSONArray("temperature_2m_min")
    val dCodes = daily.optJSONArray("weather_code")
    val dPrecipProb = daily.optJSONArray("precipitation_probability_max")
    val dPrecipSum = daily.optJSONArray("precipitation_sum")
    val dSunrise = daily.optJSONArray("sunrise")
    val dSunset = daily.optJSONArray("sunset")

    val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val outFmt = SimpleDateFormat("EEE", Locale.getDefault())
    val dailyList = buildList {
        if (dTimes != null && dMax != null && dMin != null) {
            for (i in 0 until minOf(10, dTimes.length())) {
                val dayStr = dTimes.optString(i)
                val label = if (i == 0) "Today" else try {
                    outFmt.format(inFmt.parse(dayStr) ?: Date())
                } catch (_: Throwable) {
                    dayStr
                }
                add(
                    DailyForecastItem(
                        dayLabel = label,
                        high = dMax.optDouble(i).roundToInt(),
                        low = dMin.optDouble(i).roundToInt(),
                        precipProb = dPrecipProb?.optInt(i, 0) ?: 0,
                        weatherCode = dCodes?.optInt(i, curCode) ?: curCode,
                    ),
                )
            }
        }
    }

    val todayHigh = dailyList.firstOrNull()?.high ?: curTemp
    val todayLow = dailyList.firstOrNull()?.low ?: curTemp
    val todayPrecipMm = dPrecipSum?.optDouble(0, 0.0) ?: 0.0
    val todayPrecipProb = dailyList.firstOrNull()?.precipProb ?: 0
    val sunrise = dSunrise?.optString(0, "")?.substringAfter("T", "--:--")?.take(5) ?: "--:--"
    val sunset = dSunset?.optString(0, "")?.substringAfter("T", "--:--")?.take(5) ?: "--:--"
    val cond = wmoDescription(curCode)
    val updated = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    PixelWeatherUiState(
        city = location.name,
        updatedLabel = "Updated $updated",
        condition = cond,
        weatherCode = curCode,
        currentTemp = curTemp,
        feelsLike = feels,
        highTemp = todayHigh,
        lowTemp = todayLow,
        precipitationMm = todayPrecipMm,
        precipProb = todayPrecipProb,
        uvIndex = curUv,
        windSpeed = windSpd,
        windDirection = degToCompass(windDeg),
        humidity = humidity,
        dewPoint = dewPoint,
        visibilityVal = visVal,
        pressureHpa = pressure,
        sunriseLabel = sunrise,
        sunsetLabel = sunset,
        isNight = isNight,
        summaryText = "$cond today with a high of $todayHigh° and a low of $todayLow°. " +
            if (todayPrecipProb >= 30) "Chance of precipitation is $todayPrecipProb%." else "Winds from the ${degToCompass(windDeg)} at $windSpd ${if (useCelsius) "km/h" else "mph"}.",
        hourly = hourlyList,
        daily = dailyList,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PixelWeatherScreen(
    settings: LauncherSettings,
    preferences: LauncherPreferences,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val savedLocations = settings.savedWeatherLocations
    val activeLocation = savedLocations.getOrNull(settings.selectedWeatherLocationIndex)

    var showLocationsManager by remember { mutableStateOf(activeLocation == null) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var weather by remember { mutableStateOf<PixelWeatherUiState?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun loadForecast(loc: SavedWeatherLocation) {
        scope.launch {
            isLoading = true
            errorMsg = null
            try {
                weather = fetchOpenMeteoForecast(loc, settings.weatherUseCelsius)
            } catch (e: Throwable) {
                errorMsg = e.message ?: "Unable to fetch weather"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(activeLocation?.latitude, activeLocation?.longitude, settings.weatherUseCelsius) {
        if (activeLocation != null) {
            loadForecast(activeLocation)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val loc = getCoarseLocationSafely(context)
            if (loc != null) {
                val saved = SavedWeatherLocation("Current location", loc.latitude, loc.longitude, isCurrentLocation = true)
                preferences.addOrSelectWeatherLocation(saved)
                showLocationsManager = false
            } else {
                errorMsg = "Location unavailable. Search for a city instead."
            }
        }
    }

    LaunchedEffect(Unit) {
        if (savedLocations.isEmpty()) {
            val existing = getCoarseLocationSafely(context)
            if (existing != null) {
                preferences.addOrSelectWeatherLocation(
                    SavedWeatherLocation("Current location", existing.latitude, existing.longitude, isCurrentLocation = true),
                )
                showLocationsManager = false
            } else if (
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }
    }

    val skyBrush = Brush.verticalGradient(listOf(Color(0xFF0B1437), Color(0xFF142454), Color(0xFF1B2E66)))
    val cardColor = Color(0xDD0E162B)

    if (showLocationsManager || activeLocation == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF080E26)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            if (activeLocation != null) showLocationsManager = false else onBack()
                        }) {
                            Icon(PixelIcons.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Spacer(Modifier.width(4.dp))
                        Text("Weather", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Normal)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (settings.weatherUseCelsius) "°C" else "°F", color = Color.White, fontSize = 14.sp)
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = settings.weatherUseCelsius,
                            onCheckedChange = { preferences.setWeatherUseCelsius(it) },
                        )
                    }
                }

                if (savedLocations.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(PixelIcons.Sun, contentDescription = null, tint = Color(0xFFFDD835), modifier = Modifier.size(52.dp))
                        Spacer(Modifier.height(14.dp))
                        Text("Choose your location", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Powered by Open-Meteo (no API key required)",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp,
                        )
                        Spacer(Modifier.height(20.dp))
                        FilledTonalButton(onClick = { showSearchDialog = true }) {
                            Icon(PixelIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Search city")
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = {
                            val loc = getCoarseLocationSafely(context)
                            if (loc != null) {
                                preferences.addOrSelectWeatherLocation(
                                    SavedWeatherLocation("Current location", loc.latitude, loc.longitude, isCurrentLocation = true),
                                )
                                showLocationsManager = false
                            } else {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                        }) {
                            Icon(PixelIcons.Location, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Use Current Location", color = Color.White)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val currentLocs = savedLocations.withIndex().filter { it.value.isCurrentLocation }
                        val otherLocs = savedLocations.withIndex().filterNot { it.value.isCurrentLocation }

                        if (currentLocs.isNotEmpty()) {
                            item {
                                Text("Current location", color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
                            }
                            items(currentLocs, key = { "cur_${it.index}" }) { indexed ->
                                LocationPillCard(
                                    loc = indexed.value,
                                    selected = indexed.index == settings.selectedWeatherLocationIndex,
                                    onClick = {
                                        preferences.selectWeatherLocation(indexed.index)
                                        showLocationsManager = false
                                    },
                                    onDelete = { preferences.removeWeatherLocation(indexed.index) },
                                )
                            }
                        }

                        if (otherLocs.isNotEmpty()) {
                            item {
                                Text("Saved locations", color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, start = 4.dp))
                            }
                            items(otherLocs, key = { "saved_${it.index}_${it.value.name}" }) { indexed ->
                                LocationPillCard(
                                    loc = indexed.value,
                                    selected = indexed.index == settings.selectedWeatherLocationIndex,
                                    onClick = {
                                        preferences.selectWeatherLocation(indexed.index)
                                        showLocationsManager = false
                                    },
                                    onDelete = { preferences.removeWeatherLocation(indexed.index) },
                                )
                            }
                        }
                        item { Spacer(Modifier.height(84.dp)) }
                    }
                }
            }

            // Square rounded pastel Search FAB matching Pixel Weather screenshot
            FloatingActionButton(
                onClick = { showSearchDialog = true },
                shape = RoundedCornerShape(18.dp),
                containerColor = Color(0xFFF2B8E5),
                contentColor = Color(0xFF42153A),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(20.dp),
            ) {
                Icon(PixelIcons.Search, contentDescription = "Search city")
            }
        }
    } else {
        PullToRefreshBox(
            isRefreshing = isLoading,
            onRefresh = { loadForecast(activeLocation) },
            modifier = Modifier
                .fillMaxSize()
                .background(skyBrush),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                // Clean Pixel Weather Top Bar: Back arrow, City + Updated HH:MM, Locations button
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(PixelIcons.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showLocationsManager = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = activeLocation.name,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = weather?.updatedLabel ?: if (isLoading) "Updating…" else "Tap to manage locations",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 12.sp,
                        )
                    }
                    IconButton(onClick = { showLocationsManager = true }) {
                        Icon(PixelIcons.Location, contentDescription = "Locations", tint = Color.White)
                    }
                }

                if (errorMsg != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0x66B71C1C),
                    ) {
                        Text(
                            text = errorMsg ?: "",
                            color = Color.White,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                val data = weather
                if (data == null && isLoading) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(280.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Color.White)
                    }
                } else if (data != null) {
                    val (heroIcon, heroTint) = wmoIcon(data.weatherCode, data.isNight)
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(data.condition, color = Color.White.copy(alpha = 0.92f), fontSize = 18.sp)
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "${data.currentTemp}°",
                                color = Color.White,
                                fontSize = 80.sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = (-2).sp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Icon(heroIcon, contentDescription = data.condition, tint = heroTint, modifier = Modifier.size(44.dp))
                        }
                        Text("Feels like ${data.feelsLike}°", color = Color.White.copy(alpha = 0.86f), fontSize = 15.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "High ${data.highTemp}° · Low ${data.lowTemp}°",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 14.sp,
                        )
                    }

                    // Hourly forecast card (matching Pixel Weather reference)
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = cardColor) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(PixelIcons.Clock, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Hourly forecast", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                data.hourly.forEachIndexed { idx, item ->
                                    val (ic, tint) = wmoIcon(item.weatherCode, item.isNight)
                                    val isNow = idx == 0
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.width(48.dp),
                                    ) {
                                        if (isNow) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 40.dp, height = 32.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color(0xFFF2B8C6)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    "${item.temp}°",
                                                    color = Color(0xFF3E1723),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier.height(32.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text("${item.temp}°", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Icon(ic, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.height(4.dp))
                                        Text("${item.precipProb}%", color = Color(0xFF8AB4F8), fontSize = 11.sp)
                                        Spacer(Modifier.height(4.dp))
                                        Text(item.timeLabel, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // 10-day forecast vertical pill columns (matching Pixel Weather reference)
                    if (data.daily.isNotEmpty()) {
                        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = cardColor) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(PixelIcons.Calendar, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("10-day forecast", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    data.daily.forEach { day ->
                                        val (ic, tint) = wmoIcon(day.weatherCode, false)
                                        Surface(
                                            shape = RoundedCornerShape(26.dp),
                                            color = Color.White.copy(alpha = 0.08f),
                                            modifier = Modifier.width(64.dp),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text("${day.high}°", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                                Text("${day.low}°", color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
                                                Spacer(Modifier.height(2.dp))
                                                Icon(ic, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                                                Text(
                                                    "${day.precipProb}%",
                                                    color = Color(0xFF8AB4F8),
                                                    fontSize = 11.sp,
                                                )
                                                Text(
                                                    day.dayLabel,
                                                    color = Color.White.copy(alpha = 0.86f),
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    // Weather Brief card
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = cardColor) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("Weather Brief", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.height(6.dp))
                            Text(data.summaryText, color = Color.White.copy(alpha = 0.88f), fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // 2-Column Bento Detail Cards (compact matched 152.dp height)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // UV Index (scalloped badge)
                        BentoCard(modifier = Modifier.weight(1f), cardColor = cardColor) {
                            ScallopedBadge(color = Color(0xFF1F348C))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("UV Index", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                                Text("${data.uvIndex}", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    when {
                                        data.uvIndex <= 2 -> "Low"
                                        data.uvIndex <= 5 -> "Moderate"
                                        else -> "High"
                                    },
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 12.sp,
                                )
                            }
                        }
                        // Sunrise & Sunset
                        BentoCard(modifier = Modifier.weight(1f), cardColor = cardColor) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val horizonY = size.height * 0.56f
                                val arcPath = Path().apply {
                                    moveTo(0f, horizonY)
                                    quadraticTo(size.width * 0.5f, size.height * 0.16f, size.width, horizonY)
                                    lineTo(size.width, size.height)
                                    lineTo(0f, size.height)
                                    close()
                                }
                                drawPath(arcPath, color = Color(0xFF1F348C))
                                drawLine(Color(0x55FFFFFF), Offset(0f, horizonY), Offset(size.width, horizonY), strokeWidth = 2f)
                                drawCircle(Color(0xFFFBC02D), radius = 8.dp.toPx(), center = Offset(size.width * 0.68f, size.height * 0.36f))
                            }
                            Column(
                                modifier = Modifier.fillMaxSize().padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Sunrise & sunset", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                Column {
                                    Text("↑ ${data.sunriseLabel}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                    Text("↓ ${data.sunsetLabel}", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Humidity + Dew Point
                        BentoCard(modifier = Modifier.weight(1f), cardColor = cardColor) {
                            val fillRatio = (data.humidity / 100f).coerceIn(0.25f, 0.80f)
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val topY = size.height * (1f - fillRatio * 0.68f)
                                val wavePath = Path().apply {
                                    moveTo(0f, topY)
                                    quadraticTo(size.width * 0.25f, topY - 10f, size.width * 0.5f, topY)
                                    quadraticTo(size.width * 0.75f, topY + 10f, size.width, topY)
                                    lineTo(size.width, size.height)
                                    lineTo(0f, size.height)
                                    close()
                                }
                                drawPath(wavePath, color = Color(0xFF1F348C))
                            }
                            Column(
                                modifier = Modifier.fillMaxSize().padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Humidity", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                Text("${data.humidity}%", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Medium)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(shape = CircleShape, color = Color(0xFFE8B4F8)) {
                                        Text("${data.dewPoint}°", color = Color(0xFF2B0C38), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("Dew point", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                                }
                            }
                        }
                        // Pressure
                        BentoCard(modifier = Modifier.weight(1f), cardColor = cardColor) {
                            val sweep = (((data.pressureHpa - 960) / 100f).coerceIn(0.1f, 1f)) * 260f
                            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                                drawArc(Color.White.copy(alpha = 0.16f), 140f, 260f, false, style = Stroke(10f, cap = StrokeCap.Round))
                                drawArc(Color(0xFF6B85FF), 140f, sweep, false, style = Stroke(10f, cap = StrokeCap.Round))
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Pressure", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                                Text("${data.pressureHpa}", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                                Text("hPa", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Visibility (scalloped badge)
                        BentoCard(modifier = Modifier.weight(1f), cardColor = cardColor) {
                            ScallopedBadge(color = Color(0xFF1F348C))
                            val visUnit = if (settings.weatherUseCelsius) "km" else "mi"
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Visibility", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                Text("${String.format(Locale.US, "%.0f", data.visibilityVal)} $visUnit", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        // Wind
                        BentoCard(modifier = Modifier.weight(1f), cardColor = cardColor) {
                            val windUnit = if (settings.weatherUseCelsius) "km/h" else "mph"
                            Column(
                                modifier = Modifier.fillMaxSize().padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Wind", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                Text("${data.windSpeed} $windUnit", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                                Text("Direction: ${data.windDirection}", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Precipitation card
                    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = cardColor) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Precipitation", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                                Text("${String.format(Locale.US, "%.1f", data.precipitationMm)} mm today", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                            }
                            Text("${data.precipProb}% chance", color = Color(0xFF8AB4F8), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    // Open-Meteo Geocoding City Search Dialog
    if (showSearchDialog) {
        var query by remember { mutableStateOf("") }
        var results by remember { mutableStateOf<List<GeocodingResult>>(emptyList()) }
        var searching by remember { mutableStateOf(false) }

        LaunchedEffect(query) {
            if (query.trim().length >= 2) {
                searching = true
                try {
                    results = searchOpenMeteoCities(query)
                } catch (_: Throwable) {
                    results = emptyList()
                } finally {
                    searching = false
                }
            } else {
                results = emptyList()
            }
        }

        AlertDialog(
            onDismissRequest = { showSearchDialog = false },
            title = { Text("Search city") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("City name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    if (searching) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxWidth().height(220.dp)) {
                            items(results) { res ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            preferences.addOrSelectWeatherLocation(
                                                SavedWeatherLocation(res.name, res.latitude, res.longitude, isCurrentLocation = false),
                                            )
                                            showSearchDialog = false
                                            showLocationsManager = false
                                        }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                ) {
                                    Column {
                                        Text(res.name, fontWeight = FontWeight.Medium)
                                        Text(
                                            listOfNotNull(res.admin1.takeIf { it.isNotBlank() }, res.country.takeIf { it.isNotBlank() }).joinToString(", "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSearchDialog = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun BentoCard(
    modifier: Modifier = Modifier,
    cardColor: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.height(152.dp),
        shape = RoundedCornerShape(24.dp),
        color = cardColor,
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun ScallopedBadge(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        val scallopPath = Path()
        val lobes = 12
        for (i in 0 until lobes * 4) {
            val a = (i.toFloat() / (lobes * 4)) * (2.0 * Math.PI)
            val rad = r * (0.84f + 0.12f * cos(lobes * a).toFloat())
            val x = cx + rad * cos(a).toFloat()
            val y = cy + rad * sin(a).toFloat()
            if (i == 0) scallopPath.moveTo(x, y) else scallopPath.lineTo(x, y)
        }
        scallopPath.close()
        drawPath(scallopPath, color = color)
    }
}

@Composable
private fun LocationPillCard(
    loc: SavedWeatherLocation,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = if (selected) Color(0xFF1F348C) else Color(0xFF0E162B),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (loc.isCurrentLocation) PixelIcons.Location else PixelIcons.Sun,
                        contentDescription = null,
                        tint = Color(0xFFFDD835),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(loc.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "${String.format(Locale.US, "%.2f", loc.latitude)}, ${String.format(Locale.US, "%.2f", loc.longitude)}",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(PixelIcons.Close, contentDescription = "Remove", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
            }
        }
    }
}
