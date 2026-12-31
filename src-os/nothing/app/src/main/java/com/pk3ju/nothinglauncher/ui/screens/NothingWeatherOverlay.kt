package com.pk3ju.nothinglauncher.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pk3ju.nothinglauncher.data.HourlyForecastItem
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.data.WeatherCondition
import com.pk3ju.nothinglauncher.data.WeatherRepository
import com.pk3ju.nothinglauncher.data.WeatherSnapshot
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingHeaderFont
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class WeatherViewPage { MAIN, LOCATIONS }

/**
 * 1-to-1 Nothing OS Weather App:
 * - Hero dot-matrix temp + High/Low + central DotMatrixWeatherIcon
 * - Hourly forecast card with curved temperature trend line + rain %
 * - Daily forecast card with 7-day range bars & red indicator tick
 * - Show more 2-col Bento Grid: REALFEEL® white circle, UV rings, Air quality dots,
 *   Visibility cone, Wind compass needle, Humidity cylinder, Pressure MB circle, Sunrise/Sunset arc
 * - Multi-city Locations screen (My location + saved cities)
 */
@Composable
fun NothingWeatherOverlay(
    settings: LauncherSettings,
    prefs: LauncherPrefs,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = NothingTheme.colors
    val scope = rememberCoroutineScope()
    val snapshot by WeatherRepository.weather.collectAsStateWithLifecycle()
    val isLoading by WeatherRepository.isLoading.collectAsStateWithLifecycle()
    val error by WeatherRepository.error.collectAsStateWithLifecycle()

    var currentPage by remember { mutableStateOf(WeatherViewPage.MAIN) }
    var showCitySearch by remember { mutableStateOf(false) }
    var showWeatherConfig by remember { mutableStateOf(false) }
    var showMoreExpanded by remember { mutableStateOf(true) }
    var gpsFeedback by remember { mutableStateOf<String?>(null) }

    val locPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            gpsFeedback = null
            prefs.setWeatherUseGps(true)
            currentPage = WeatherViewPage.MAIN
            scope.launch {
                WeatherRepository.refresh(
                    city = settings.weatherCity,
                    openWeatherApiKey = settings.openWeatherApiKey,
                    force = true,
                    context = context,
                    useGps = true
                )
            }
        } else {
            gpsFeedback = "Location permission denied. Enable Location in App Settings or enter a city."
        }
    }

    fun triggerGpsWeather() {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) {
            gpsFeedback = null
            prefs.setWeatherUseGps(true)
            currentPage = WeatherViewPage.MAIN
            scope.launch {
                WeatherRepository.refresh(settings.weatherCity, settings.openWeatherApiKey, force = true, context = context, useGps = true)
            }
        } else {
            locPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }
    }

    fun selectCity(cityName: String) {
        val trimmed = cityName.trim()
        if (trimmed.isEmpty()) return
        gpsFeedback = null
        prefs.setWeatherUseGps(false)
        prefs.setWeatherCity(trimmed)
        prefs.addSavedWeatherCity(trimmed)
        currentPage = WeatherViewPage.MAIN
        scope.launch {
            WeatherRepository.refresh(trimmed, settings.openWeatherApiKey, force = true, context = context, useGps = false)
        }
    }

    LaunchedEffect(settings.weatherCity, settings.openWeatherApiKey, settings.weatherUseGps) {
        WeatherRepository.refresh(
            city = settings.weatherCity,
            openWeatherApiKey = settings.openWeatherApiKey,
            context = context,
            useGps = settings.weatherUseGps
        )
    }

    BackHandler {
        when {
            showCitySearch -> showCitySearch = false
            showWeatherConfig -> showWeatherConfig = false
            currentPage == WeatherViewPage.LOCATIONS -> currentPage = WeatherViewPage.MAIN
            else -> onBack()
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                val forward = targetState == WeatherViewPage.LOCATIONS
                (slideInHorizontally(tween(240)) { if (forward) it / 5 else -it / 5 } + fadeIn(tween(200)))
                    .togetherWith(slideOutHorizontally(tween(200)) { if (forward) -it / 6 else it / 6 } + fadeOut(tween(170)))
            },
            label = "weather_page",
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
        ) { page ->
            when (page) {
                WeatherViewPage.LOCATIONS -> {
                    WeatherLocationsScreen(
                        settings = settings,
                        activeSnapshot = snapshot,
                        onBack = { currentPage = WeatherViewPage.MAIN },
                        onUseGps = { triggerGpsWeather() },
                        onSelectCity = { selectCity(it) },
                        onRemoveCity = { prefs.removeSavedWeatherCity(it) }
                    )
                }

                WeatherViewPage.MAIN -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxSize()
                            .systemBarsPadding()
                            .padding(horizontal = 20.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Top bar: Back + Locations Menu | City Name | Refresh + Settings
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconCircleBtn(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
                                IconCircleBtn(Icons.Default.Menu, "Locations") { currentPage = WeatherViewPage.LOCATIONS }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { currentPage = WeatherViewPage.LOCATIONS }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NearMe,
                                    contentDescription = null,
                                    tint = if (settings.weatherUseGps) colors.red else colors.onSurface,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = (snapshot?.city ?: settings.weatherCity.ifBlank { "Set Location" }),
                                    color = colors.onSurface,
                                    fontSize = 15.sp,
                                    fontFamily = NothingSansFont,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                IconCircleBtn(Icons.Default.Refresh, "Refresh") {
                                    if (settings.weatherUseGps || settings.weatherCity.isNotBlank()) {
                                        scope.launch {
                                            WeatherRepository.refresh(
                                                settings.weatherCity,
                                                settings.openWeatherApiKey,
                                                force = true,
                                                context = context,
                                                useGps = settings.weatherUseGps
                                            )
                                        }
                                    }
                                }
                                IconCircleBtn(Icons.Default.Settings, "Weather settings") { showWeatherConfig = true }
                            }
                        }

                        val needsLocationSetup = !settings.weatherUseGps && settings.weatherCity.isBlank()
                        if (needsLocationSetup) {
                            Spacer(Modifier.height(48.dp))
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(colors.surface)
                                    .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(28.dp)) else Modifier)
                                    .padding(horizontal = 24.dp, vertical = 32.dp)
                            ) {
                                DotMatrixWeatherIcon(WeatherCondition.PARTLY_CLOUDY, 78.dp, colors.onSurface, colors.red)
                                Spacer(Modifier.height(20.dp))
                                Text(
                                    text = "SET WEATHER LOCATION",
                                    color = colors.onSurface,
                                    fontSize = 15.sp,
                                    fontFamily = NothingDotFont,
                                    letterSpacing = 1.6.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Allow live GPS location or search your city for accurate local forecast.",
                                    color = colors.muted,
                                    fontSize = 13.sp,
                                    fontFamily = NothingSansFont,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(24.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(colors.red)
                                            .clickable { triggerGpsWeather() }
                                            .padding(vertical = 13.dp)
                                    ) {
                                        Text("USE GPS", color = Color.White, fontSize = 12.sp, fontFamily = NothingDotFont, letterSpacing = 1.2.sp)
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(colors.surfaceElevated)
                                            .clickable { showCitySearch = true }
                                            .padding(vertical = 13.dp)
                                    ) {
                                        Text("ENTER CITY", color = colors.onSurface, fontSize = 12.sp, fontFamily = NothingDotFont, letterSpacing = 1.2.sp)
                                    }
                                }
                                if (!gpsFeedback.isNullOrBlank()) {
                                    Spacer(Modifier.height(14.dp))
                                    Text(
                                        text = gpsFeedback!!,
                                        color = colors.red,
                                        fontSize = 12.sp,
                                        fontFamily = NothingSansFont,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    TextButton(onClick = {
                                        try {
                                            context.startActivity(
                                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.parse("package:${context.packageName}")
                                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                                }
                                            )
                                        } catch (_: Exception) {
                                        }
                                    }) {
                                        Text("OPEN APP SETTINGS", color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingDotFont)
                                    }
                                }
                            }
                        } else if (isLoading && snapshot == null) {
                            Spacer(Modifier.height(80.dp))
                            Text("LOADING WEATHER...", color = colors.muted, fontSize = 12.sp, fontFamily = NothingDotFont, letterSpacing = 1.6.sp)
                        } else if (error != null && snapshot == null) {
                            Spacer(Modifier.height(60.dp))
                            Text(error!!, color = colors.red, fontSize = 13.sp, fontFamily = NothingSansFont, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { triggerGpsWeather() }) {
                                    Text("USE GPS", color = colors.red, fontFamily = NothingDotFont)
                                }
                                TextButton(onClick = { showCitySearch = true }) {
                                    Text("CHANGE CITY", color = colors.onSurface, fontFamily = NothingDotFont)
                                }
                            }
                        } else {
                            val w = snapshot
                            if (w != null) {
                                Spacer(Modifier.height(8.dp))

                                // Hero Row: Left dot-matrix Temp | Right Condition + Low/High
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${WeatherRepository.formatTemp(w.tempC, settings.weatherUseFahrenheit)}${if (settings.weatherUseFahrenheit) "F" else "C"}",
                                        color = colors.onSurface,
                                        fontSize = 50.sp,
                                        fontFamily = NothingDotFont,
                                        letterSpacing = 1.sp
                                    )
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = w.conditionText.lowercase().replaceFirstChar { it.uppercase() },
                                            color = colors.onSurface,
                                            fontSize = 15.sp,
                                            fontFamily = NothingSansFont,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "↓ ${WeatherRepository.formatTemp(w.lowC, settings.weatherUseFahrenheit)}",
                                                color = colors.muted,
                                                fontSize = 13.sp,
                                                fontFamily = NothingSansFont
                                            )
                                            Text(
                                                text = "↑",
                                                color = colors.red,
                                                fontSize = 13.sp,
                                                fontFamily = NothingSansFont,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = WeatherRepository.formatTemp(w.highC, settings.weatherUseFahrenheit),
                                                color = colors.onSurface,
                                                fontSize = 13.sp,
                                                fontFamily = NothingSansFont
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(26.dp))

                                // Central Iconic Dot-Matrix Weather Illustration
                                DotMatrixWeatherIcon(
                                    condition = w.condition,
                                    size = 138.dp,
                                    dotColor = colors.onSurface,
                                    accentColor = colors.red
                                )

                                Spacer(Modifier.height(26.dp))

                                if (!w.alertText.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(colors.surface)
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Icon(Icons.Default.WarningAmber, null, tint = colors.red, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = w.alertText,
                                            color = colors.onSurface,
                                            fontSize = 10.sp,
                                            fontFamily = NothingDotFont,
                                            letterSpacing = 1.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.height(14.dp))
                                }

                                // 1. Hourly forecast card with curved trend line (matching screenshot 1)
                                if (w.hourly.isNotEmpty()) {
                                    HourlyForecastGraphCard(
                                        hourly = w.hourly,
                                        useFahrenheit = settings.weatherUseFahrenheit
                                    )
                                    Spacer(Modifier.height(14.dp))
                                }

                                // 2. Daily forecast card with range bars + red tick (matching screenshot 1)
                                if (w.daily.isNotEmpty()) {
                                    DailyForecastRangeCard(
                                        snapshot = w,
                                        useFahrenheit = settings.weatherUseFahrenheit
                                    )
                                    Spacer(Modifier.height(18.dp))
                                }

                                // 3. Show more header + 2-col Bento Grid (matching screenshot 3)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { showMoreExpanded = !showMoreExpanded }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Show more",
                                        color = colors.muted,
                                        fontSize = 13.sp,
                                        fontFamily = NothingSansFont
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Toggle details",
                                        tint = colors.muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                if (showMoreExpanded) {
                                    Spacer(Modifier.height(10.dp))
                                    WeatherDetailsBentoGrid(
                                        w = w,
                                        useFahrenheit = settings.weatherUseFahrenheit
                                    )
                                }

                                Spacer(Modifier.height(22.dp))
                                Text(
                                    text = "WEATHER DATA PROVIDED BY ${w.sourceLabel}",
                                    color = colors.muted.copy(alpha = 0.65f),
                                    fontSize = 9.sp,
                                    fontFamily = NothingDotFont,
                                    letterSpacing = 1.4.sp,
                                    modifier = Modifier.padding(bottom = 28.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCitySearch) {
        var cityInput by remember { mutableStateOf(settings.weatherCity) }
        Dialog(onDismissRequest = { showCitySearch = false }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, colors.hairline, RoundedCornerShape(26.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("CITY", color = colors.onSurface, fontSize = 17.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    BasicTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        singleLine = true,
                        cursorBrush = SolidColor(colors.red),
                        textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceElevated)
                            .padding(14.dp),
                        decorationBox = { inner ->
                            if (cityInput.isEmpty()) Text("Enter city name (e.g. London, Tokyo)", color = colors.muted, fontSize = 13.sp)
                            inner()
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { showCitySearch = false }) { Text("Cancel", color = colors.muted) }
                        TextButton(onClick = {
                            val trimmed = cityInput.trim()
                            if (trimmed.isNotEmpty()) {
                                showCitySearch = false
                                selectCity(trimmed)
                            }
                        }) { Text("Save", color = colors.red, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }

    if (showWeatherConfig) {
        var apiKeyInput by remember { mutableStateOf(settings.openWeatherApiKey) }
        Dialog(onDismissRequest = { showWeatherConfig = false }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, colors.hairline, RoundedCornerShape(26.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("WEATHER SETTINGS", color = colors.onSurface, fontSize = 16.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Text("Temperature unit", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(false to "Celsius (°C)", true to "Fahrenheit (°F)").forEach { (isF, label) ->
                            val active = settings.weatherUseFahrenheit == isF
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (active) colors.red else colors.surfaceElevated)
                                    .clickable { prefs.setWeatherUseFahrenheit(isF) }
                                    .padding(vertical = 10.dp)
                            ) {
                                Text(label, color = if (active) colors.onRed else colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont)
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("OpenWeatherMap API Key (optional)", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                    Text("Leave blank to use built-in zero-key live weather", color = colors.muted.copy(alpha = 0.7f), fontSize = 10.sp, fontFamily = NothingSansFont)
                    Spacer(Modifier.height(6.dp))
                    BasicTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        singleLine = true,
                        cursorBrush = SolidColor(colors.red),
                        textStyle = TextStyle(color = colors.onSurface, fontSize = 13.sp, fontFamily = NothingSansFont),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceElevated)
                            .padding(12.dp),
                        decorationBox = { inner ->
                            if (apiKeyInput.isEmpty()) Text("Optional API key", color = colors.muted, fontSize = 12.sp)
                            inner()
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { showWeatherConfig = false }) { Text("Cancel", color = colors.muted) }
                        TextButton(onClick = {
                            prefs.setOpenWeatherApiKey(apiKeyInput)
                            showWeatherConfig = false
                            scope.launch { WeatherRepository.refresh(settings.weatherCity, apiKeyInput, force = true, context = context, useGps = settings.weatherUseGps) }
                        }) { Text("Save", color = colors.red, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherLocationsScreen(
    settings: LauncherSettings,
    activeSnapshot: WeatherSnapshot?,
    onBack: () -> Unit,
    onUseGps: () -> Unit,
    onSelectCity: (String) -> Unit,
    onRemoveCity: (String) -> Unit
) {
    val colors = NothingTheme.colors
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(12.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.surface)
                .clickable { onBack() }
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = colors.onSurface, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Locations",
            color = colors.onSurface,
            fontSize = 32.sp,
            fontFamily = NothingHeaderFont
        )
        Spacer(Modifier.height(16.dp))

        // Search city pill (matching screenshot 2)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surface)
                .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(24.dp)) else Modifier)
                .padding(horizontal = 16.dp)
        ) {
            Icon(Icons.Default.Search, null, tint = colors.muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    cursorBrush = SolidColor(colors.red),
                    textStyle = TextStyle(color = colors.onSurface, fontSize = 14.sp, fontFamily = NothingSansFont),
                    modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        if (query.isEmpty()) Text("Search city", color = colors.muted, fontSize = 14.sp, fontFamily = NothingSansFont)
                        inner()
                    }
                )
            }
            if (query.trim().isNotEmpty()) {
                TextButton(onClick = {
                    val city = query.trim()
                    query = ""
                    onSelectCity(city)
                }) {
                    Text("ADD", color = colors.red, fontSize = 11.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Saved / GPS cards container
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surface)
                .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(24.dp)) else Modifier)
        ) {
            // My location (GPS) row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onUseGps() }
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                DotMatrixWeatherIcon(
                    condition = if (settings.weatherUseGps && activeSnapshot != null) activeSnapshot.condition else WeatherCondition.CLEAR,
                    size = 30.dp,
                    dotColor = if (settings.weatherUseGps) colors.red else colors.onSurface,
                    accentColor = colors.red
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My location",
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (settings.weatherUseGps && activeSnapshot != null) "${activeSnapshot.city} | ${activeSnapshot.conditionText.lowercase().replaceFirstChar { it.uppercase() }}" else "Tap to use GPS",
                        color = colors.muted,
                        fontSize = 12.sp,
                        fontFamily = NothingSansFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (settings.weatherUseGps && activeSnapshot != null) {
                    Text(
                        text = WeatherRepository.formatTemp(activeSnapshot.tempC, settings.weatherUseFahrenheit),
                        color = colors.onSurface,
                        fontSize = 22.sp,
                        fontFamily = NothingDotFont
                    )
                } else {
                    Icon(Icons.Default.MyLocation, null, tint = colors.red, modifier = Modifier.size(18.dp))
                }
            }

            val cities = remember(settings.weatherSavedCities, settings.weatherCity) {
                val base = settings.weatherSavedCities.toMutableList()
                if (settings.weatherCity.isNotBlank() && base.none { it.equals(settings.weatherCity, ignoreCase = true) }) {
                    base.add(0, settings.weatherCity)
                }
                base
            }

            cities.forEach { city ->
                HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                val isCurrent = !settings.weatherUseGps && activeSnapshot?.city?.equals(city, ignoreCase = true) == true
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectCity(city) }
                        .padding(horizontal = 18.dp, vertical = 15.dp)
                ) {
                    DotMatrixWeatherIcon(
                        condition = if (isCurrent && activeSnapshot != null) activeSnapshot.condition else WeatherCondition.PARTLY_CLOUDY,
                        size = 30.dp,
                        dotColor = if (isCurrent) colors.red else colors.onSurface,
                        accentColor = colors.red
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = city,
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontFamily = NothingSansFont,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (isCurrent && activeSnapshot != null) activeSnapshot.conditionText.lowercase().replaceFirstChar { it.uppercase() } else "Saved city",
                            color = colors.muted,
                            fontSize = 12.sp,
                            fontFamily = NothingSansFont
                        )
                    }
                    if (isCurrent && activeSnapshot != null) {
                        Text(
                            text = WeatherRepository.formatTemp(activeSnapshot.tempC, settings.weatherUseFahrenheit),
                            color = colors.onSurface,
                            fontSize = 22.sp,
                            fontFamily = NothingDotFont
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove city",
                        tint = colors.muted,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onRemoveCity(city) }
                    )
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun HourlyForecastGraphCard(
    hourly: List<HourlyForecastItem>,
    useFahrenheit: Boolean
) {
    val colors = NothingTheme.colors
    val displayItems = remember(hourly) { hourly.take(7) }
    val minT = remember(displayItems) { displayItems.minOfOrNull { it.tempC } ?: 0 }
    val maxT = remember(displayItems) { displayItems.maxOfOrNull { it.tempC } ?: 1 }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(24.dp)) else Modifier)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Hourly forecast",
                color = colors.onSurface,
                fontSize = 14.sp,
                fontFamily = NothingSansFont,
                fontWeight = FontWeight.Medium
            )
            Icon(Icons.Default.NorthEast, null, tint = colors.muted, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(14.dp))

        // Top row: temp, icon, rain %
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            displayItems.forEach { item ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = WeatherRepository.formatTemp(item.tempC, useFahrenheit),
                        color = colors.onSurface,
                        fontSize = 13.sp,
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    DotMatrixWeatherIcon(item.condition, 24.dp, colors.onSurface, colors.red)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (item.rainChancePct > 0) "${item.rainChancePct}%" else " ",
                        color = colors.muted,
                        fontSize = 9.sp,
                        fontFamily = NothingDotFont
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Smooth curved temperature line + vertical stems
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            if (displayItems.size >= 2) {
                val n = displayItems.size
                val colW = size.width / n
                val span = (maxT - minT).coerceAtLeast(1).toFloat()
                val pts = displayItems.mapIndexed { idx, item ->
                    val x = colW * idx + colW / 2f
                    val norm = (item.tempC - minT) / span
                    val y = size.height * (0.72f - norm * 0.52f)
                    Offset(x, y)
                }
                pts.forEach { pt ->
                    drawLine(
                        color = colors.onSurface.copy(alpha = 0.14f),
                        start = pt,
                        end = Offset(pt.x, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                val path = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 0 until pts.size - 1) {
                        val p0 = pts[i]
                        val p1 = pts[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }
                drawPath(path, color = colors.onSurface.copy(alpha = 0.65f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(colors.red, radius = 3.dp.toPx(), center = pts.first())
            }
        }

        Spacer(Modifier.height(6.dp))

        // Bottom time labels
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            displayItems.forEach { item ->
                Text(
                    text = item.hourLabel.lowercase(),
                    color = if (item.hourLabel == "NOW") colors.onSurface else colors.muted,
                    fontSize = 10.sp,
                    fontFamily = NothingSansFont,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DailyForecastRangeCard(
    snapshot: WeatherSnapshot,
    useFahrenheit: Boolean
) {
    val colors = NothingTheme.colors
    val weekMin = remember(snapshot.daily) { snapshot.daily.minOfOrNull { it.lowC } ?: 0 }
    val weekMax = remember(snapshot.daily) { snapshot.daily.maxOfOrNull { it.highC } ?: 1 }
    val weekSpan = (weekMax - weekMin).coerceAtLeast(1).toFloat()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(24.dp)) else Modifier)
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Daily forecast",
                color = colors.onSurface,
                fontSize = 14.sp,
                fontFamily = NothingSansFont,
                fontWeight = FontWeight.Medium
            )
            Icon(Icons.Default.NorthEast, null, tint = colors.muted, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(12.dp))

        snapshot.daily.forEachIndexed { idx, day ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = day.dayLabel.lowercase().replaceFirstChar { it.uppercase() },
                    color = if (idx == 0) colors.onSurface else colors.muted,
                    fontSize = 13.sp,
                    fontFamily = NothingSansFont,
                    modifier = Modifier.width(56.dp)
                )
                DotMatrixWeatherIcon(day.condition, 22.dp, colors.onSurface, colors.red)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = WeatherRepository.formatTemp(day.lowC, useFahrenheit),
                    color = colors.muted,
                    fontSize = 13.sp,
                    fontFamily = NothingSansFont,
                    modifier = Modifier.width(34.dp)
                )
                // Horizontal temperature range bar with red tick
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(12.dp)
                        .padding(horizontal = 6.dp)
                ) {
                    val cy = size.height / 2f
                    drawLine(
                        color = colors.onSurface.copy(alpha = 0.16f),
                        start = Offset(0f, cy),
                        end = Offset(size.width, cy),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    val startF = ((day.lowC - weekMin) / weekSpan).coerceIn(0f, 1f)
                    val endF = ((day.highC - weekMin) / weekSpan).coerceIn(startF, 1f)
                    drawLine(
                        color = colors.onSurface.copy(alpha = 0.85f),
                        start = Offset(size.width * startF, cy),
                        end = Offset(size.width * endF, cy),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    if (idx == 0) {
                        val curF = ((snapshot.tempC - weekMin) / weekSpan).coerceIn(0f, 1f)
                        val cx = size.width * curF
                        drawLine(
                            color = colors.red,
                            start = Offset(cx, 1.dp.toPx()),
                            end = Offset(cx, size.height - 1.dp.toPx()),
                            strokeWidth = 2.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
                Text(
                    text = WeatherRepository.formatTemp(day.highC, useFahrenheit),
                    color = colors.onSurface,
                    fontSize = 13.sp,
                    fontFamily = NothingSansFont,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(34.dp)
                )
            }
        }
    }
}

@Composable
private fun WeatherDetailsBentoGrid(
    w: WeatherSnapshot,
    useFahrenheit: Boolean
) {
    val colors = NothingTheme.colors

    // Row 1: REALFEEL® white circle + UV index card
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .sizeIn(maxWidth = 152.dp, maxHeight = 152.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(colors.onSurface)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "REALFEEL®",
                        color = colors.background.copy(alpha = 0.72f),
                        fontSize = 10.sp,
                        fontFamily = NothingSansFont,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = WeatherRepository.formatTemp(w.feelsLikeC, useFahrenheit),
                        color = colors.background,
                        fontSize = 36.sp,
                        fontFamily = NothingDotFont
                    )
                }
            }
        }

        BentoStatCard(
            title = "UV index",
            subtitle = "${w.uvIndex} · ${if (w.uvIndex <= 2) "Low" else if (w.uvIndex <= 5) "Moderate" else "High"}",
            modifier = Modifier.weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rings = 4
                for (i in 0 until rings) {
                    val scale = 0.48f + i * 0.14f
                    val ew = size.width * scale
                    val eh = size.height * (scale * 0.72f)
                    drawOval(
                        color = colors.onSurface.copy(alpha = 0.25f + i * 0.2f),
                        topLeft = Offset((size.width - ew) / 2f, size.height - eh - i * 4.dp.toPx()),
                        size = Size(ew, eh),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))

    // Row 2: Air quality dot grid + Visibility cone
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        BentoStatCard(
            title = "Air quality",
            subtitle = "${w.aqi} · ${w.aqiLabel.lowercase().replaceFirstChar { it.uppercase() }}",
            modifier = Modifier.weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cols = 9
                val rows = 5
                val activeCols = ((w.aqi / 100f) * cols).roundToInt().coerceIn(2, cols)
                val stepX = size.width / (cols + 1)
                val stepY = size.height / (rows + 1)
                for (r in 1..rows) {
                    for (c in 1..cols) {
                        val active = c <= activeCols
                        drawCircle(
                            color = if (active) colors.onSurface else colors.onSurface.copy(alpha = 0.18f),
                            radius = if (active) 2.2.dp.toPx() else 1.5.dp.toPx(),
                            center = Offset(c * stepX, r * stepY)
                        )
                    }
                }
            }
        }

        BentoStatCard(
            title = "Visibility",
            subtitle = "${w.visibilityKm} km · ${if (w.visibilityKm >= 8) "Clear" else if (w.visibilityKm >= 4) "Fair" else "Poor"}",
            modifier = Modifier.weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val origin = Offset(6.dp.toPx(), size.height / 2f)
                val maxR = size.width - 14.dp.toPx()
                drawLine(colors.onSurface.copy(alpha = 0.5f), origin, Offset(origin.x + maxR, origin.y - 26.dp.toPx()), 1.2.dp.toPx())
                drawLine(colors.onSurface.copy(alpha = 0.5f), origin, Offset(origin.x + maxR, origin.y + 26.dp.toPx()), 1.2.dp.toPx())
                val ratio = (w.visibilityKm / 12f).coerceIn(0.2f, 1f)
                for (i in 1..4) {
                    val f = i / 4f
                    val isRed = kotlin.math.abs(f - ratio) < 0.18f
                    drawArc(
                        color = if (isRed) colors.red else colors.onSurface.copy(alpha = 0.55f),
                        startAngle = -24f,
                        sweepAngle = 48f,
                        useCenter = false,
                        topLeft = Offset(origin.x - maxR * f, origin.y - maxR * f),
                        size = Size(maxR * f * 2f, maxR * f * 2f),
                        style = Stroke(width = if (isRed) 1.8.dp.toPx() else 1.1.dp.toPx())
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))

    // Row 3: Wind speed compass + Humidity cylinder
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        BentoStatCard(
            title = "Wind speed",
            subtitle = "${w.windKmh} km/h · Gust ${w.windGustKmh}",
            modifier = Modifier.weight(1f)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.size(68.dp)) {
                    val r = size.minDimension / 2f - 4.dp.toPx()
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(colors.onSurface.copy(alpha = 0.65f), r, center, style = Stroke(1.3.dp.toPx()))
                    val angleDeg = when (w.windDir) {
                        "N" -> -90.0
                        "NE" -> -45.0
                        "E" -> 0.0
                        "SE" -> 45.0
                        "S" -> 90.0
                        "SW" -> 135.0
                        "W" -> 180.0
                        else -> -135.0
                    }
                    val rad = Math.toRadians(angleDeg)
                    drawLine(
                        color = colors.red,
                        start = center,
                        end = Offset(center.x + (r * cos(rad)).toFloat(), center.y + (r * sin(rad)).toFloat()),
                        strokeWidth = 1.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                Text(
                    text = w.windDir,
                    color = colors.red,
                    fontSize = 10.sp,
                    fontFamily = NothingDotFont,
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 4.dp, bottom = 2.dp)
                )
            }
        }

        BentoStatCard(
            title = "Humidity",
            subtitle = "${w.humidityPct}% · Clouds ${w.cloudCoverPct}%",
            modifier = Modifier.weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cw = 48.dp.toPx()
                val ch = 56.dp.toPx()
                val left = (size.width - cw) / 2f
                val top = (size.height - ch) / 2f
                val ellH = 12.dp.toPx()
                drawOval(colors.onSurface.copy(alpha = 0.55f), Offset(left, top), Size(cw, ellH), style = Stroke(1.2.dp.toPx()))
                drawOval(colors.onSurface.copy(alpha = 0.55f), Offset(left, top + ch - ellH), Size(cw, ellH), style = Stroke(1.2.dp.toPx()))
                drawLine(colors.onSurface.copy(alpha = 0.55f), Offset(left, top + ellH / 2f), Offset(left, top + ch - ellH / 2f), 1.2.dp.toPx())
                drawLine(colors.onSurface.copy(alpha = 0.55f), Offset(left + cw, top + ellH / 2f), Offset(left + cw, top + ch - ellH / 2f), 1.2.dp.toPx())
                val fillY = top + ch - ellH / 2f - (ch - ellH) * (w.humidityPct / 100f).coerceIn(0.05f, 0.95f)
                drawOval(colors.red, Offset(left, fillY - ellH / 2f), Size(cw, ellH), style = Stroke(1.5.dp.toPx()))
            }
        }
    }

    Spacer(Modifier.height(12.dp))

    // Row 4: Pressure MB dark circle + Sunrise & Sunset sine arc
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(1f)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .sizeIn(maxWidth = 152.dp, maxHeight = 152.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, CircleShape) else Modifier)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension / 2f
                    val angle = ((w.pressureHpa - 960) / 80f).coerceIn(0f, 1f) * 240f + 150f
                    val rad = Math.toRadians(angle.toDouble())
                    for (deg in listOf(0, 90, 180, 270)) {
                        val dRad = Math.toRadians(deg.toDouble())
                        drawCircle(
                            colors.muted.copy(alpha = 0.45f),
                            1.5.dp.toPx(),
                            Offset(center.x + (r * cos(dRad)).toFloat(), center.y + (r * sin(dRad)).toFloat())
                        )
                    }
                    drawCircle(
                        colors.onSurface,
                        4.5.dp.toPx(),
                        Offset(center.x + (r * cos(rad)).toFloat(), center.y + (r * sin(rad)).toFloat())
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${w.pressureHpa}",
                        color = colors.onSurface,
                        fontSize = 22.sp,
                        fontFamily = NothingDotFont
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "MB",
                        color = colors.muted,
                        fontSize = 10.sp,
                        fontFamily = NothingSansFont
                    )
                }
            }
        }

        BentoStatCard(
            title = "Sunrise & Sunset",
            subtitle = "Daylight cycle",
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Canvas(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val midY = size.height * 0.56f
                    drawLine(
                        color = colors.muted.copy(alpha = 0.4f),
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                    val path = Path()
                    val steps = 40
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        val x = size.width * t
                        val y = midY - sin(t * PI).toFloat() * (size.height * 0.36f)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, colors.onSurface.copy(alpha = 0.7f), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
                    val sunX = size.width * 0.62f
                    val sunY = midY - sin(0.62 * PI).toFloat() * (size.height * 0.36f)
                    drawCircle(colors.red, 4.dp.toPx(), Offset(sunX, sunY))
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(w.sunrise, color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingSansFont)
                    Text(w.sunset, color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingSansFont)
                }
            }
        }
    }
}

