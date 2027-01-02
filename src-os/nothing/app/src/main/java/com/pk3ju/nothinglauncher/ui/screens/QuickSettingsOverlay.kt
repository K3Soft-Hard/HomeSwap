package com.pk3ju.nothinglauncher.ui.screens

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlusOne
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.data.QuickPanelItem
import com.pk3ju.nothinglauncher.data.WeatherRepository
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

enum class QuickSettingTile(
    val id: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val defaultColSpan: Int = 1,
    val defaultRowSpan: Int = 1
) {
    FLASHLIGHT("FLASHLIGHT", "Flashlight", "Torch", Icons.Default.FlashlightOn),

    // Functional Nothing OS tiles
    QUICK_NOTE("QUICK_NOTE", "Quick Note", "Tap to edit", Icons.Default.EditNote, 2, 1),
    ESSENTIAL_SPACE("ESSENTIAL_SPACE", "Essential Space", "Open Space", Icons.Default.AutoAwesome, 2, 1),
    GLYPH_MATRIX("GLYPH_MATRIX", "Glyph Matrix", "Open Glyph", Icons.Default.Grain),
    WEATHER_APP("WEATHER_APP", "Weather", "Forecast", Icons.Default.Cloud),
    DICE("DICE", "Dice", "Roll 1–6", Icons.Default.Casino),
    COIN("COIN", "Coin Flip", "Heads/Tails", Icons.Default.MonetizationOn),
    STOPWATCH("STOPWATCH", "Stopwatch", "Timer", Icons.Default.Timer),
    COUNTER("COUNTER", "Counter", "Tally", Icons.Default.PlusOne),
    BREATHE("BREATHE", "Breathe", "4-4-4 Calm", Icons.Default.Air),
    POMODORO("POMODORO", "Focus 25m", "Pomodoro", Icons.Default.HourglassTop),
    WATER_TRACKER("WATER_TRACKER", "Water", "Hydration", Icons.Default.WaterDrop),
    MOOD_CHECK("MOOD_CHECK", "Mood", "Check-in", Icons.Default.Mood),
    MUTE_MEDIA("MUTE_MEDIA", "Mute Media", "Audio toggle", Icons.AutoMirrored.Filled.VolumeOff),
    DARK_MODE("DARK_MODE", "Dark / Light", "Theme", Icons.Default.DarkMode),
    COLOR_SCHEME("COLOR_SCHEME", "Red / B&W", "Accent", Icons.Default.Palette),
    ROTATION("ROTATION", "Landscape", "Rotation", Icons.Default.ScreenRotation),
    CIRCLE_ICONS("CIRCLE_ICONS", "Circle Icons", "Icon shape", Icons.Default.Apps),
    SHOW_LABELS("SHOW_LABELS", "App Labels", "Home text", Icons.AutoMirrored.Filled.Label),

    // Direct app shortcuts
    CAMERA("CAMERA", "Camera", "Quick shot", Icons.Default.CameraAlt),
    ALARM("ALARM", "Alarm", "Clock", Icons.Default.Alarm),
    CALCULATOR("CALCULATOR", "Calculator", "Tools", Icons.Default.Calculate),
    CALENDAR("CALENDAR", "Calendar", "Events", Icons.Default.CalendarToday),
    CONTACTS("CONTACTS", "Contacts", "People", Icons.Default.Contacts),
    GALLERY("GALLERY", "Gallery", "Photos", Icons.Default.PhotoLibrary),
    FILES("FILES", "Files", "Documents", Icons.Default.Folder),
    LAUNCHER_SETTINGS("LAUNCHER_SETTINGS", "Launcher", "Nothing OS", Icons.Default.Tune),
    HOMESWAP("HOMESWAP", "HomeSwap", "Switch Home", Icons.Default.SwapHoriz);

    companion object {
        fun fromId(id: String): QuickSettingTile? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Purely in-launcher Fake Quick Settings panel (zero SYSTEM_ALERT_WINDOW, zero root, zero Service).
 * - Opens smoothly following the user's finger like the App Drawer.
 * - Full-screen on phones, slightly smaller modal on tablets.
 * - Authentic Nothing OS bottom footer with Edit moved down, Settings, and Power button.
 * - 50+ built-in tiles with 1x1 / 2x1 / 2x2 / 4x1 spring-animated drag & resize.
 */
@Composable
fun QuickSettingsOverlay(
    settings: LauncherSettings,
    prefs: LauncherPrefs,
    onOpenLauncherSettings: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenEssential: () -> Unit,
    onOpenGlyph: () -> Unit,
    onEditQuickNote: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = NothingTheme.colors
    val haptic = LocalHapticFeedback.current
    val isTablet = LocalConfiguration.current.screenWidthDp >= 680
    val gridCols = 4

    val weatherSnapshot by WeatherRepository.weather.collectAsStateWithLifecycle()

    var isEditingTiles by remember { mutableStateOf(false) }
    var selectedItemId by remember { mutableStateOf<String?>(null) }

    // Live interactive functional tile states
    var torchOn by remember { mutableStateOf(false) }
    var diceValue by remember { mutableIntStateOf(5) }
    var coinHeads by remember { mutableStateOf(true) }
    var counterValue by remember { mutableIntStateOf(0) }
    var stopwatchRunning by remember { mutableStateOf(false) }
    var stopwatchSec by remember { mutableIntStateOf(0) }
    var pomodoroRunning by remember { mutableStateOf(false) }
    var pomodoroSec by remember { mutableIntStateOf(25 * 60) }
    var breathePhase by remember { mutableIntStateOf(0) } // 0=Idle, 1=Inhale, 2=Hold, 3=Exhale
    var lastNonZeroVol by remember { mutableIntStateOf(7) }
    var diceRollCount by remember { mutableIntStateOf(0) }
    var coinFlipCount by remember { mutableIntStateOf(0) }
    var counterPopCount by remember { mutableIntStateOf(0) }
    var waterPopCount by remember { mutableIntStateOf(0) }
    var moodPopCount by remember { mutableIntStateOf(0) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(stopwatchRunning) {
        while (stopwatchRunning) {
            delay(1000L)
            stopwatchSec++
        }
    }

    LaunchedEffect(pomodoroRunning) {
        while (pomodoroRunning && pomodoroSec > 0) {
            delay(1000L)
            pomodoroSec--
        }
        if (pomodoroSec == 0) pomodoroRunning = false
    }

    val audioManager = remember {
        try {
            context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        } catch (_: Exception) {
            null
        }
    }
    val maxVol = remember(audioManager) {
        try {
            audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        } catch (_: Exception) {
            15
        }
    }
    val minVol = remember(audioManager) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                audioManager?.getStreamMinVolume(AudioManager.STREAM_MUSIC) ?: 0
            } else {
                0
            }
        } catch (_: Exception) {
            0
        }
    }
    var sliderVol by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        try {
            val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
            sliderVol = cur.toFloat()
            if (cur > 0) lastNonZeroVol = cur
        } catch (_: Exception) {
            sliderVol = 0f
        }
    }

    // Live sync with hardware volume buttons while Quick Settings is open
    DisposableEffect(context, audioManager) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                try {
                    val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: return
                    sliderVol = cur.toFloat()
                    if (cur > 0) lastNonZeroVol = cur
                } catch (_: Exception) {
                }
            }
        }
        try {
            ContextCompat.registerReceiver(
                context,
                receiver,
                IntentFilter("android.media.VOLUME_CHANGED_ACTION"),
                ContextCompat.RECEIVER_EXPORTED
            )
        } catch (_: Exception) {
        }
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    var isBrightnessAuto by remember { mutableStateOf(false) }
    var sliderBrightness by remember {
        mutableFloatStateOf(
            try {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128).toFloat()
            } catch (_: Exception) {
                128f
            }
        )
    }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                try {
                    sliderBrightness = Settings.System.getInt(
                        context.contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS,
                        128
                    ).toFloat()
                } catch (_: Exception) {
                }
            }
        }
        try {
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS),
                false,
                observer
            )
        } catch (_: Exception) {
        }
        onDispose {
            try {
                context.contentResolver.unregisterContentObserver(observer)
            } catch (_: Exception) {
            }
        }
    }

    val batteryPct = remember {
        try {
            val bIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = bIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = bIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            if (level >= 0 && scale > 0) ((level * 100f) / scale).roundToInt() else null
        } catch (_: Exception) {
            null
        }
    }
    val timeStr = remember { SimpleDateFormat("H:mm", Locale.getDefault()).format(Date()) }
    val dateStr = remember { SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date()) }

    BackHandler {
        when {
            selectedItemId != null -> selectedItemId = null
            isEditingTiles -> isEditingTiles = false
            else -> onDismiss()
        }
    }

    fun launchSafeIntent(intent: Intent, fallbackAction: String = Settings.ACTION_SETTINGS) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            onDismiss()
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(fallbackAction).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
                onDismiss()
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to open", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun launchSettingsAction(action: String) {
        launchSafeIntent(Intent(action))
    }

    fun toggleTorch() {
        try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
            val camId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (camId != null) {
                val next = !torchOn
                cm.setTorchMode(camId, next)
                torchOn = next
            } else {
                Toast.makeText(context, "No flashlight available", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Flashlight unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    fun toggleMuteMedia() {
        try {
            val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
            val target = if (cur > 0) {
                lastNonZeroVol = cur
                0
            } else {
                lastNonZeroVol.coerceIn(1, maxVol)
            }
            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            sliderVol = target.toFloat()
        } catch (_: Exception) {
        }
    }

    fun openHomeSwap() {
        try {
            val pm = context.packageManager
            val candidates = listOf("com.k3soft.homeswap", "com.pk3ju.homeswap", "com.homeswap")
            var launchIntent: Intent? = null
            for (pkg in candidates) {
                launchIntent = pm.getLaunchIntentForPackage(pkg)
                if (launchIntent != null) break
            }
            if (launchIntent == null) {
                val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val match = pm.queryIntentActivities(mainIntent, 0).firstOrNull {
                    it.loadLabel(pm).toString().contains("HomeSwap", ignoreCase = true)
                }
                if (match != null) {
                    launchIntent = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
                }
            }
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                onDismiss()
            } else {
                Toast.makeText(context, "HomeSwap is not installed", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open HomeSwap", Toast.LENGTH_SHORT).show()
        }
    }

    val items = settings.quickSettingsItems
    val volPct = ((sliderVol / maxVol.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    val usedTileIds = remember(items) { items.map { it.tileId }.toSet() }
    val availableTiles = remember(usedTileIds) { QuickSettingTile.entries.filter { it.id !in usedTileIds } }

    Box(
        contentAlignment = if (isTablet) Alignment.Center else Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(if (isTablet) Color.Black.copy(alpha = 0.65f) else colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (isTablet && !isEditingTiles) onDismiss()
            }
    ) {
        val panelModifier = if (isTablet) {
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(0.84f)
                .fillMaxHeight(0.86f)
                .clip(RoundedCornerShape(32.dp))
                .background(colors.background)
                .border(1.dp, colors.hairline, RoundedCornerShape(32.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(22.dp)
        } else {
            Modifier
                .fillMaxSize()
                .background(colors.background)
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        }

        val panelSurfaceBorder = if (colors.surfaceStyle == "lucent" || colors.isLight) colors.hairline else Color.Transparent

        Column(modifier = panelModifier) {
            // 1. Header: Time + Date stacked on top-left; status icons + network text on top-right
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Column {
                    Text(
                        text = if (isEditingTiles) "Edit Quick Panel" else timeStr,
                        color = colors.onSurface,
                        fontSize = 22.sp,
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (isEditingTiles) "Tap circle to remove · tap below to add" else dateStr,
                        color = colors.muted,
                        fontSize = 12.sp,
                        fontFamily = NothingSansFont
                    )
                }

                if (batteryPct != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(colors.red)
                        )
                        Text(
                            text = "$batteryPct%",
                            color = colors.onSurface,
                            fontSize = 13.sp,
                            fontFamily = NothingSansFont,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 2. Main Scrollable Content (pins Edit/Settings/Power to bottom when few tiles, scrolls with tiles when many)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = maxHeight)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Row 1: Two wide pill tiles side-by-side (Wi-Fi, Bluetooth)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            QuickPanelWidePillTile(
                                icon = Icons.Default.Wifi,
                                title = "Wi-Fi",
                                subtitle = "Connected",
                                active = true,
                                onClick = { launchSettingsAction(Settings.ACTION_WIFI_SETTINGS) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickPanelWidePillTile(
                                icon = Icons.Default.Bluetooth,
                                title = "Bluetooth",
                                subtitle = "Devices",
                                active = false,
                                onClick = { launchSettingsAction(Settings.ACTION_BLUETOOTH_SETTINGS) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // 3. Resizable & draggable 4-column Quick Panel Grid (sliders + tiles)
                        QuickPanelResizableGrid(
                            items = items,
                            gridCols = gridCols,
                            isEditMode = isEditingTiles,
                            selectedItemId = selectedItemId,
                            onSelectItem = { selectedItemId = it },
                            onUpdateItems = { updated -> prefs.setQuickSettingsItems(updated) },
                            onRemoveItem = { removed ->
                                prefs.setQuickSettingsItems(items.filterNot { it.id == removed.id })
                                if (selectedItemId == removed.id) selectedItemId = null
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        ) { item ->
                            when (item.tileId) {
                                "VOLUME_SLIDER" -> {
                                    val isVertical = item.rowSpan > item.colSpan
                                    val onVolChange: (Float) -> Unit = { next ->
                                        sliderVol = next
                                        val targetVol = next.roundToInt().coerceIn(minVol, maxVol)
                                        if (targetVol > 0) lastNonZeroVol = targetVol
                                        try {
                                            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                        } catch (_: Exception) {
                                        }
                                    }
                                    if (isVertical) {
                                        NothingVerticalPillSlider(
                                            icon = Icons.Default.MusicNote,
                                            contentDescription = "Volume",
                                            value = sliderVol,
                                            minVal = minVol,
                                            maxVal = maxVol,
                                            enabled = volPct > 0,
                                            onIconClick = { if (!isEditingTiles) toggleMuteMedia() },
                                            onValueChange = { if (!isEditingTiles) onVolChange(it) },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        NothingHorizontalPillSlider(
                                            icon = Icons.Default.MusicNote,
                                            contentDescription = "Volume",
                                            label = "Volume",
                                            pct = volPct,
                                            value = sliderVol,
                                            minVal = minVol,
                                            maxVal = maxVol,
                                            enabled = volPct > 0,
                                            onIconClick = { if (!isEditingTiles) toggleMuteMedia() },
                                            onValueChange = { if (!isEditingTiles) onVolChange(it) },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                "BRIGHTNESS_SLIDER" -> {
                                    val isVertical = item.rowSpan > item.colSpan
                                    val onToggleAuto: () -> Unit = {
                                        val nextAuto = !isBrightnessAuto
                                        isBrightnessAuto = nextAuto
                                        try {
                                            (context as? android.app.Activity)?.window?.let { win ->
                                                win.attributes = win.attributes.apply {
                                                    screenBrightness = if (nextAuto) {
                                                        android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                                                    } else {
                                                        (sliderBrightness / 255f).coerceIn(0.02f, 1f)
                                                    }
                                                }
                                            }
                                        } catch (_: Exception) {
                                        }
                                    }
                                    val onBrightChange: (Float) -> Unit = { next ->
                                        isBrightnessAuto = false
                                        sliderBrightness = next.coerceIn(5f, 255f)
                                        val target = sliderBrightness.roundToInt().coerceIn(5, 255)
                                        try {
                                            (context as? android.app.Activity)?.window?.let { win ->
                                                win.attributes = win.attributes.apply {
                                                    screenBrightness = (target / 255f).coerceIn(0.02f, 1f)
                                                }
                                            }
                                        } catch (_: Exception) {
                                        }
                                    }
                                    val brightPct = ((sliderBrightness - 5f) / 250f * 100f).roundToInt().coerceIn(0, 100)
                                    if (isVertical) {
                                        NothingVerticalPillSlider(
                                            icon = Icons.Default.WbSunny,
                                            contentDescription = "Brightness",
                                            value = sliderBrightness,
                                            minVal = 5,
                                            maxVal = 255,
                                            enabled = !isBrightnessAuto,
                                            onIconClick = { if (!isEditingTiles) onToggleAuto() },
                                            onValueChange = { if (!isEditingTiles) onBrightChange(it) },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        NothingHorizontalPillSlider(
                                            icon = Icons.Default.WbSunny,
                                            contentDescription = "Brightness",
                                            label = if (isBrightnessAuto) "Auto" else "Brightness",
                                            pct = brightPct,
                                            value = sliderBrightness,
                                            minVal = 5,
                                            maxVal = 255,
                                            enabled = !isBrightnessAuto,
                                            onIconClick = { if (!isEditingTiles) onToggleAuto() },
                                            onValueChange = { if (!isEditingTiles) onBrightChange(it) },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                "MOBILE_DATA" -> {
                                    if (item.colSpan >= 2) {
                                        QuickPanelWidePillTile(
                                            icon = Icons.Default.SignalCellularAlt,
                                            title = "Mobile data",
                                            subtitle = "",
                                            active = true,
                                            onClick = { if (!isEditingTiles) launchSettingsAction(Settings.ACTION_DATA_ROAMING_SETTINGS) },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .background(colors.red)
                                                .then(if (!isEditingTiles) Modifier.clickable { launchSettingsAction(Settings.ACTION_DATA_ROAMING_SETTINGS) } else Modifier)
                                        ) {
                                            Icon(Icons.Default.SignalCellularAlt, "Mobile data", tint = colors.onRed, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }
                                "AIRPLANE" -> {
                                    if (item.colSpan >= 2) {
                                        QuickPanelWidePillTile(
                                            icon = Icons.Default.AirplanemodeActive,
                                            title = "Airplane mode",
                                            subtitle = "Off",
                                            active = false,
                                            onClick = { if (!isEditingTiles) launchSettingsAction(Settings.ACTION_AIRPLANE_MODE_SETTINGS) },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .background(colors.surface)
                                                .then(if (panelSurfaceBorder != Color.Transparent) Modifier.border(1.dp, panelSurfaceBorder, CircleShape) else Modifier)
                                                .then(if (!isEditingTiles) Modifier.clickable { launchSettingsAction(Settings.ACTION_AIRPLANE_MODE_SETTINGS) } else Modifier)
                                        ) {
                                            Icon(Icons.Default.AirplanemodeActive, "Airplane mode", tint = colors.onSurface, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                }
                                else -> {
                                    val tile = QuickSettingTile.fromId(item.tileId)
                                    if (tile != null) {
                                        val isActive = when (tile) {
                                            QuickSettingTile.FLASHLIGHT -> torchOn
                                            QuickSettingTile.MUTE_MEDIA -> volPct == 0
                                            QuickSettingTile.DARK_MODE -> !settings.isLightTheme
                                            QuickSettingTile.COLOR_SCHEME -> !settings.isBwColorScheme
                                            QuickSettingTile.ROTATION -> settings.allowLandscape
                                            QuickSettingTile.CIRCLE_ICONS -> settings.circleIcons
                                            QuickSettingTile.SHOW_LABELS -> settings.showLabels
                                            QuickSettingTile.STOPWATCH -> stopwatchRunning
                                            QuickSettingTile.POMODORO -> pomodoroRunning
                                            QuickSettingTile.BREATHE -> breathePhase > 0
                                            QuickSettingTile.DICE -> true
                                            else -> false
                                        }
                                        val tileIcon = if (tile == QuickSettingTile.FLASHLIGHT && !torchOn) {
                                            Icons.Default.FlashlightOff
                                        } else {
                                            tile.icon
                                        }
                                        val dynamicSub = when (tile) {
                                            QuickSettingTile.DICE -> "Rolled $diceValue"
                                            QuickSettingTile.COIN -> if (coinHeads) "Heads" else "Tails"
                                            QuickSettingTile.COUNTER -> "$counterValue"
                                            QuickSettingTile.STOPWATCH -> String.format(Locale.US, "%02d:%02d", stopwatchSec / 60, stopwatchSec % 60)
                                            QuickSettingTile.POMODORO -> String.format(Locale.US, "%02d:%02d", pomodoroSec / 60, pomodoroSec % 60)
                                            QuickSettingTile.BREATHE -> when (breathePhase) { 1 -> "Inhale"; 2 -> "Hold"; 3 -> "Exhale"; else -> "4-4-4" }
                                            QuickSettingTile.WATER_TRACKER -> "${settings.waterCups}/8"
                                            QuickSettingTile.MOOD_CHECK -> listOf("Great", "Good", "Okay", "Low", "Tired").getOrElse(settings.moodIndex) { "Okay" }
                                            QuickSettingTile.WEATHER_APP -> weatherSnapshot?.let { "${it.tempC}°" } ?: tile.subtitle
                                            else -> tile.subtitle
                                        }
                                        val badge = when (tile) {
                                            QuickSettingTile.COIN -> if (coinHeads) "H" else "T"
                                            QuickSettingTile.COUNTER -> counterValue.toString()
                                            QuickSettingTile.STOPWATCH -> if (stopwatchSec > 0 || stopwatchRunning) "${stopwatchSec}s" else null
                                            QuickSettingTile.WATER_TRACKER -> "${settings.waterCups}"
                                            else -> null
                                        }
                                        AdaptiveQuickPanelTile(
                                            tile = tile,
                                            icon = tileIcon,
                                            subtitle = dynamicSub,
                                            active = isActive,
                                            colSpan = item.colSpan,
                                            rowSpan = item.rowSpan,
                                            diceValue = if (tile == QuickSettingTile.DICE) diceValue else null,
                                            badgeText = badge,
                                            flipCount = if (tile == QuickSettingTile.COIN) coinFlipCount else 0,
                                            spinCount = if (tile == QuickSettingTile.DICE) diceRollCount else 0,
                                            popCount = when (tile) {
                                                QuickSettingTile.COUNTER -> counterPopCount
                                                QuickSettingTile.WATER_TRACKER -> waterPopCount
                                                QuickSettingTile.MOOD_CHECK -> moodPopCount
                                                else -> 0
                                            },
                                            breathePhase = if (tile == QuickSettingTile.BREATHE) breathePhase else 0,
                                            interactive = !isEditingTiles,
                                            onClick = {
                                                when (tile) {
                                                    QuickSettingTile.FLASHLIGHT -> {
                                                        toggleTorch()
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                    QuickSettingTile.QUICK_NOTE -> {
                                                        onDismiss()
                                                        onEditQuickNote()
                                                    }
                                                    QuickSettingTile.ESSENTIAL_SPACE -> {
                                                        onDismiss()
                                                        onOpenEssential()
                                                    }
                                                    QuickSettingTile.GLYPH_MATRIX -> {
                                                        onDismiss()
                                                        onOpenGlyph()
                                                    }
                                                    QuickSettingTile.WEATHER_APP -> {
                                                        onDismiss()
                                                        onOpenWeather()
                                                    }
                                                    QuickSettingTile.DICE -> {
                                                        diceValue = Random.nextInt(1, 7)
                                                        diceRollCount++
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                    QuickSettingTile.COIN -> {
                                                        coinHeads = Random.nextBoolean()
                                                        coinFlipCount++
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                    QuickSettingTile.STOPWATCH -> stopwatchRunning = !stopwatchRunning
                                                    QuickSettingTile.POMODORO -> pomodoroRunning = !pomodoroRunning
                                                    QuickSettingTile.BREATHE -> breathePhase = (breathePhase + 1) % 4
                                                    QuickSettingTile.WATER_TRACKER -> {
                                                        prefs.setWaterCups((settings.waterCups + 1) % 9)
                                                        waterPopCount++
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    QuickSettingTile.MOOD_CHECK -> {
                                                        prefs.setMoodIndex((settings.moodIndex + 1) % 5)
                                                        moodPopCount++
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    QuickSettingTile.COUNTER -> {
                                                        counterValue = (counterValue + 1) % 1000
                                                        counterPopCount++
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                    QuickSettingTile.MUTE_MEDIA -> toggleMuteMedia()
                                                    QuickSettingTile.DARK_MODE -> prefs.setLightTheme(!settings.isLightTheme)
                                                    QuickSettingTile.COLOR_SCHEME -> prefs.setBwColorScheme(!settings.isBwColorScheme)
                                                    QuickSettingTile.ROTATION -> prefs.setAllowLandscape(!settings.allowLandscape)
                                                    QuickSettingTile.CIRCLE_ICONS -> prefs.setCircleIcons(!settings.circleIcons)
                                                    QuickSettingTile.SHOW_LABELS -> prefs.setShowLabels(!settings.showLabels)
                                                    QuickSettingTile.CAMERA -> launchSafeIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
                                                    QuickSettingTile.ALARM -> launchSafeIntent(Intent(AlarmClock.ACTION_SHOW_ALARMS))
                                                    QuickSettingTile.CALCULATOR -> launchSafeIntent(
                                                        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
                                                    )
                                                    QuickSettingTile.CALENDAR -> launchSafeIntent(
                                                        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR),
                                                        CalendarContract.CONTENT_URI.toString()
                                                    )
                                                    QuickSettingTile.CONTACTS -> launchSafeIntent(
                                                        Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
                                                    )
                                                    QuickSettingTile.GALLERY -> launchSafeIntent(
                                                        Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                                                    )
                                                    QuickSettingTile.FILES -> launchSafeIntent(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE))
                                                    QuickSettingTile.LAUNCHER_SETTINGS -> {
                                                        onDismiss()
                                                        onOpenLauncherSettings()
                                                    }
                                                    QuickSettingTile.HOMESWAP -> openHomeSwap()
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (isEditingTiles) {
                            val activeIds = items.map { it.tileId }.toSet()
                            val specialAddables = listOfNotNull(
                                if ("VOLUME_SLIDER" !in activeIds) Triple("VOLUME_SLIDER", "Volume slider", Icons.Default.MusicNote) to (1 to 2) else null,
                                if ("BRIGHTNESS_SLIDER" !in activeIds) Triple("BRIGHTNESS_SLIDER", "Brightness slider", Icons.Default.WbSunny) to (1 to 2) else null,
                                if ("MOBILE_DATA" !in activeIds) Triple("MOBILE_DATA", "Mobile data", Icons.Default.SignalCellularAlt) to (2 to 1) else null,
                                if ("AIRPLANE" !in activeIds) Triple("AIRPLANE", "Airplane mode", Icons.Default.AirplanemodeActive) to (2 to 1) else null
                            )
                            val addableEntries = specialAddables + availableTiles.map { t ->
                                Triple(t.id, t.label, t.icon) to (t.defaultColSpan to t.defaultRowSpan)
                            }
                            if (addableEntries.isNotEmpty()) {
                                Spacer(Modifier.height(18.dp))
                                Text(
                                    text = "ADD TILES (${addableEntries.size})",
                                    color = colors.muted,
                                    fontSize = 11.sp,
                                    fontFamily = NothingDotFont,
                                    letterSpacing = 1.4.sp
                                )
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    addableEntries.chunked(2).forEach { pair ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            pair.forEach { (meta, spans) ->
                                                val (tileId, label, icon) = meta
                                                val (defC, defR) = spans
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(54.dp)
                                                        .clip(RoundedCornerShape(27.dp))
                                                        .background(colors.surface)
                                                        .clickable {
                                                            val free = findFirstFreeSlot(items, gridCols, defC, defR)
                                                            val newItem = QuickPanelItem(
                                                                id = "qs_${tileId}_${System.currentTimeMillis()}",
                                                                tileId = tileId,
                                                                col = free.first,
                                                                row = free.second,
                                                                colSpan = defC,
                                                                rowSpan = defR
                                                            )
                                                            prefs.setQuickSettingsItems(items + newItem)
                                                        }
                                                        .padding(horizontal = 14.dp)
                                                ) {
                                                    Icon(icon, null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(10.dp))
                                                    Text(
                                                        text = label,
                                                        color = colors.onSurface,
                                                        fontSize = 12.sp,
                                                        fontFamily = NothingSansFont,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Icon(Icons.Default.Add, "Add", tint = colors.red, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom action row: Edit / Done, Reset, Settings, Power
                    // Stays at bottom of screen when few tiles exist, scrolls naturally when many tiles exist.
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp, bottom = 10.dp, start = 2.dp, end = 2.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isEditingTiles) colors.red else colors.surface)
                                    .then(
                                        if (panelSurfaceBorder != Color.Transparent && !isEditingTiles) {
                                            Modifier.border(1.dp, panelSurfaceBorder, CircleShape)
                                        } else Modifier
                                    )
                                    .clickable {
                                        isEditingTiles = !isEditingTiles
                                        if (!isEditingTiles) selectedItemId = null
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isEditingTiles) Icons.Default.Check else Icons.Default.Edit,
                                    contentDescription = if (isEditingTiles) "Done" else "Edit",
                                    tint = if (isEditingTiles) colors.onRed else colors.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isEditingTiles) "Done" else "Edit",
                                    color = if (isEditingTiles) colors.onRed else colors.onSurface,
                                    fontSize = 13.sp,
                                    fontFamily = NothingSansFont,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            if (isEditingTiles) {
                                TextButton(onClick = { showResetConfirm = true }) {
                                    Text("Reset", color = colors.red, fontSize = 12.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(colors.surface)
                                    .then(if (panelSurfaceBorder != Color.Transparent) Modifier.border(1.dp, panelSurfaceBorder, CircleShape) else Modifier)
                                    .clickable { launchSettingsAction(Settings.ACTION_SETTINGS) }
                            ) {
                                Icon(Icons.Default.Settings, "System Settings", tint = colors.onSurface, modifier = Modifier.size(18.dp))
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(colors.surface)
                                    .then(if (panelSurfaceBorder != Color.Transparent) Modifier.border(1.dp, panelSurfaceBorder, CircleShape) else Modifier)
                                    .clickable {
                                        Toast.makeText(
                                            context,
                                            "Power menu requires system privileges",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            ) {
                                Icon(Icons.Default.PowerSettingsNew, "Power", tint = colors.red, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Finger-following swipe-up dismiss handle at bottom
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var lastDelta = 0f
                        detectVerticalDragGestures(
                            onDragStart = { lastDelta = 0f },
                            onDragEnd = { onDragEnd(lastDelta * 40f) },
                            onDragCancel = { onDragEnd(0f) }
                        ) { change, delta ->
                            change.consume()
                            lastDelta = delta
                            onDragDelta(delta)
                        }
                    }
                    .clickable { onDismiss() }
                    .padding(top = 10.dp, bottom = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(46.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.muted.copy(alpha = 0.5f))
                )
            }
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                containerColor = colors.surface,
                titleContentColor = colors.onSurface,
                textContentColor = colors.muted,
                title = {
                    Text(
                        text = "Reset quick settings?",
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Text(
                        text = "Restore default quick panel tiles and layout?",
                        fontFamily = NothingSansFont,
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showResetConfirm = false
                            selectedItemId = null
                            prefs.resetQuickSettingsItems()
                        }
                    ) {
                        Text(
                            text = "Reset",
                            color = colors.red,
                            fontFamily = NothingSansFont,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirm = false }) {
                        Text(
                            text = "Cancel",
                            color = colors.muted,
                            fontFamily = NothingSansFont
                        )
                    }
                }
            )
        }
    }
}

private data class QuickActiveTransform(
    val itemId: String,
    val isDragMove: Boolean,
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float
)

private data class QuickSnapPreview(
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int
)

/**
 * Spring-animated 4-column Quick Settings grid with smooth drag-to-move,
 * collision displacement (other tiles glide out of the way), and bottom-right corner resizing.
 */
@Composable
private fun QuickPanelResizableGrid(
    items: List<QuickPanelItem>,
    gridCols: Int,
    isEditMode: Boolean,
    selectedItemId: String?,
    onSelectItem: (String?) -> Unit,
    onUpdateItems: (List<QuickPanelItem>) -> Unit,
    onRemoveItem: (QuickPanelItem) -> Unit,
    renderTile: @Composable (QuickPanelItem) -> Unit
) {
    val colors = NothingTheme.colors
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val maxRowUsed = (items.maxOfOrNull { it.row + it.rowSpan } ?: 4).coerceAtLeast(4)
    val displayRows = if (isEditMode) maxRowUsed + 1 else maxRowUsed

    var activeTransform by remember { mutableStateOf<QuickActiveTransform?>(null) }
    var snapPreview by remember { mutableStateOf<QuickSnapPreview?>(null) }

    val latestItems by rememberUpdatedState(items)
    val latestSelectedId by rememberUpdatedState(selectedItemId)
    val latestOnSelect by rememberUpdatedState(onSelectItem)
    val latestOnUpdate by rememberUpdatedState(onUpdateItems)

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cellSizeDp = (maxWidth / gridCols).coerceIn(66.dp, 96.dp)
        val totalGridHeightDp = cellSizeDp * displayRows
        val cellPx = with(density) { cellSizeDp.toPx() }
        val totalWPx = with(density) { maxWidth.toPx() }
        val totalHPx = with(density) { totalGridHeightDp.toPx() }

        val latestCellPx by rememberUpdatedState(cellPx)

        fun hitTestItem(pos: Offset): QuickPanelItem? {
            val c = latestCellPx
            return latestItems.lastOrNull { item ->
                val l = item.col * c
                val t = item.row * c
                val r = l + item.colSpan * c
                val b = t + item.rowSpan * c
                pos.x in l..r && pos.y in t..b
            }
        }

        fun hitCornerHandle(pos: Offset): QuickPanelItem? {
            val c = latestCellPx
            val selId = latestSelectedId ?: return null
            val item = latestItems.firstOrNull { it.id == selId } ?: return null
            val cx = (item.col + item.colSpan) * c
            val cy = (item.row + item.rowSpan) * c
            val hitR = with(density) { 26.dp.toPx() }
            return if (abs(pos.x - cx) <= hitR && abs(pos.y - cy) <= hitR) item else null
        }

        fun hitRemoveBadge(pos: Offset): QuickPanelItem? {
            val c = latestCellPx
            val selId = latestSelectedId ?: return null
            val item = latestItems.firstOrNull { it.id == selId } ?: return null
            val rx = (item.col + item.colSpan) * c
            val ry = item.row * c
            val hitR = with(density) { 24.dp.toPx() }
            return if (abs(pos.x - rx) <= hitR && abs(pos.y - ry) <= hitR) item else null
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalGridHeightDp)
                .then(
                    if (isEditMode) {
                        Modifier.pointerInput(gridCols, totalWPx, totalHPx) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                val c = latestCellPx

                                // 0. Top-right X remove badge hit on selected item
                                val removeTarget = hitRemoveBadge(downPos)
                                if (removeTarget != null) {
                                    down.consume()
                                    onRemoveItem(removeTarget)
                                    return@awaitEachGesture
                                }

                                // 1. Corner resize handle hit on selected item
                                val resizeTarget = hitCornerHandle(downPos)
                                if (resizeTarget != null) {
                                    down.consume()
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    var curW = resizeTarget.colSpan * c
                                    var curH = resizeTarget.rowSpan * c
                                    val baseL = resizeTarget.col * c
                                    val baseT = resizeTarget.row * c
                                    val isSliderTile = resizeTarget.tileId == "VOLUME_SLIDER" || resizeTarget.tileId == "BRIGHTNESS_SLIDER"
                                    val minSpanX = 1
                                    val maxSpanX = (gridCols - resizeTarget.col).coerceIn(1, 4)
                                    val maxSpanY = 2

                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) {
                                            var newColSpan = (curW / c).roundToInt().coerceIn(minSpanX, maxSpanX)
                                            var newRowSpan = (curH / c).roundToInt().coerceIn(1, maxSpanY)
                                            if (isSliderTile && newColSpan == 1 && newRowSpan == 1) {
                                                if (curW >= curH && maxSpanX >= 2) newColSpan = 2 else newRowSpan = 2
                                            }
                                            val resized = resizeTarget.copy(colSpan = newColSpan, rowSpan = newRowSpan)
                                            val resolved = resolveQuickGridCollisions(latestItems, resized, gridCols)
                                            latestOnUpdate(resolved)
                                            activeTransform = null
                                            snapPreview = null
                                            ch.consume()
                                            break
                                        }
                                        val delta = ch.positionChange()
                                        curW = (curW + delta.x).coerceIn(c * 0.7f, maxSpanX * c)
                                        curH = (curH + delta.y).coerceIn(c * 0.7f, maxSpanY * c)
                                        activeTransform = QuickActiveTransform(resizeTarget.id, false, baseL, baseT, curW, curH)
                                        var pColSpan = (curW / c).roundToInt().coerceIn(minSpanX, maxSpanX)
                                        var pRowSpan = (curH / c).roundToInt().coerceIn(1, maxSpanY)
                                        if (isSliderTile && pColSpan == 1 && pRowSpan == 1) {
                                            if (curW >= curH && maxSpanX >= 2) pColSpan = 2 else pRowSpan = 2
                                        }
                                        snapPreview = QuickSnapPreview(resizeTarget.col, resizeTarget.row, pColSpan, pRowSpan)
                                        ch.consume()
                                    }
                                    return@awaitEachGesture
                                }

                                // 2. Tile tap-to-select OR drag-to-move
                                val hitItem = hitTestItem(downPos)
                                if (hitItem == null) {
                                    latestOnSelect(null)
                                    return@awaitEachGesture
                                }
                                latestOnSelect(hitItem.id)

                                var dragStarted = false
                                var curLeft = hitItem.col * c
                                var curTop = hitItem.row * c
                                val itemW = hitItem.colSpan * c
                                val itemH = hitItem.rowSpan * c
                                var totalDrag = Offset.Zero
                                val touchSlop = viewConfiguration.touchSlop

                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) {
                                        if (dragStarted) {
                                            val targetCol = (curLeft / c).roundToInt().coerceIn(0, (gridCols - hitItem.colSpan).coerceAtLeast(0))
                                            val targetRow = (curTop / c).roundToInt().coerceAtLeast(0)
                                            val moved = hitItem.copy(col = targetCol, row = targetRow)
                                            val resolved = resolveQuickGridCollisions(latestItems, moved, gridCols)
                                            latestOnUpdate(resolved)
                                        }
                                        activeTransform = null
                                        snapPreview = null
                                        ch.consume()
                                        break
                                    }
                                    val delta = ch.positionChange()
                                    totalDrag += delta
                                    if (!dragStarted && totalDrag.getDistance() > touchSlop) {
                                        dragStarted = true
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    if (dragStarted) {
                                        curLeft = (curLeft + delta.x).coerceIn(0f, (gridCols - hitItem.colSpan) * c)
                                        curTop = (curTop + delta.y).coerceIn(0f, (displayRows - 1) * c)
                                        activeTransform = QuickActiveTransform(hitItem.id, true, curLeft, curTop, itemW, itemH)
                                        val pCol = (curLeft / c).roundToInt().coerceIn(0, (gridCols - hitItem.colSpan).coerceAtLeast(0))
                                        val pRow = (curTop / c).roundToInt().coerceAtLeast(0)
                                        snapPreview = QuickSnapPreview(pCol, pRow, hitItem.colSpan, hitItem.rowSpan)
                                        ch.consume()
                                    }
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            if (isEditMode) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (r in 0 until displayRows) {
                        for (col in 0 until gridCols) {
                            drawCircle(
                                color = colors.onSurface.copy(alpha = 0.14f),
                                radius = 1.6.dp.toPx(),
                                center = Offset(col * cellPx + cellPx / 2f, r * cellPx + cellPx / 2f)
                            )
                        }
                    }
                    val p = snapPreview
                    if (p != null) {
                        val pad = 4.dp.toPx()
                        drawRoundRect(
                            color = colors.red.copy(alpha = 0.18f),
                            topLeft = Offset(p.col * cellPx + pad, p.row * cellPx + pad),
                            size = Size(p.colSpan * cellPx - pad * 2, p.rowSpan * cellPx - pad * 2),
                            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                        )
                        drawRoundRect(
                            color = colors.red,
                            topLeft = Offset(p.col * cellPx + pad, p.row * cellPx + pad),
                            size = Size(p.colSpan * cellPx - pad * 2, p.rowSpan * cellPx - pad * 2),
                            cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                            style = Stroke(width = 1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f))
                        )
                    }
                }
            }

            items.forEach { item ->
                key(item.id) {
                    val transform = activeTransform?.takeIf { it.itemId == item.id }
                    val isTransforming = transform != null
                    val isDraggingThis = transform?.isDragMove == true
                    val isSelected = isEditMode && selectedItemId == item.id

                    val targetLeft = transform?.leftPx ?: (item.col * cellPx)
                    val targetTop = transform?.topPx ?: (item.row * cellPx)
                    val targetW = transform?.widthPx ?: (item.colSpan * cellPx)
                    val targetH = transform?.heightPx ?: (item.rowSpan * cellPx)

                    val animSpec = if (isTransforming) snap<Float>() else spring(dampingRatio = 0.78f, stiffness = 420f)
                    val renderLeft by animateFloatAsState(targetLeft, animSpec, label = "qs_left")
                    val renderTop by animateFloatAsState(targetTop, animSpec, label = "qs_top")
                    val renderW by animateFloatAsState(targetW, animSpec, label = "qs_w")
                    val renderH by animateFloatAsState(targetH, animSpec, label = "qs_h")
                    val liftScale by animateFloatAsState(
                        targetValue = if (isDraggingThis) 1.05f else 1f,
                        animationSpec = spring(dampingRatio = 0.75f, stiffness = 450f),
                        label = "qs_scale"
                    )

                    val wDp = with(density) { renderW.coerceAtLeast(cellPx * 0.6f).toDp() }
                    val hDp = with(density) { renderH.coerceAtLeast(cellPx * 0.6f).toDp() }

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(renderLeft.roundToInt(), renderTop.roundToInt()) }
                            .size(width = wDp, height = hDp)
                            .zIndex(if (isTransforming) 40f else if (isSelected) 20f else 1f)
                            .scale(liftScale)
                            .padding(4.dp)
                    ) {
                        renderTile(item)

                        if (isEditMode) {
                            val cornerRad = if (item.colSpan == 1 && item.rowSpan == 1) 999.dp else 24.dp
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) colors.red else colors.onSurface.copy(alpha = 0.28f),
                                        shape = RoundedCornerShape(cornerRad)
                                    )
                            )
                            if (isSelected) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(colors.red)
                                        .clickable { onRemoveItem(item) }
                                ) {
                                    Icon(Icons.Default.Close, "Remove", tint = colors.onRed, modifier = Modifier.size(13.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(colors.red)
                                        .border(2.dp, colors.onSurface, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NothingDotSliderTile(
    icon: ImageVector,
    contentDescription: String,
    value: Float,
    minVal: Int,
    maxVal: Int,
    pct: Int,
    interactive: Boolean,
    onIconClick: (() -> Unit)? = null,
    onValueChange: (Float) -> Unit
) {
    val colors = NothingTheme.colors
    val norm = ((value - minVal) / (maxVal - minVal).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val latestOnVal by rememberUpdatedState(onValueChange)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp))
            .background(colors.surface)
            .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(28.dp)) else Modifier)
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.red,
            modifier = Modifier
                .size(18.dp)
                .then(
                    if (interactive && onIconClick != null) {
                        Modifier.clickable(onClick = onIconClick)
                    } else {
                        Modifier
                    }
                )
        )
        Spacer(Modifier.width(10.dp))
        BoxWithConstraints(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .then(
                    if (interactive) {
                        Modifier.pointerInput(minVal, maxVal) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val frac = (down.position.x / w).coerceIn(0f, 1f)
                                latestOnVal(minVal + frac * (maxVal - minVal))
                                down.consume()
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!ch.pressed) break
                                    val f = (ch.position.x / w).coerceIn(0f, 1f)
                                    latestOnVal(minVal + f * (maxVal - minVal))
                                    ch.consume()
                                }
                            }
                        }
                    } else Modifier
                )
        ) {
            val pillW = 40.dp
            val trackW = (maxWidth - pillW).coerceAtLeast(1.dp)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dotCount = 16
                val cy = size.height / 2f
                for (i in 0 until dotCount) {
                    val x = (i / (dotCount - 1).toFloat()) * size.width
                    val activeDot = (i / (dotCount - 1).toFloat()) <= norm
                    drawCircle(
                        color = if (activeDot) colors.red else colors.onSurface.copy(alpha = 0.22f),
                        radius = 2.dp.toPx(),
                        center = Offset(x, cy)
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(x = trackW * norm)
                    .size(width = pillW, height = 28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (colors.isBwScheme) colors.onSurface else colors.red)
            ) {
                Text(
                    text = "$pct",
                    color = if (colors.isBwScheme) colors.background else colors.onRed,
                    fontSize = 10.sp,
                    fontFamily = NothingDotFont
                )
            }
        }
    }
}

@Composable
private fun AdaptiveQuickPanelTile(
    tile: QuickSettingTile,
    icon: ImageVector,
    subtitle: String,
    active: Boolean,
    colSpan: Int,
    rowSpan: Int,
    diceValue: Int? = null,
    badgeText: String? = null,
    flipCount: Int = 0,
    spinCount: Int = 0,
    popCount: Int = 0,
    breathePhase: Int = 0,
    interactive: Boolean,
    onClick: () -> Unit
) {
    val colors = NothingTheme.colors
    val bg = if (active) colors.red else colors.surface
    val fg = if (active) colors.onRed else colors.onSurface
    val sub = if (active) colors.onRed.copy(alpha = 0.8f) else colors.muted

    val flipAngle by animateFloatAsState(
        targetValue = flipCount * 360f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 320f),
        label = "coinFlip"
    )
    val spinAngle by animateFloatAsState(
        targetValue = spinCount * 360f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
        label = "diceSpin"
    )
    val breatheScale by animateFloatAsState(
        targetValue = when (breathePhase) {
            1 -> 1.18f
            2 -> 1.18f
            3 -> 0.86f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 1600),
        label = "breathePulse"
    )
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(flipCount, spinCount, popCount) {
        if (flipCount > 0 || spinCount > 0 || popCount > 0) {
            popScale.snapTo(1.18f)
            popScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 420f))
        }
    }
    val animModifier = Modifier.graphicsLayer {
        rotationY = flipAngle
        rotationZ = spinAngle
        val s = breatheScale * popScale.value
        scaleX = s
        scaleY = s
        cameraDistance = 12f * density
    }

    when {
        colSpan == 1 && rowSpan == 1 -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(bg)
                    .then(if (!active && colors.isLight) Modifier.border(1.dp, colors.hairline, CircleShape) else Modifier)
                    .then(if (interactive) Modifier.clickable { onClick() } else Modifier)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = animModifier) {
                    when {
                        diceValue != null -> DotMatrixDiceFace(value = diceValue, dotColor = fg, size = 34.dp)
                        badgeText != null -> Text(
                            text = badgeText,
                            color = fg,
                            fontSize = if (badgeText.length > 3) 12.sp else 16.sp,
                            fontFamily = NothingDotFont,
                            maxLines = 1
                        )
                        else -> Icon(icon, tile.label, tint = fg, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }

        colSpan >= 2 && rowSpan >= 2 -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(26.dp))
                    .background(colors.surface)
                    .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(26.dp)) else Modifier)
                    .then(if (interactive) Modifier.clickable { onClick() } else Modifier)
                    .padding(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .then(animModifier)
                        .clip(CircleShape)
                        .background(if (active) colors.red else colors.onSurface)
                ) {
                    if (diceValue != null) {
                        DotMatrixDiceFace(value = diceValue, dotColor = if (active) colors.onRed else colors.background, size = 28.dp)
                    } else if (badgeText != null && (tile == QuickSettingTile.COIN || tile == QuickSettingTile.COUNTER || tile == QuickSettingTile.WATER_TRACKER)) {
                        Text(
                            text = badgeText,
                            color = if (active) colors.onRed else colors.background,
                            fontSize = if (badgeText.length > 3) 12.sp else 16.sp,
                            fontFamily = NothingDotFont,
                            maxLines = 1
                        )
                    } else {
                        Icon(icon, tile.label, tint = if (active) colors.onRed else colors.background, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(tile.label, color = colors.onSurface, fontSize = 13.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(subtitle, color = colors.muted, fontSize = 11.sp, fontFamily = NothingSansFont, maxLines = 1)
            }
        }

        else -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(28.dp))
                    .background(bg)
                    .then(if (!active && colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(28.dp)) else Modifier)
                    .then(if (interactive) Modifier.clickable { onClick() } else Modifier)
                    .padding(horizontal = 12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .then(animModifier)
                        .clip(CircleShape)
                        .background(if (active) fg.copy(alpha = 0.16f) else colors.surfaceElevated)
                ) {
                    if (diceValue != null) {
                        DotMatrixDiceFace(value = diceValue, dotColor = fg, size = 22.dp)
                    } else if (badgeText != null && (tile == QuickSettingTile.COIN || tile == QuickSettingTile.COUNTER || tile == QuickSettingTile.WATER_TRACKER)) {
                        Text(
                            text = badgeText,
                            color = fg,
                            fontSize = if (badgeText.length > 3) 11.sp else 14.sp,
                            fontFamily = NothingDotFont,
                            maxLines = 1
                        )
                    } else {
                        Icon(icon, tile.label, tint = fg, modifier = Modifier.size(17.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tile.label,
                        color = fg,
                        fontSize = 12.sp,
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        color = sub,
                        fontSize = 10.sp,
                        fontFamily = NothingSansFont,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DotMatrixDiceFace(
    value: Int,
    dotColor: Color,
    size: androidx.compose.ui.unit.Dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val m = this.size.minDimension
        val r = m * 0.11f
        val lo = m * 0.24f
        val mid = m * 0.50f
        val hi = m * 0.76f
        val pts = when (value.coerceIn(1, 6)) {
            1 -> listOf(Offset(mid, mid))
            2 -> listOf(Offset(lo, lo), Offset(hi, hi))
            3 -> listOf(Offset(lo, lo), Offset(mid, mid), Offset(hi, hi))
            4 -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(lo, hi), Offset(hi, hi))
            5 -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(mid, mid), Offset(lo, hi), Offset(hi, hi))
            else -> listOf(Offset(lo, lo), Offset(hi, lo), Offset(lo, mid), Offset(hi, mid), Offset(lo, hi), Offset(hi, hi))
        }
        pts.forEach { drawCircle(dotColor, r, it) }
    }
}

private fun overlapsQuick(a: QuickPanelItem, b: QuickPanelItem): Boolean {
    return a.col < b.col + b.colSpan &&
        a.col + a.colSpan > b.col &&
        a.row < b.row + b.rowSpan &&
        a.row + a.rowSpan > b.row
}

private fun findFirstFreeSlot(
    existing: List<QuickPanelItem>,
    gridCols: Int,
    colSpan: Int,
    rowSpan: Int
): Pair<Int, Int> {
    val maxR = (existing.maxOfOrNull { it.row + it.rowSpan } ?: 0) + 6
    for (r in 0..maxR) {
        for (c in 0..(gridCols - colSpan).coerceAtLeast(0)) {
            val probe = QuickPanelItem("probe", "WIFI", c, r, colSpan, rowSpan)
            if (existing.none { overlapsQuick(probe, it) }) {
                return c to r
            }
        }
    }
    return 0 to maxR
}

private fun resolveQuickGridCollisions(
    allItems: List<QuickPanelItem>,
    movedItem: QuickPanelItem,
    gridCols: Int
): List<QuickPanelItem> {
    val others = allItems.filter { it.id != movedItem.id }
    val placed = mutableListOf(movedItem)
    for (other in others) {
        if (placed.none { overlapsQuick(other, it) }) {
            placed.add(other)
        } else {
            var best: Pair<Int, Int>? = null
            var bestDist = Int.MAX_VALUE
            val maxR = (placed.maxOfOrNull { it.row + it.rowSpan } ?: 4) + 4
            for (r in 0..maxR) {
                for (c in 0..(gridCols - other.colSpan).coerceAtLeast(0)) {
                    val probe = other.copy(col = c, row = r)
                    if (placed.none { overlapsQuick(probe, it) }) {
                        val d = abs(r - other.row) * 4 + abs(c - other.col)
                        if (d < bestDist) {
                            bestDist = d
                            best = c to r
                        }
                    }
                }
            }
            val slot = best ?: findFirstFreeSlot(placed, gridCols, other.colSpan, other.rowSpan)
            placed.add(other.copy(col = slot.first, row = slot.second))
        }
    }
    return placed
}

@Composable
private fun QuickPanelWidePillTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    val containerBg = if (active) colors.onSurface else colors.surface
    val contentTint = if (active) colors.background else colors.onSurface
    val subTint = if (active) colors.background.copy(alpha = 0.72f) else colors.muted
    val borderCol = if (!active && (colors.surfaceStyle == "lucent" || colors.isLight)) colors.hairline else Color.Transparent

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "wideTileScale"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(60.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(30.dp))
            .background(containerBg)
            .then(if (borderCol != Color.Transparent) Modifier.border(1.dp, borderCol, RoundedCornerShape(30.dp)) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = contentTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = contentTint,
                fontSize = 13.sp,
                fontFamily = NothingSansFont,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = subTint,
                    fontSize = 11.sp,
                    fontFamily = NothingSansFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QuickPanelCircleButton(
    tile: QuickSettingTile,
    icon: ImageVector,
    active: Boolean,
    isEditMode: Boolean,
    panelSurfaceBorder: Color,
    diceValue: Int,
    coinHeads: Boolean,
    popTrigger: Int,
    onRemove: () -> Unit,
    onClick: () -> Unit
) {
    val colors = NothingTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 520f),
        label = "circlePress"
    )

    // Dice tumble rotation + spring bounce
    val diceRotation by animateFloatAsState(
        targetValue = popTrigger * 360f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 260f),
        label = "diceSpin"
    )

    // Coin 3D flip
    val coinFlipRot by animateFloatAsState(
        targetValue = popTrigger * 180f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 280f),
        label = "coinFlip"
    )

    // Flashlight pulse when active
    val pulseScale by animateFloatAsState(
        targetValue = if (tile == QuickSettingTile.FLASHLIGHT && active) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 360f),
        label = "torchPulse"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(66.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(62.dp)
                .graphicsLayer {
                    val s = pressScale * pulseScale
                    scaleX = s
                    scaleY = s
                }
                .clip(CircleShape)
                .background(if (active) colors.onSurface else colors.surface)
                .then(
                    if (!active && panelSurfaceBorder != Color.Transparent) {
                        Modifier.border(1.dp, panelSurfaceBorder, CircleShape)
                    } else Modifier
                )
                .clickable(
                    interactionSource = interaction,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    onClick = onClick
                )
        ) {
            val contentTint = if (active) colors.background else colors.onSurface
            when (tile) {
                QuickSettingTile.DICE -> {
                    DiceDotsCanvas(
                        value = diceValue,
                        tint = contentTint,
                        modifier = Modifier
                            .size(26.dp)
                            .graphicsLayer { rotationZ = diceRotation }
                    )
                }
                QuickSettingTile.COIN -> {
                    Text(
                        text = if (coinHeads) "H" else "T",
                        color = contentTint,
                        fontSize = 18.sp,
                        fontFamily = NothingDotFont,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.graphicsLayer { rotationY = coinFlipRot }
                    )
                }
                else -> {
                    Icon(
                        imageVector = icon,
                        contentDescription = tile.label,
                        tint = contentTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        if (isEditMode) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(2f)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(colors.red)
                    .border(1.5.dp, colors.background, CircleShape)
                    .clickable(onClick = onRemove)
            ) {
                Icon(Icons.Default.Close, "Remove", tint = colors.onRed, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun DiceDotsCanvas(
    value: Int,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = (w * 0.11f).coerceAtLeast(2f)
        val pad = w * 0.24f
        val left = pad
        val right = w - pad
        val top = pad
        val bottom = h - pad
        val cx = w / 2f
        val cy = h / 2f

        drawRoundRect(
            color = tint.copy(alpha = 0.28f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = 1.5.dp.toPx())
        )

        val dots = when (value.coerceIn(1, 6)) {
            1 -> listOf(Offset(cx, cy))
            2 -> listOf(Offset(left, top), Offset(right, bottom))
            3 -> listOf(Offset(left, top), Offset(cx, cy), Offset(right, bottom))
            4 -> listOf(Offset(left, top), Offset(right, top), Offset(left, bottom), Offset(right, bottom))
            5 -> listOf(Offset(left, top), Offset(right, top), Offset(cx, cy), Offset(left, bottom), Offset(right, bottom))
            else -> listOf(Offset(left, top), Offset(right, top), Offset(left, cy), Offset(right, cy), Offset(left, bottom), Offset(right, bottom))
        }
        dots.forEach { pos -> drawCircle(color = tint, radius = r, center = pos) }
    }
}

@Composable
private fun NothingVerticalPillSlider(
    icon: ImageVector,
    contentDescription: String,
    value: Float,
    minVal: Int,
    maxVal: Int,
    enabled: Boolean = true,
    onIconClick: (() -> Unit)? = null,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    val norm = ((value - minVal) / (maxVal - minVal).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val latestOnVal by rememberUpdatedState(onValueChange)
    val borderCol = if (colors.surfaceStyle == "lucent" || colors.isLight) colors.hairline else Color.Transparent

    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.48f }
            .clip(RoundedCornerShape(30.dp))
            .background(colors.surface)
            .then(if (borderCol != Color.Transparent) Modifier.border(1.dp, borderCol, RoundedCornerShape(30.dp)) else Modifier)
            .pointerInput(minVal, maxVal) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val frac = (1f - (down.position.y / h)).coerceIn(0f, 1f)
                    latestOnVal(minVal + frac * (maxVal - minVal))
                    down.consume()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        val f = (1f - (ch.position.y / h)).coerceIn(0f, 1f)
                        latestOnVal(minVal + f * (maxVal - minVal))
                        ch.consume()
                    }
                }
            }
    ) {
        val fillFrac = norm.coerceIn(0.08f, 1f)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(fillFrac)
                .background(if (enabled) colors.onSurface else colors.muted.copy(alpha = 0.55f))
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
                .size(40.dp)
                .clip(CircleShape)
                .then(if (onIconClick != null) Modifier.clickable(onClick = onIconClick) else Modifier)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled && fillFrac > 0.22f) colors.background else colors.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun NothingHorizontalPillSlider(
    icon: ImageVector,
    contentDescription: String,
    label: String,
    pct: Int,
    value: Float,
    minVal: Int,
    maxVal: Int,
    enabled: Boolean = true,
    onIconClick: (() -> Unit)? = null,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    val norm = ((value - minVal) / (maxVal - minVal).coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val latestOnVal by rememberUpdatedState(onValueChange)
    val borderCol = if (colors.surfaceStyle == "lucent" || colors.isLight) colors.hairline else Color.Transparent

    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.48f }
            .clip(RoundedCornerShape(30.dp))
            .background(colors.surface)
            .then(if (borderCol != Color.Transparent) Modifier.border(1.dp, borderCol, RoundedCornerShape(30.dp)) else Modifier)
            .pointerInput(minVal, maxVal) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val frac = (down.position.x / w).coerceIn(0f, 1f)
                    latestOnVal(minVal + frac * (maxVal - minVal))
                    down.consume()
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        val f = (ch.position.x / w).coerceIn(0f, 1f)
                        latestOnVal(minVal + f * (maxVal - minVal))
                        ch.consume()
                    }
                }
            }
    ) {
        val fillFrac = norm.coerceIn(0.10f, 1f)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(fillFrac)
                .background(if (enabled) colors.onSurface else colors.muted.copy(alpha = 0.55f))
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .then(if (onIconClick != null) Modifier.clickable(onClick = onIconClick) else Modifier)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = if (enabled && fillFrac > 0.16f) colors.background else colors.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    color = if (enabled && fillFrac > 0.35f) colors.background else colors.onSurface,
                    fontSize = 12.sp,
                    fontFamily = NothingSansFont,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "$pct%",
                color = if (enabled && fillFrac > 0.88f) colors.background else colors.muted,
                fontSize = 11.sp,
                fontFamily = NothingDotFont,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    }
}
