package com.pk3ju.nothinglauncher.ui.components

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pk3ju.nothinglauncher.data.EssentialSpaceRepository
import com.pk3ju.nothinglauncher.data.SafeIntents
import com.pk3ju.nothinglauncher.data.WeatherCondition
import com.pk3ju.nothinglauncher.data.WeatherRepository
import com.pk3ju.nothinglauncher.ui.screens.DotMatrixWeatherIcon
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sqrt

// 51. WEATHER_CARD (adapts from 1x1 compact, 2x1 pill, to 2x2+ full card)
@Composable
fun WeatherCardWidget(onOpenWeather: () -> Unit) {
    val c = NothingTheme.colors
    val weather by WeatherRepository.weather.collectAsState()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(c.surface)
            .then(if (c.isLight) Modifier.border(1.dp, c.hairline, RoundedCornerShape(26.dp)) else Modifier)
            .clickable(onClick = onOpenWeather)
            .padding(12.dp)
    ) {
        val compactSquare = maxWidth < 120.dp && maxHeight < 120.dp
        val compactStrip = maxHeight < 115.dp && maxWidth >= 120.dp

        if (compactSquare) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize()
            ) {
                DotMatrixWeatherIcon(
                    condition = weather?.condition ?: WeatherCondition.PARTLY_CLOUDY,
                    size = 30.dp,
                    dotColor = c.onSurface,
                    accentColor = NothingPalette.Red
                )
                Text(
                    text = weather?.let { "${it.tempC}°" } ?: "--°",
                    color = c.onSurface,
                    fontSize = 18.sp,
                    fontFamily = NothingDotFont,
                    fontWeight = FontWeight.Bold
                )
            }
        } else if (compactStrip) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DotMatrixWeatherIcon(
                        condition = weather?.condition ?: WeatherCondition.PARTLY_CLOUDY,
                        size = 34.dp,
                        dotColor = c.onSurface,
                        accentColor = NothingPalette.Red
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = weather?.let { "${it.tempC}°" } ?: "--°",
                            color = c.onSurface,
                            fontSize = 22.sp,
                            fontFamily = NothingDotFont,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = weather?.conditionText ?: "Tap to load",
                            color = c.muted,
                            fontSize = 10.sp,
                            fontFamily = NothingSansFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = (weather?.city ?: "WEATHER").uppercase(),
                    color = c.muted,
                    fontSize = 9.sp,
                    fontFamily = NothingDotFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = (weather?.city ?: "WEATHER").uppercase(),
                        color = c.muted,
                        fontSize = 10.sp,
                        fontFamily = NothingDotFont,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(Modifier.size(6.dp).clip(CircleShape).background(NothingPalette.Red))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = weather?.let { "${it.tempC}°" } ?: "--°",
                        color = c.onSurface,
                        fontSize = 36.sp,
                        fontFamily = NothingDotFont,
                        fontWeight = FontWeight.Bold
                    )
                    DotMatrixWeatherIcon(
                        condition = weather?.condition ?: WeatherCondition.PARTLY_CLOUDY,
                        size = 44.dp,
                        dotColor = c.onSurface,
                        accentColor = NothingPalette.Red
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = weather?.conditionText ?: "Tap for forecast",
                        color = c.onSurface,
                        fontSize = 12.sp,
                        fontFamily = NothingSansFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (weather != null) {
                        Text(
                            text = "${weather!!.highC}°/${weather!!.lowC}°",
                            color = c.muted,
                            fontSize = 11.sp,
                            fontFamily = NothingDotFont
                        )
                    }
                }
            }
        }
    }
}