@Composable
private fun BentoStatCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    graphic: @Composable () -> Unit
) {
    val colors = NothingTheme.colors
    Column(
        modifier = modifier
            .height(152.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(24.dp)) else Modifier)
            .padding(14.dp)
    ) {
        Text(title, color = colors.onSurface, fontSize = 13.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium, maxLines = 1)
        Text(subtitle, color = colors.muted, fontSize = 11.sp, fontFamily = NothingSansFont, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            graphic()
        }
    }
}

@Composable
private fun IconCircleBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit
) {
    val colors = NothingTheme.colors
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable { onClick() }
    ) {
        Icon(icon, desc, tint = colors.onSurface, modifier = Modifier.size(20.dp))
    }
}

/**
 * Reusable authentic Nothing OS dot-matrix weather icon (Sun, Cloud, Rain, Storm, Snow, Fog).
 */
@Composable
fun DotMatrixWeatherIcon(
    condition: WeatherCondition,
    size: Dp,
    dotColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val m = this.size.minDimension

        when (condition) {
            WeatherCondition.CLEAR -> {
                val step = m * 0.115f
                val r = m * 0.048f
                for (row in -2..2) {
                    for (col in -2..2) {
                        if (kotlin.math.abs(row) == 2 && kotlin.math.abs(col) == 2) continue
                        drawCircle(dotColor, r, Offset(cx + col * step, cy + row * step))
                    }
                }
                val rayR = m * 0.42f
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    drawCircle(dotColor.copy(alpha = 0.45f), r * 0.85f, Offset(cx + (rayR * cos(a)).toFloat(), cy + (rayR * sin(a)).toFloat()))
                }
            }

            WeatherCondition.PARTLY_CLOUDY -> {
                val r = m * 0.048f
                val sx = cx + m * 0.16f
                val sy = cy - m * 0.16f
                drawCircle(accentColor, r * 1.4f, Offset(sx, sy))
                for (i in 0 until 6) {
                    val a = Math.toRadians(i * 60.0)
                    drawCircle(dotColor.copy(alpha = 0.55f), r * 0.7f, Offset(sx + (m * 0.18f * cos(a)).toFloat(), sy + (m * 0.18f * sin(a)).toFloat()))
                }
                val step = m * 0.11f
                val cloudPts = listOf(
                    -2 to 1, -1 to 1, 0 to 1, 1 to 1,
                    -2 to 0, -1 to 0, 0 to 0, 1 to 0,
                    -1 to -1, 0 to -1
                )
                cloudPts.forEach { (c, rw) ->
                    drawCircle(dotColor, r, Offset(cx + c * step, cy + m * 0.08f + rw * step))
                }
            }

            WeatherCondition.CLOUDY, WeatherCondition.FOG -> {
                val r = m * 0.052f
                val step = m * 0.12f
                val pts = listOf(
                    -2 to 1, -1 to 1, 0 to 1, 1 to 1, 2 to 1,
                    -2 to 0, -1 to 0, 0 to 0, 1 to 0, 2 to 0,
                    -1 to -1, 0 to -1, 1 to -1
                )
                val alpha = if (condition == WeatherCondition.FOG) 0.65f else 1f
                pts.forEach { (c, rw) ->
                    drawCircle(dotColor.copy(alpha = alpha), r, Offset(cx + c * step, cy + rw * step))
                }
            }

            WeatherCondition.RAIN, WeatherCondition.STORM, WeatherCondition.SNOW -> {
                val r = m * 0.048f
                val step = m * 0.115f
                val cloudPts = listOf(
                    -2 to 0, -1 to 0, 0 to 0, 1 to 0, 2 to 0,
                    -1 to -1, 0 to -1, 1 to -1
                )
                cloudPts.forEach { (c, rw) ->
                    drawCircle(dotColor, r, Offset(cx + c * step, cy - m * 0.08f + rw * step))
                }
                val dropColor = if (condition == WeatherCondition.STORM) accentColor else dotColor.copy(alpha = 0.72f)
                listOf(-1.5f, -0.5f, 0.5f, 1.5f).forEachIndexed { i, col ->
                    val yOff = if (i % 2 == 0) 0.16f else 0.28f
                    drawCircle(dropColor, r * 0.85f, Offset(cx + col * step, cy + m * yOff))
                }
            }
        }
    }
}