// 52. WEATHER_FORECAST (4-day / 5-day Nothing forecast strip)
@Composable
fun WeatherForecastWidget(onOpenWeather: () -> Unit) {
    val c = NothingTheme.colors
    val weather by WeatherRepository.weather.collectAsState()

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(c.surface)
            .then(if (c.isLight) Modifier.border(1.dp, c.hairline, RoundedCornerShape(26.dp)) else Modifier)
            .clickable(onClick = onOpenWeather)
            .padding(14.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "${(weather?.city ?: "FORECAST").uppercase()} · ${weather?.let { "${it.tempC}°" } ?: "--°"}",
                color = c.onSurface,
                fontSize = 11.sp,
                fontFamily = NothingDotFont,
                letterSpacing = 1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(Modifier.size(6.dp).clip(CircleShape).background(NothingPalette.Red))
        }
        val days = weather?.daily?.take(5).orEmpty()
        if (days.isEmpty()) {
            Text(
                text = "Tap to load live forecast",
                color = c.muted,
                fontSize = 12.sp,
                fontFamily = NothingSansFont
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                days.forEach { d ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(d.dayLabel.take(3).uppercase(), color = c.muted, fontSize = 9.sp, fontFamily = NothingDotFont)
                        Spacer(Modifier.height(4.dp))
                        DotMatrixWeatherIcon(
                            condition = d.condition,
                            size = 20.dp,
                            dotColor = c.onSurface,
                            accentColor = NothingPalette.Red
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("${d.highC}°", color = c.onSurface, fontSize = 11.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// 53. ESSENTIAL_TODAY (Live Essential Space memories & upcoming tasks)
@Composable
fun EssentialTodayWidget(onOpenEssential: () -> Unit) {
    val c = NothingTheme.colors
    val entries by EssentialSpaceRepository.entries.collectAsState()
    val pending = remember(entries) { entries.filter { !it.completed } }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(c.surface)
            .then(if (c.isLight) Modifier.border(1.dp, c.hairline, RoundedCornerShape(26.dp)) else Modifier)
            .clickable(onClick = onOpenEssential)
            .padding(14.dp)
    ) {
        val compact = maxWidth < 120.dp
        val isTall = maxHeight >= 130.dp
        val isNarrow = maxWidth < 210.dp
        if (compact) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(Icons.Default.AutoAwesome, "Essential", tint = NothingPalette.Red, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${pending.size}",
                    color = c.onSurface,
                    fontSize = 22.sp,
                    fontFamily = NothingDotFont,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        } else {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(NothingPalette.Red))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isNarrow) "ESSENTIAL" else "ESSENTIAL SPACE",
                            color = c.muted,
                            fontSize = 10.sp,
                            fontFamily = NothingDotFont,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(NothingPalette.Red.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${pending.size}",
                            color = NothingPalette.Red,
                            fontSize = 10.sp,
                            fontFamily = NothingDotFont,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                if (pending.isEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "All caught up",
                            color = c.onSurface,
                            fontSize = 14.sp,
                            fontFamily = NothingSansFont,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap to scan or add a task",
                            color = c.muted,
                            fontSize = 11.sp,
                            fontFamily = NothingSansFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    val shown = pending.take(if (isTall) 2 else 1)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                        modifier = Modifier.weight(1f)
                    ) {
                        shown.forEach { item ->
                            Column {
                                Text(
                                    text = item.title,
                                    color = c.onSurface,
                                    fontSize = 13.sp,
                                    fontFamily = NothingSansFont,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = if (isTall && shown.size == 1) 2 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val dateTag = item.dateLabel
                                if (!dateTag.isNullOrBlank()) {
                                    Text(
                                        text = dateTag,
                                        color = NothingPalette.Red,
                                        fontSize = 9.sp,
                                        fontFamily = NothingDotFont,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 54. MOON_PHASE (Astronomical live dot-matrix moon disc)
@Composable
fun MoonPhaseWidget() {
    val c = NothingTheme.colors
    // Synodic month calculation from known New Moon (2000-01-06 18:14 UTC)
    val phaseInfo = remember {
        val daysSinceRef = (System.currentTimeMillis() / 86_400_000.0) - 10962.76
        val synodic = 29.53058867
        val cycle = ((daysSinceRef % synodic) + synodic) % synodic
        val frac = cycle / synodic
        val illum = ((1.0 - cos(2.0 * PI * frac)) * 50.0).roundToInt()
        val name = when {
            frac < 0.06 || frac >= 0.94 -> "NEW MOON"
            frac < 0.22 -> "WAX CRESCENT"
            frac < 0.28 -> "FIRST QTR"
            frac < 0.44 -> "WAX GIBBOUS"
            frac < 0.56 -> "FULL MOON"
            frac < 0.72 -> "WAN GIBBOUS"
            frac < 0.78 -> "LAST QTR"
            else -> "WAN CRESCENT"
        }
        Triple(frac.toFloat(), illum, name)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(26.dp))
            .background(c.surface)
            .then(if (c.isLight) Modifier.border(1.dp, c.hairline, RoundedCornerShape(26.dp)) else Modifier)
            .padding(10.dp)
    ) {
        val compact = maxWidth < 110.dp && maxHeight < 110.dp
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxSize()
        ) {
            if (!compact) {
                Text(
                    text = phaseInfo.third,
                    color = c.muted,
                    fontSize = 9.sp,
                    fontFamily = NothingDotFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Canvas(modifier = Modifier.weight(1f).fillMaxWidth().padding(4.dp)) {
                val r = size.minDimension / 2f
                val cx = size.width / 2f
                val cy = size.height / 2f
                val grid = 9
                val step = (r * 2f) / grid
                val phase = phaseInfo.first
                for (gy in 0 until grid) {
                    for (gx in 0 until grid) {
                        val nx = ((gx + 0.5f) / grid) * 2f - 1f
                        val ny = ((gy + 0.5f) / grid) * 2f - 1f
                        if (nx * nx + ny * ny <= 0.92f) {
                            val halfWidth = sqrt((1f - ny * ny).coerceAtLeast(0f))
                            val lit = if (phase <= 0.5f) {
                                val cutoff = cos(phase * 2f * PI.toFloat()) * halfWidth
                                nx >= cutoff
                            } else {
                                val cutoff = cos((phase - 0.5f) * 2f * PI.toFloat()) * halfWidth
                                nx <= cutoff
                            }
                            drawCircle(
                                color = if (lit) c.onSurface else c.muted.copy(alpha = 0.22f),
                                radius = (step * 0.34f).coerceAtLeast(1.5f),
                                center = Offset(cx + nx * r, cy + ny * r)
                            )
                        }
                    }
                }
            }
            Text(
                text = "${phaseInfo.second}%",
                color = c.onSurface,
                fontSize = 10.sp,
                fontFamily = NothingDotFont,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// 55. NOTHING_APPS_PILL (Quick 4-button Nothing OS hub pill)
@Composable
fun NothingAppsPillWidget(
    onOpenWeather: () -> Unit,
    onOpenEssential: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val c = NothingTheme.colors
    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .background(c.surface)
            .then(if (c.isLight) Modifier.border(1.dp, c.hairline, RoundedCornerShape(28.dp)) else Modifier)
            .padding(horizontal = 8.dp)
    ) {
        HubMiniButton(Icons.Default.Cloud, "WTH", c.onSurface, onOpenWeather)
        HubMiniButton(Icons.Default.AutoAwesome, "ESS", NothingPalette.Red, onOpenEssential)
        HubMiniButton(Icons.Default.Settings, "SET", c.onSurface, onOpenSettings)
    }
}

@Composable
private fun HubMiniButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val c = NothingTheme.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Icon(icon, label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, color = c.muted, fontSize = 8.sp, fontFamily = NothingDotFont)
    }
}

// 56. NETWORK_STATUS (Live Wi-Fi / 5G / Offline pill)
@Composable
fun NetworkStatusWidget() {
    val c = NothingTheme.colors
    val context = LocalContext.current
    var status by remember { mutableStateOf("CHECKING") }
    var isWifi by remember { mutableStateOf(false) }
    var isOnline by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            try {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
                val caps = cm.getNetworkCapabilities(cm.activeNetwork)
                when {
                    caps == null -> {
                        status = "OFFLINE"; isWifi = false; isOnline = false
                    }
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
                        status = "WI-FI"; isWifi = true; isOnline = true
                    }
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
                        status = "CELLULAR"; isWifi = false; isOnline = true
                    }
                    else -> {
                        status = "ONLINE"; isWifi = false; isOnline = true
                    }
                }
            } catch (_: Exception) {
                status = "ONLINE"; isOnline = true
            }
            delay(6_000L)
        }
    }

    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(c.surface)
            .then(if (c.isLight) Modifier.border(1.dp, c.hairline, RoundedCornerShape(24.dp)) else Modifier)
            .clickable { SafeIntents.openWifiSettings(context) }
            .padding(8.dp)
    ) {
        Icon(
            imageVector = when {
                !isOnline -> Icons.Default.SignalWifiOff
                isWifi -> Icons.Default.Wifi
                else -> Icons.Default.SignalCellularAlt
            },
            contentDescription = status,
            tint = if (isOnline) c.onSurface else NothingPalette.Red,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = status,
            color = if (isOnline) c.muted else NothingPalette.Red,
            fontSize = 8.sp,
            fontFamily = NothingDotFont,
            maxLines = 1
        )
    }
}
