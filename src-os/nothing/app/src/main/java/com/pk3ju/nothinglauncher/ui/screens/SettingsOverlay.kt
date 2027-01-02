package com.pk3ju.nothinglauncher.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.widget.Toast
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pk3ju.nothinglauncher.R
import com.pk3ju.nothinglauncher.data.AppInfo
import com.pk3ju.nothinglauncher.data.AppRepository
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.data.SafeIntents
import com.pk3ju.nothinglauncher.ui.components.NothingAppIcon
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingHeaderFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPillSwitch
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private enum class SettingsPage { HUB, CUSTOMISATION, LAUNCHER, APP_DRAWER, QUICK_PANEL, HIDDEN_APPS, ABOUT }

/**
 * Nothing OS 4.1 Settings App:
 * - Slab-serif "Settings" header + live Search settings pill.
 * - Customisation & themes (Light/Dark theme, 3 Icon Style modes, icon shape/scale, System vs Launcher-only Wallpaper).
 * - Launcher settings (Grid up to 8x9 for tablets, Widget Text Size, Dock, Google Search, Edit Home, Widgets, Reset).
 * - Hidden apps (hide/unhide ANY app from Home Screen & App Drawer, including built-in launcher apps).
 * - Phone settings (opens Android System Settings).
 * - About phone (1-to-1 Nothing OS 4.1 Bento layout with Nothing Phone Glyph back illustration + live device specs).
 */
@Composable
fun SettingsOverlay(
    settings: LauncherSettings,
    prefs: LauncherPrefs,
    allApps: List<AppInfo>,
    initialSection: String = "hub",
    onEditHome: () -> Unit,
    onOpenWidgetSheet: () -> Unit,
    onOpenGlyphHub: () -> Unit = {},
    onResetLayout: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = NothingTheme.colors
    var currentPage by remember(initialSection) {
        mutableStateOf(
            when (initialSection) {
                "app_drawer" -> SettingsPage.APP_DRAWER
                "launcher" -> SettingsPage.LAUNCHER
                else -> SettingsPage.HUB
            }
        )
    }
    LaunchedEffect(initialSection) {
        currentPage = when (initialSection) {
            "app_drawer" -> SettingsPage.APP_DRAWER
            "launcher" -> SettingsPage.LAUNCHER
            else -> SettingsPage.HUB
        }
    }
    var hubQuery by remember { mutableStateOf("") }
    var hiddenQuery by remember { mutableStateOf("") }

    BackHandler(enabled = currentPage != SettingsPage.HUB && initialSection == "hub") {
        currentPage = SettingsPage.HUB
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    try {
                        context.filesDir.listFiles()?.forEach { file ->
                            if (file.name.startsWith("launcher_bg_")) file.delete()
                        }
                        val outFile = File(context.filesDir, "launcher_bg_${System.currentTimeMillis()}.img")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            outFile.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (outFile.exists() && outFile.length() > 0L) outFile.absolutePath else null
                    } catch (_: Exception) {
                        null
                    }
                }
                if (savedPath != null) {
                    prefs.setCustomWallpaperPath(savedPath)
                }
            }
        }
    }

    var pendingResetKind by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val json = prefs.exportAllToJson()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                        true
                    } catch (_: Exception) {
                        false
                    }
                }
                Toast.makeText(
                    context,
                    if (ok) "Exported all settings & layouts" else "Export failed",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    try {
                        val text = context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        } ?: return@withContext Result.failure<Int>(IllegalStateException("Empty file"))
                        prefs.importAllFromJson(text)
                    } catch (e: Exception) {
                        Result.failure(e)
                    }
                }
                res.onSuccess { count ->
                    Toast.makeText(
                        context,
                        "Imported $count settings & layouts",
                        Toast.LENGTH_SHORT
                    ).show()
                }.onFailure {
                    Toast.makeText(
                        context,
                        "Invalid backup file",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val pageTitle = when (currentPage) {
        SettingsPage.HUB -> "Settings"
        SettingsPage.CUSTOMISATION -> "Customisation"
        SettingsPage.LAUNCHER -> "Launcher"
        SettingsPage.APP_DRAWER -> "App Drawer"
        SettingsPage.QUICK_PANEL -> "Quick panel"
        SettingsPage.HIDDEN_APPS -> "Hidden apps"
        SettingsPage.ABOUT -> "About phone"
    }

    val isTablet = LocalConfiguration.current.screenWidthDp >= 680

    BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = if (isTablet) 44.dp else 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Top navigation back button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, CircleShape) else Modifier)
                    .clickable {
                        if (currentPage == SettingsPage.HUB || initialSection != "hub") onBack() else currentPage = SettingsPage.HUB
                    }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Nothing OS Header (Slab-Serif for App Drawer matching reference, crisp geometric Sans for Settings)
            Text(
                text = pageTitle,
                color = colors.onSurface,
                fontSize = 34.sp,
                fontFamily = if (currentPage == SettingsPage.APP_DRAWER) NothingHeaderFont else NothingSansFont,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(top = 14.dp, bottom = 18.dp, start = 4.dp)
            )

            AnimatedContent(
                targetState = currentPage,
                transitionSpec = {
                    val forward = targetState != SettingsPage.HUB
                    (slideInHorizontally(animationSpec = tween(250)) { if (forward) it / 5 else -it / 5 } +
                        fadeIn(animationSpec = tween(220)))
                        .togetherWith(
                            slideOutHorizontally(animationSpec = tween(210)) { if (forward) -it / 6 else it / 6 } +
                                fadeOut(animationSpec = tween(180))
                        )
                },
                label = "settings_page_transition"
            ) { page ->
                Column(modifier = Modifier.fillMaxWidth()) {
            when (page) {
                SettingsPage.HUB -> {
                    // Search settings pill (matching Nothing OS 4.1)
                    SettingsSearchBar(
                        query = hubQuery,
                        placeholder = "Search settings",
                        onQueryChange = { hubQuery = it }
                    )

                    Spacer(Modifier.height(18.dp))

                    val q = hubQuery.trim().lowercase()
                    if (q.isNotEmpty()) {
                        // Live filtered shortcuts
                        NothingSettingsGroup {
                            var anyShown = false
                            if ("light dark theme mode wallpaper icon red monochrome colour color".contains(q) || q.contains("theme") || q.contains("icon") || q.contains("wall")) {
                                anyShown = true
                                SettingsNavRow(
                                    icon = Icons.Default.Palette,
                                    title = "Customisation & themes",
                                    subtitle = "Light/Dark theme, 3 icon modes, wallpaper",
                                    onClick = { currentPage = SettingsPage.CUSTOMISATION }
                                )
                            }
                            if ("launcher grid dock widget text size font scale tablet reset".contains(q) || q.contains("grid") || q.contains("widget") || q.contains("text") || q.contains("dock")) {
                                if (anyShown) SettingsDivider()
                                anyShown = true
                                SettingsNavRow(
                                    icon = Icons.Default.Tune,
                                    title = "Launcher settings",
                                    subtitle = "Grid, widget text size, dock, home edit",
                                    onClick = { currentPage = SettingsPage.LAUNCHER }
                                )
                            }
                            if ("app drawer smart default suggestions swipe search hide".contains(q) || q.contains("drawer") || q.contains("smart") || q.contains("suggest")) {
                                if (anyShown) SettingsDivider()
                                anyShown = true
                                SettingsNavRow(
                                    icon = Icons.Default.DashboardCustomize,
                                    title = "App Drawer",
                                    subtitle = if (settings.smartDrawerMode) "Smart (Beta) · suggestions & search" else "Default · A-Z bar & suggestions",
                                    onClick = { currentPage = SettingsPage.APP_DRAWER }
                                )
                            }
                            if ("quick panel settings corner trigger box volume wifi bluetooth flashlight".contains(q) || q.contains("quick") || q.contains("panel") || q.contains("corner")) {
                                if (anyShown) SettingsDivider()
                                anyShown = true
                                SettingsNavRow(
                                    icon = Icons.Default.Tune,
                                    title = "Quick panel",
                                    subtitle = if (settings.quickSettingsEnabled) "Active · drag trigger box & edit tiles" else "Hidden corner trigger & editable tiles",
                                    onClick = { currentPage = SettingsPage.QUICK_PANEL }
                                )
                            }
                            if ("glyph matrix toys timer studio animation program".contains(q) || q.contains("glyph") || q.contains("toy")) {
                                if (anyShown) SettingsDivider()
                                anyShown = true
                                SettingsNavRow(
                                    icon = Icons.Default.Grain,
                                    title = "Glyph Interface",
                                    subtitle = "Glyph toys, timer, triggers & custom matrix studio",
                                    onClick = onOpenGlyphHub
                                )
                            }
                            if ("hidden hide apps drawer icon built-in".contains(q) || q.contains("hid")) {
                                if (anyShown) SettingsDivider()
                                anyShown = true
                                SettingsNavRow(
                                    icon = Icons.Default.VisibilityOff,
                                    title = "Hidden apps",
                                    subtitle = "${settings.hiddenPackages.size} hidden from home & drawer",
                                    onClick = { currentPage = SettingsPage.HIDDEN_APPS }
                                )
                            }
                            if ("phone system android wifi bluetooth".contains(q) || q.contains("phone") || q.contains("sys")) {
                                if (anyShown) SettingsDivider()
                                anyShown = true
                                SettingsNavRow(
                                    icon = Icons.Default.PhoneAndroid,
                                    title = "Phone settings",
                                    subtitle = "Open Android system settings",
                                    onClick = { SafeIntents.openPhoneSettings(context) }
                                )
                            }
                            if ("about phone os version specs ram storage processor".contains(q) || q.contains("about") || q.contains("spec")) {
                                if (anyShown) SettingsDivider()
                                anyShown = true
                                SettingsNavRow(
                                    icon = Icons.Default.Info,
                                    title = "About phone",
                                    subtitle = "Launcher v8.4.0 · ${Build.MODEL}",
                                    onClick = { currentPage = SettingsPage.ABOUT }
                                )
                            }
                            if (!anyShown) {
                                Text(
                                    text = "No matching settings",
                                    color = colors.muted,
                                    fontSize = 14.sp,
                                    fontFamily = NothingSansFont,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        // Primary Grouped Card — Launcher & Customisation
                        NothingSettingsGroup {
                            SettingsNavRow(
                                icon = Icons.Default.Palette,
                                title = "Customisation & themes",
                                subtitle = buildString {
                                    append(if (settings.isLightTheme) "Light" else "Dark")
                                    append(" · ")
                                    append(
                                        when (settings.iconStyleMode) {
                                            LauncherPrefs.ICON_STYLE_SYSTEM -> "System icons"
                                            LauncherPrefs.ICON_STYLE_NOTHING_RED -> "Nothing Red"
                                            else -> "Nothing B&W"
                                        }
                                    )
                                    append(" · ")
                                    append(if (settings.wallpaperPreset == LauncherPrefs.WALLPAPER_SYSTEM) "System wallpaper" else "Custom wallpaper")
                                },
                                onClick = { currentPage = SettingsPage.CUSTOMISATION }
                            )
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Default.Tune,
                                title = "Launcher settings",
                                subtitle = "${settings.gridColumns}×${settings.gridRows} grid · Widget text ${(settings.widgetTextScale * 100).roundToInt()}% · Dock",
                                onClick = { currentPage = SettingsPage.LAUNCHER }
                            )
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Default.DashboardCustomize,
                                title = "App Drawer",
                                subtitle = if (settings.smartDrawerMode) "Smart (Beta) · suggestions & search" else "Default · A-Z bar & suggestions",
                                onClick = { currentPage = SettingsPage.APP_DRAWER }
                            )
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Default.Grain,
                                title = "Glyph Interface",
                                subtitle = "${settings.activeGlyphDesign.name} · Toys, timer & matrix studio",
                                onClick = onOpenGlyphHub
                            )
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Default.DashboardCustomize,
                                title = "Quick panel",
                                subtitle = if (settings.quickSettingsEnabled) {
                                    "Enabled · ${settings.quickSettingsTiles.size} tiles · drag trigger box"
                                } else {
                                    "Off · hidden corner trigger & editable tiles"
                                },
                                onClick = { currentPage = SettingsPage.QUICK_PANEL }
                            )
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Default.VisibilityOff,
                                title = "Hidden apps",
                                subtitle = if (settings.hiddenPackages.isEmpty()) {
                                    "Hide apps & built-in tools from home and drawer"
                                } else {
                                    "${settings.hiddenPackages.size} hidden from home & drawer"
                                },
                                onClick = { currentPage = SettingsPage.HIDDEN_APPS }
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        // Secondary Grouped Card — System & About
                        NothingSettingsGroup {
                            SettingsNavRow(
                                icon = Icons.Default.PhoneAndroid,
                                title = "Phone settings",
                                subtitle = "Open device system settings",
                                onClick = { SafeIntents.openPhoneSettings(context) }
                            )
                            SettingsDivider()
                            SettingsNavRow(
                                icon = Icons.Default.Info,
                                title = "About phone",
                                subtitle = "Launcher v8.4.0 · ${Build.MODEL}",
                                onClick = { currentPage = SettingsPage.ABOUT }
                            )
                        }
                    }
                }

                SettingsPage.CUSTOMISATION -> {
                    // 1. Dark / Light Theme (moved out of App Drawer into Settings!)
                    SettingsSectionHeader("THEME")
                    NothingSettingsGroup {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            ThemeModeCard(
                                label = "Dark",
                                icon = Icons.Default.DarkMode,
                                selected = !settings.isLightTheme,
                                onClick = { prefs.setLightTheme(false) },
                                modifier = Modifier.weight(1f)
                            )
                            ThemeModeCard(
                                label = "Light",
                                icon = Icons.Default.LightMode,
                                selected = settings.isLightTheme,
                                onClick = { prefs.setLightTheme(true) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Color Scheme (B&W Pure Monochrome vs Nothing Red Accent)
                    SettingsSectionHeader("COLOR SCHEME")
                    NothingSettingsGroup {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            ModePillChip(
                                label = "B&W (Mono)",
                                selected = settings.isBwColorScheme,
                                accentRed = false,
                                onClick = { prefs.setBwColorScheme(true) },
                                modifier = Modifier.weight(1f)
                            )
                            ModePillChip(
                                label = "Nothing Red",
                                selected = !settings.isBwColorScheme,
                                accentRed = true,
                                onClick = { prefs.setBwColorScheme(false) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // 2. Three Icon Style Modes
                    SettingsSectionHeader("ICON STYLE")
                    NothingSettingsGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ModePillChip(
                                    label = "System",
                                    selected = settings.iconStyleMode == LauncherPrefs.ICON_STYLE_SYSTEM,
                                    accentRed = false,
                                    onClick = { prefs.setIconStyleMode(LauncherPrefs.ICON_STYLE_SYSTEM) },
                                    modifier = Modifier.weight(1f)
                                )
                                ModePillChip(
                                    label = "Nothing B&W",
                                    selected = settings.iconStyleMode == LauncherPrefs.ICON_STYLE_NOTHING_BW,
                                    accentRed = false,
                                    onClick = { prefs.setIconStyleMode(LauncherPrefs.ICON_STYLE_NOTHING_BW) },
                                    modifier = Modifier.weight(1f)
                                )
                                ModePillChip(
                                    label = "Nothing Red",
                                    selected = settings.iconStyleMode == LauncherPrefs.ICON_STYLE_NOTHING_RED,
                                    accentRed = true,
                                    onClick = { prefs.setIconStyleMode(LauncherPrefs.ICON_STYLE_NOTHING_RED) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = when (settings.iconStyleMode) {
                                    LauncherPrefs.ICON_STYLE_SYSTEM -> "Original colorful app icons from Android."
                                    LauncherPrefs.ICON_STYLE_NOTHING_RED -> "Monochrome icons with Nothing Red accents and rings."
                                    else -> "Pure black & white Nothing OS monochrome icon pack."
                                },
                                color = colors.muted,
                                fontSize = 12.sp,
                                fontFamily = NothingSansFont
                            )
                        }
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Default.DashboardCustomize,
                            title = "Circle icons",
                            subtitle = "Mask icons into crisp Nothing circles",
                            checked = settings.circleIcons,
                            onCheckedChange = { prefs.setCircleIcons(it) }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.AutoMirrored.Filled.Label,
                            title = "Show app labels",
                            subtitle = "Display app names under home icons",
                            checked = settings.showLabels,
                            onCheckedChange = { prefs.setShowLabels(it) }
                        )
                        SettingsDivider()
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Icon size",
                                color = colors.onSurface,
                                fontSize = 15.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(0.85f to "Small", 1.0f to "Default", 1.15f to "Large").forEach { (scale, label) ->
                                    ModePillChip(
                                        label = label,
                                        selected = kotlin.math.abs(settings.iconScale - scale) < 0.05f,
                                        accentRed = false,
                                        onClick = { prefs.setIconScale(scale) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // 3. System vs Launcher-Only Wallpaper
                    SettingsSectionHeader("WALLPAPER")
                    NothingSettingsGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "System uses your phone's wallpaper. Custom presets and photos apply only to this launcher without changing your system wallpaper.",
                                color = colors.muted,
                                fontSize = 12.sp,
                                fontFamily = NothingSansFont
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(
                                    LauncherPrefs.WALLPAPER_SYSTEM to "System",
                                    LauncherPrefs.WALLPAPER_OLED to "OLED",
                                    LauncherPrefs.WALLPAPER_DOTS to "Dot Grid"
                                ).forEach { (key, label) ->
                                    ModePillChip(
                                        label = label,
                                        selected = settings.wallpaperPreset == key,
                                        accentRed = false,
                                        onClick = { prefs.setWallpaperPreset(key) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(
                                    LauncherPrefs.WALLPAPER_GLASS to "Nothing Glass",
                                    LauncherPrefs.WALLPAPER_CUSTOM to "Photo"
                                ).forEach { (key, label) ->
                                    ModePillChip(
                                        label = label,
                                        selected = settings.wallpaperPreset == key,
                                        accentRed = false,
                                        onClick = {
                                            if (key == LauncherPrefs.WALLPAPER_CUSTOM) {
                                                wallpaperPicker.launch(arrayOf("image/*"))
                                            } else {
                                                prefs.setWallpaperPreset(key)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        SettingsDivider()
                        SettingsActionRow(
                            icon = Icons.Default.Image,
                            title = "Pick launcher-only photo",
                            subtitle = if (!settings.customWallpaperPath.isNullOrBlank() && settings.wallpaperPreset == LauncherPrefs.WALLPAPER_CUSTOM) {
                                "Custom photo active (does not affect other launchers)"
                            } else {
                                "Choose from gallery for this launcher only"
                            },
                            onClick = { wallpaperPicker.launch(arrayOf("image/*")) }
                        )
                    }
                }

                SettingsPage.LAUNCHER -> {
                    SettingsSectionHeader("DISPLAY & ORIENTATION")
                    NothingSettingsGroup {
                        SettingsToggleRow(
                            icon = Icons.Default.DashboardCustomize,
                            title = "Allow landscape rotation",
                            subtitle = "Rotate full launcher, dock, drawer, and apps into landscape",
                            checked = settings.allowLandscape,
                            onCheckedChange = { prefs.setAllowLandscape(it) }
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    SettingsSectionHeader("QUICK PANEL")
                    NothingSettingsGroup {
                        SettingsNavRow(
                            icon = Icons.Default.Tune,
                            title = "Quick panel settings",
                            subtitle = if (settings.quickSettingsEnabled) "Enabled · drag trigger box & edit tiles" else "Off · configure hidden corner trigger",
                            onClick = { currentPage = SettingsPage.QUICK_PANEL }
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Widget Text Size (Tablet-friendly!)
                    SettingsSectionHeader("WIDGET TEXT SIZE")
                    NothingSettingsGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FormatSize, null, tint = colors.onSurface, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Scale widget typography (${(settings.widgetTextScale * 100).roundToInt()}%)",
                                    color = colors.onSurface,
                                    fontSize = 15.sp,
                                    fontFamily = NothingSansFont,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Enlarge or shrink text inside all Nothing widgets for phones and tablets.",
                                color = colors.muted,
                                fontSize = 12.sp,
                                fontFamily = NothingSansFont
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(
                                    0.85f to "S",
                                    1.0f to "M",
                                    1.20f to "L",
                                    1.38f to "XL"
                                ).forEach { (scale, label) ->
                                    ModePillChip(
                                        label = label,
                                        selected = kotlin.math.abs(settings.widgetTextScale - scale) < 0.06f,
                                        accentRed = false,
                                        onClick = { prefs.setWidgetTextScale(scale) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Home Grid Layout
                    SettingsSectionHeader("HOME GRID")
                    NothingSettingsGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Columns",
                                color = colors.onSurface,
                                fontSize = 14.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(4, 5, 6, 7, 8, 10, 12).forEach { cols ->
                                    ModePillChip(
                                        label = "$cols",
                                        selected = settings.gridColumns == cols,
                                        accentRed = false,
                                        onClick = { prefs.setGridSize(cols, settings.gridRows) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Rows",
                                color = colors.onSurface,
                                fontSize = 14.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(5, 6, 7, 8, 9, 10, 12).forEach { rows ->
                                    ModePillChip(
                                        label = "$rows",
                                        selected = settings.gridRows == rows,
                                        accentRed = false,
                                        onClick = { prefs.setGridSize(settings.gridColumns, rows) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Dock & Drawer
                    SettingsSectionHeader("DOCK & DRAWER")
                    NothingSettingsGroup {
                        SettingsToggleRow(
                            icon = Icons.Default.Search,
                            title = "Search bar in dock",
                            subtitle = "Show quick search pill below dock icons",
                            checked = settings.showDockSearchBar,
                            onCheckedChange = { prefs.setShowDockSearchBar(it) }
                        )
                        if (settings.showDockSearchBar) {
                            SettingsDivider()
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Search bar mode",
                                    color = colors.onSurface,
                                    fontSize = 14.sp,
                                    fontFamily = NothingSansFont,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (settings.searchBarMode == LauncherPrefs.SEARCH_MODE_GOOGLE) {
                                        "Opens Google search"
                                    } else {
                                        "Opens local in-app search (Nothing style)"
                                    },
                                    color = colors.muted,
                                    fontSize = 12.sp,
                                    fontFamily = NothingSansFont
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ModePillChip(
                                        label = "App search",
                                        selected = settings.searchBarMode == LauncherPrefs.SEARCH_MODE_APP,
                                        accentRed = false,
                                        onClick = { prefs.setSearchBarMode(LauncherPrefs.SEARCH_MODE_APP) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    ModePillChip(
                                        label = "Google search",
                                        selected = settings.searchBarMode == LauncherPrefs.SEARCH_MODE_GOOGLE,
                                        accentRed = false,
                                        onClick = { prefs.setSearchBarMode(LauncherPrefs.SEARCH_MODE_GOOGLE) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Default.DashboardCustomize,
                            title = "Show page indicator",
                            subtitle = "Display home screen dots above dock",
                            checked = settings.showPageIndicator,
                            onCheckedChange = { prefs.setShowPageIndicator(it) }
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Default.RestartAlt,
                            title = "Loop home screen pages",
                            subtitle = "Wrap infinitely when swiping past first or last page",
                            checked = settings.loopHomePages,
                            onCheckedChange = { prefs.setLoopHomePages(it) }
                        )
                        SettingsDivider()
                        SettingsNavRow(
                            icon = Icons.Default.DashboardCustomize,
                            title = "App Drawer settings",
                            subtitle = if (settings.smartDrawerMode) "Smart (Beta) · suggestions & search" else "Default · suggestions & swipe-up search",
                            onClick = { currentPage = SettingsPage.APP_DRAWER }
                        )
                        SettingsDivider()
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Dock app slots",
                                color = colors.onSurface,
                                fontSize = 14.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(4, 5, 6).forEach { slots ->
                                    ModePillChip(
                                        label = "$slots apps",
                                        selected = settings.dockSlots == slots,
                                        accentRed = false,
                                        onClick = { prefs.setDockSlots(slots) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Dock icon size (${(settings.dockScale * 100).roundToInt()}%)",
                                color = colors.onSurface,
                                fontSize = 14.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                listOf(0.82f to "S", 1.0f to "M", 1.16f to "L", 1.32f to "XL").forEach { (scale, label) ->
                                    ModePillChip(
                                        label = label,
                                        selected = kotlin.math.abs(settings.dockScale - scale) < 0.06f,
                                        accentRed = false,
                                        onClick = { prefs.setDockScale(scale) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Default.Widgets,
                            title = "App drawer grid view",
                            subtitle = "Off switches drawer to vertical list",
                            checked = settings.drawerGridMode,
                            onCheckedChange = { prefs.setDrawerGridMode(it) }
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Quick Home Actions
                    SettingsSectionHeader("HOME ACTIONS")
                    NothingSettingsGroup {
                        SettingsActionRow(
                            icon = Icons.Default.DashboardCustomize,
                            title = "Edit home screen",
                            subtitle = "Move icons across pages & resize widgets",
                            onClick = {
                                onBack()
                                onEditHome()
                            }
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            icon = Icons.Default.Widgets,
                            title = "Add widgets",
                            subtitle = "Browse 56 Nothing widgets & system widgets",
                            onClick = {
                                onBack()
                                onOpenWidgetSheet()
                            }
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            icon = Icons.Default.RestartAlt,
                            title = "Reset launcher settings",
                            subtitle = "Restore theme, grid, dock, and quick panel preferences",
                            isDestructive = true,
                            onClick = { pendingResetKind = "SETTINGS" }
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            icon = Icons.Default.RestartAlt,
                            title = "Reset home layout",
                            subtitle = "Restore default pages, widgets, and dock",
                            isDestructive = true,
                            onClick = { pendingResetKind = "HOME" }
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    SettingsSectionHeader("BACKUP & RESTORE")
                    NothingSettingsGroup {
                        SettingsActionRow(
                            icon = Icons.Default.FileUpload,
                            title = "Export all",
                            subtitle = "Save settings, home layout, and quick panel to JSON",
                            onClick = { exportLauncher.launch("nothing-launcher-backup.json") }
                        )
                        SettingsDivider()
                        SettingsActionRow(
                            icon = Icons.Default.FileDownload,
                            title = "Import all",
                            subtitle = "Restore settings, home layout, and quick panel from JSON",
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }
                        )
                    }
                }

                SettingsPage.QUICK_PANEL -> {
                    SettingsSectionHeader("FAKE QUICK SETTINGS")
                    NothingSettingsGroup {
                        Column {
                            SettingsToggleRow(
                                icon = Icons.Default.Tune,
                                title = "Enable Quick Panel",
                                subtitle = "In-launcher only · zero system overlay permissions",
                                checked = settings.quickSettingsEnabled,
                                onCheckedChange = { prefs.setQuickSettingsEnabled(it) }
                            )
                            if (settings.quickSettingsEnabled) {
                                SettingsDivider()
                                SettingsToggleRow(
                                    icon = Icons.Default.DashboardCustomize,
                                    title = "Swipe down anywhere on Home",
                                    subtitle = "Pull down anywhere on the home screen to open Quick Settings",
                                    checked = settings.quickSettingsAnywhere,
                                    onCheckedChange = { prefs.setQuickSettingsAnywhere(it) }
                                )
                                SettingsDivider()
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Trigger box is visible at the top of your screen — drag it directly with your finger to move it.",
                                        color = colors.red,
                                        fontSize = 12.sp,
                                        fontFamily = NothingSansFont
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Position: X ${(settings.quickSettingsBoxX * 100).roundToInt()}% · Y ${(settings.quickSettingsBoxY * 100).roundToInt()}%",
                                        color = colors.muted,
                                        fontSize = 11.sp,
                                        fontFamily = NothingDotFont
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text("Quick presets", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        ModePillChip(
                                            label = "Top-Left",
                                            selected = settings.quickSettingsBoxX < 0.25f && settings.quickSettingsBoxY < 0.05f,
                                            accentRed = false,
                                            onClick = { prefs.setQuickSettingsBoxPosition(0f, 0f) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        ModePillChip(
                                            label = "Center",
                                            selected = settings.quickSettingsBoxX in 0.35f..0.65f && settings.quickSettingsBoxY < 0.05f,
                                            accentRed = false,
                                            onClick = { prefs.setQuickSettingsBoxPosition(0.5f, 0f) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        ModePillChip(
                                            label = "Top-Right",
                                            selected = settings.quickSettingsBoxX > 0.75f && settings.quickSettingsBoxY < 0.05f,
                                            accentRed = false,
                                            onClick = { prefs.setQuickSettingsBoxPosition(1f, 0f) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Text("Trigger mode", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        ModePillChip(
                                            label = "Corner Tap",
                                            selected = settings.quickSettingsTriggerMode == LauncherPrefs.QS_TRIGGER_TAP,
                                            accentRed = false,
                                            onClick = { prefs.setQuickSettingsTriggerMode(LauncherPrefs.QS_TRIGGER_TAP) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        ModePillChip(
                                            label = "Corner Swipe-In",
                                            selected = settings.quickSettingsTriggerMode == LauncherPrefs.QS_TRIGGER_SWIPE,
                                            accentRed = false,
                                            onClick = { prefs.setQuickSettingsTriggerMode(LauncherPrefs.QS_TRIGGER_SWIPE) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Text("Trigger box size", color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        listOf(0.8f to "Compact", 1.0f to "Normal", 1.35f to "Wide").forEach { (sc, label) ->
                                            ModePillChip(
                                                label = label,
                                                selected = kotlin.math.abs(settings.quickSettingsBoxScale - sc) < 0.12f,
                                                accentRed = false,
                                                onClick = { prefs.setQuickSettingsBoxScale(sc) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsPage.HIDDEN_APPS -> {
                    Text(
                        text = "Hidden apps are removed from both the home screen and app drawer. You can also hide built-in Nothing launcher apps here.",
                        color = colors.muted,
                        fontSize = 13.sp,
                        fontFamily = NothingSansFont,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    SettingsSearchBar(
                        query = hiddenQuery,
                        placeholder = "Search apps to hide",
                        onQueryChange = { hiddenQuery = it }
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = "${settings.hiddenPackages.size} HIDDEN",
                            color = colors.red,
                            fontSize = 11.sp,
                            fontFamily = NothingDotFont,
                            letterSpacing = 1.2.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Hide all",
                                color = colors.onSurface,
                                fontSize = 12.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surface)
                                    .clickable { prefs.setHiddenPackages(allApps.map { it.packageName }.toSet()) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            Text(
                                text = "Show all",
                                color = colors.onRed,
                                fontSize = 12.sp,
                                fontFamily = NothingSansFont,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.red)
                                    .clickable { prefs.setHiddenPackages(emptySet()) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    val filtered = remember(allApps, hiddenQuery) {
                        val sorted = allApps.sortedWith(
                            compareByDescending<AppInfo> { AppRepository.isBuiltIn(it.packageName) }
                                .thenBy { it.label.lowercase() }
                        )
                        if (hiddenQuery.isBlank()) sorted
                        else sorted.filter { it.label.contains(hiddenQuery.trim(), ignoreCase = true) }
                    }

                    NothingSettingsGroup {
                        filtered.forEachIndexed { idx, app ->
                            val isHidden = app.packageName in settings.hiddenPackages
                            val isBuiltIn = AppRepository.isBuiltIn(app.packageName)
                            if (idx > 0) SettingsDivider()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { prefs.toggleHiddenPackage(app.packageName) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                NothingAppIcon(
                                    app = app,
                                    monochrome = settings.monochromeIcons,
                                    iconStyleMode = settings.iconStyleMode,
                                    circleShape = settings.circleIcons,
                                    showLabel = false,
                                    iconSize = 40.dp,
                                    interactive = false
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = app.label,
                                            color = colors.onSurface,
                                            fontSize = 15.sp,
                                            fontFamily = NothingSansFont,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isBuiltIn) {
                                            Spacer(Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(colors.red.copy(alpha = 0.14f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "BUILT-IN",
                                                    color = colors.red,
                                                    fontSize = 9.sp,
                                                    fontFamily = NothingDotFont
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (isHidden) "Hidden" else "Visible",
                                        color = if (isHidden) colors.red else colors.muted,
                                        fontSize = 12.sp,
                                        fontFamily = NothingSansFont
                                    )
                                }
                                NothingPillSwitch(
                                    checked = isHidden,
                                    onCheckedChange = { prefs.toggleHiddenPackage(app.packageName) }
                                )
                            }
                        }
                    }
                }

                SettingsPage.APP_DRAWER -> {
                    AppDrawerSettingsContent(
                        settings = settings,
                        prefs = prefs,
                        onOpenHiddenApps = { currentPage = SettingsPage.HIDDEN_APPS }
                    )
                }

                SettingsPage.ABOUT -> {
                    AboutPhoneBento(context = context)
                }
            }
                }
            }

            Spacer(Modifier.height(40.dp))
        }

        if (currentPage == SettingsPage.QUICK_PANEL && settings.quickSettingsEnabled) {
            val density = LocalDensity.current
            val boxW = (72.dp * settings.quickSettingsBoxScale)
            val boxH = (48.dp * settings.quickSettingsBoxScale)
            val maxWPx = with(density) { (maxWidth - boxW).coerceAtLeast(1.dp).toPx() }
            val maxHPx = with(density) { maxHeight.coerceAtLeast(1.dp).toPx() }
            val latestX by androidx.compose.runtime.rememberUpdatedState(settings.quickSettingsBoxX)
            val latestY by androidx.compose.runtime.rememberUpdatedState(settings.quickSettingsBoxY)
            val curOffsetX = (settings.quickSettingsBoxX * maxWPx).roundToInt()
            val curOffsetY = (settings.quickSettingsBoxY * maxHPx).roundToInt()

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .offset { IntOffset(curOffsetX, curOffsetY) }
                    .size(width = boxW, height = boxH)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.red.copy(alpha = 0.25f))
                    .pointerInput(maxWPx, maxHPx) {
                        var liveX = 0f
                        var liveY = 0f
                        detectDragGestures(
                            onDragStart = {
                                liveX = latestX * maxWPx
                                liveY = latestY * maxHPx
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            liveX = (liveX + dragAmount.x).coerceIn(0f, maxWPx)
                            liveY = (liveY + dragAmount.y).coerceIn(0f, maxHPx * 0.45f)
                            prefs.setQuickSettingsBoxPosition(liveX / maxWPx, liveY / maxHPx)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = colors.red,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        ),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    )
                }
                Text(
                    text = "DRAG BOX",
                    color = colors.onSurface,
                    fontSize = 9.sp,
                    fontFamily = NothingDotFont,
                    letterSpacing = 0.8.sp
                )
            }
        }

        val resetKind = pendingResetKind
        if (resetKind != null) {
            val isHomeReset = resetKind == "HOME"
            AlertDialog(
                onDismissRequest = { pendingResetKind = null },
                containerColor = colors.surface,
                titleContentColor = colors.onSurface,
                textContentColor = colors.muted,
                title = {
                    Text(
                        text = if (isHomeReset) "Reset home layout?" else "Reset launcher settings?",
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Text(
                        text = if (isHomeReset) {
                            "Restore default home screen pages, widgets, and dock? Your launcher preferences will stay."
                        } else {
                            "Restore theme, icon style, grid size, dock, and quick panel preferences to defaults? Your home screen layout will stay."
                        },
                        fontFamily = NothingSansFont,
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            pendingResetKind = null
                            if (isHomeReset) {
                                onResetLayout()
                                onBack()
                            } else {
                                prefs.resetLauncherSettings()
                                Toast.makeText(context, "Launcher settings reset", Toast.LENGTH_SHORT).show()
                            }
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
                    TextButton(onClick = { pendingResetKind = null }) {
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

@Composable
private fun AboutPhoneBento(context: Context) {
    val colors = NothingTheme.colors
    val specs = remember { readDeviceSpecs(context) }

    // Top Bento Row: Left stacked OS + Device cards, Right tall Nothing Phone Glyph Back illustration
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(236.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
        ) {
            // Launcher Version Card
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(colors.surface)
                    .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(26.dp)) else Modifier)
                    .padding(16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "LAUNCHER",
                            color = colors.onSurface,
                            fontSize = 14.sp,
                            fontFamily = NothingDotFont,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.red)
                        )
                    }
                    Column {
                        Text(
                            text = "v8.4.0",
                            color = colors.onSurface,
                            fontSize = 30.sp,
                            fontFamily = NothingDotFont,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Version",
                            color = colors.muted,
                            fontSize = 11.sp,
                            fontFamily = NothingSansFont
                        )
                    }
                }
            }

            // Device Name Card
            Box(
                modifier = Modifier
                    .weight(0.82f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(colors.surface)
                    .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(26.dp)) else Modifier)
                    .padding(16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = "Device name",
                        color = colors.muted,
                        fontSize = 11.sp,
                        fontFamily = NothingSansFont
                    )
                    Text(
                        text = specs.deviceName,
                        color = colors.onSurface,
                        fontSize = 16.sp,
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Right Tall Card: Grayscale Launcher App Icon
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(26.dp))
                .background(colors.surface)
                .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(26.dp)) else Modifier)
                .padding(18.dp)
        ) {
            val grayscale = remember {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            }
            Image(
                painter = painterResource(id = R.mipmap.ic_launcher_foreground),
                contentDescription = "Nothing Launcher icon",
                contentScale = ContentScale.Fit,
                colorFilter = grayscale,
                modifier = Modifier
                    .size(132.dp)
                    .clip(CircleShape)
            )
        }
    }

    Spacer(Modifier.height(12.dp))

    // 2x2 Hardware Spec Bento Cards
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SpecBentoCard(
            label = "Processor",
            value = specs.processor,
            modifier = Modifier.weight(1f)
        )
        SpecBentoCard(
            label = "RAM",
            value = specs.ram,
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(12.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        SpecBentoCard(
            label = "Storage",
            value = specs.storage,
            modifier = Modifier.weight(1f)
        )
        SpecBentoCard(
            label = "Android version",
            value = specs.androidVersion,
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(12.dp))

    // Build & Security Info Card
    NothingSettingsGroup {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "SOFTWARE DETAILS",
                color = colors.muted,
                fontSize = 10.sp,
                fontFamily = NothingDotFont,
                letterSpacing = 1.4.sp
            )
            Spacer(Modifier.height(10.dp))
            AboutMetaLine("Package", "com.pk3ju.nothinglauncher")
            Spacer(Modifier.height(6.dp))
            AboutMetaLine("Launcher build", "v8.4.0 · Zero-Root Compose")
            Spacer(Modifier.height(6.dp))
            AboutMetaLine("Security patch", specs.securityPatch)
        }
    }
}

@Composable
private fun NothingPhoneGlyphBackArt(
    frameColor: Color,
    glyphColor: Color,
    accentRed: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val phoneW = size.width * 0.72f
        val phoneH = size.height * 0.88f
        val left = (size.width - phoneW) / 2f
        val top = (size.height - phoneH) / 2f
        val corner = phoneW * 0.18f

        // Phone outer body
        drawRoundRect(
            color = frameColor.copy(alpha = 0.08f),
            topLeft = Offset(left, top),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(corner, corner)
        )
        drawRoundRect(
            color = frameColor.copy(alpha = 0.45f),
            topLeft = Offset(left, top),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = 2.dp.toPx())
        )

        // Camera island (top-left pill)
        val camW = phoneW * 0.28f
        val camH = phoneH * 0.24f
        val camLeft = left + phoneW * 0.12f
        val camTop = top + phoneH * 0.07f
        drawRoundRect(
            color = glyphColor.copy(alpha = 0.85f),
            topLeft = Offset(camLeft, camTop),
            size = Size(camW, camH),
            cornerRadius = CornerRadius(camW / 2f, camW / 2f),
            style = Stroke(width = 2.5.dp.toPx())
        )
        // Two camera lenses
        drawCircle(
            color = frameColor.copy(alpha = 0.55f),
            radius = camW * 0.28f,
            center = Offset(camLeft + camW / 2f, camTop + camH * 0.30f)
        )
        drawCircle(
            color = frameColor.copy(alpha = 0.55f),
            radius = camW * 0.28f,
            center = Offset(camLeft + camW / 2f, camTop + camH * 0.70f)
        )

        // Signature Nothing Red recording dot (top right)
        drawCircle(
            color = accentRed,
            radius = 3.5.dp.toPx(),
            center = Offset(left + phoneW * 0.78f, top + phoneH * 0.13f)
        )

        // Top-right diagonal Glyph strip
        drawLine(
            color = glyphColor.copy(alpha = 0.85f),
            start = Offset(left + phoneW * 0.62f, top + phoneH * 0.20f),
            end = Offset(left + phoneW * 0.82f, top + phoneH * 0.30f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Central wireless charging Glyph C-ring
        val ringR = phoneW * 0.26f
        val ringCenter = Offset(left + phoneW / 2f, top + phoneH * 0.52f)
        drawArc(
            color = glyphColor.copy(alpha = 0.9f),
            startAngle = -55f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(ringCenter.x - ringR, ringCenter.y - ringR),
            size = Size(ringR * 2f, ringR * 2f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // Bottom vertical charging Glyph bar + dot
        val cx = left + phoneW / 2f
        drawLine(
            color = glyphColor.copy(alpha = 0.85f),
            start = Offset(cx, top + phoneH * 0.76f),
            end = Offset(cx, top + phoneH * 0.86f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = glyphColor,
            radius = 2.5.dp.toPx(),
            center = Offset(cx, top + phoneH * 0.90f)
        )
    }
}

@Composable
private fun SpecBentoCard(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = NothingTheme.colors
    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .height(94.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(24.dp)) else Modifier)
            .padding(16.dp)
    ) {
        Text(
            text = label,
            color = colors.muted,
            fontSize = 12.sp,
            fontFamily = NothingSansFont
        )
        Text(
            text = value,
            color = colors.onSurface,
            fontSize = 15.sp,
            fontFamily = NothingSansFont,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AboutMetaLine(label: String, value: String) {
    val colors = NothingTheme.colors
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, color = colors.muted, fontSize = 13.sp, fontFamily = NothingSansFont)
        Text(
            text = value,
            color = colors.onSurface,
            fontSize = 13.sp,
            fontFamily = NothingSansFont,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class DeviceSpecs(
    val deviceName: String,
    val processor: String,
    val ram: String,
    val storage: String,
    val androidVersion: String,
    val securityPatch: String
)

private fun readDeviceSpecs(context: Context): DeviceSpecs {
    val manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
    val model = Build.MODEL
    val name = if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model"

    val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && Build.SOC_MODEL.isNotBlank()) {
        Build.SOC_MODEL
    } else {
        Build.HARDWARE.uppercase()
    }

    val ramText = try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val gb = (mi.totalMem / (1024.0 * 1024.0 * 1024.0)).roundToInt().coerceAtLeast(1)
        "$gb GB"
    } catch (_: Exception) {
        "—"
    }

    val storageText = try {
        val stat = StatFs(Environment.getDataDirectory().path)
        val totalGb = (stat.totalBytes / (1000.0 * 1000.0 * 1000.0)).roundToInt()
        val usedGb = ((stat.totalBytes - stat.availableBytes) / (1000.0 * 1000.0 * 1000.0)).roundToInt()
        "$usedGb / $totalGb GB"
    } catch (_: Exception) {
        "—"
    }

    return DeviceSpecs(
        deviceName = name,
        processor = soc,
        ram = ramText,
        storage = storageText,
        androidVersion = "Android ${Build.VERSION.RELEASE}",
        securityPatch = Build.VERSION.SECURITY_PATCH.ifBlank { "—" }
    )
}

@Composable
private fun SettingsSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit
) {
    val colors = NothingTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(colors.surface)
            .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(25.dp)) else Modifier)
            .padding(horizontal = 16.dp)
    ) {
        Icon(Icons.Default.Search, null, tint = colors.muted, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            cursorBrush = SolidColor(colors.red),
            textStyle = TextStyle(
                color = colors.onSurface,
                fontSize = 15.sp,
                fontFamily = NothingSansFont
            ),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text(placeholder, color = colors.muted, fontSize = 15.sp, fontFamily = NothingSansFont)
                }
                inner()
            }
        )
        if (query.isNotEmpty()) {
            Icon(
                Icons.Default.Close,
                "Clear",
                tint = colors.muted,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val colors = NothingTheme.colors
    Text(
        text = title,
        color = colors.muted,
        fontSize = 11.sp,
        fontFamily = NothingDotFont,
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun NothingSettingsGroup(content: @Composable () -> Unit) {
    val colors = NothingTheme.colors
    val cardBg = if (colors.surfaceStyle == "classic" && !colors.isLight) Color(0xFF141414) else colors.surface
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .then(
                if (colors.isLight || colors.surfaceStyle == "lucent") {
                    Modifier.border(1.dp, colors.hairline, RoundedCornerShape(24.dp))
                } else Modifier
            )
            .padding(vertical = 6.dp)
    ) {
        content()
    }
}

@Composable
private fun SettingsDivider() {
    Spacer(modifier = Modifier.height(2.dp))
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = NothingTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onSurface.copy(alpha = 0.88f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.onSurface,
                fontSize = 16.sp,
                fontFamily = NothingSansFont,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.muted,
                    fontSize = 12.sp,
                    fontFamily = NothingSansFont,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = NothingTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 13.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onSurface.copy(alpha = 0.88f),
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                color = colors.onSurface,
                fontSize = 15.sp,
                fontFamily = NothingSansFont,
                fontWeight = FontWeight.Normal
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.muted,
                    fontSize = 12.sp,
                    fontFamily = NothingSansFont
                )
            }
        }
        NothingPillSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = NothingTheme.colors
    val tint = if (isDestructive) colors.red else colors.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint.copy(alpha = 0.9f),
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = tint,
                fontSize = 15.sp,
                fontFamily = NothingSansFont,
                fontWeight = FontWeight.Normal
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = colors.muted,
                    fontSize = 12.sp,
                    fontFamily = NothingSansFont
                )
            }
        }
    }
}

@Composable
private fun ThemeModeCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) colors.onSurface else colors.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) colors.background else colors.onSurface,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            color = if (selected) colors.background else colors.onSurface,
            fontSize = 14.sp,
            fontFamily = NothingSansFont,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ModePillChip(
    label: String,
    selected: Boolean,
    accentRed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    val bg = when {
        selected && accentRed -> colors.red
        selected -> colors.onSurface
        else -> colors.surfaceElevated
    }
    val fg = when {
        selected && accentRed -> colors.onRed
        selected -> colors.background
        else -> colors.onSurface
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
            fontFamily = NothingSansFont,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AppDrawerSettingsContent(
    settings: LauncherSettings,
    prefs: LauncherPrefs,
    onOpenHiddenApps: () -> Unit
) {
    val colors = NothingTheme.colors
    val labelMuted = if (colors.isLight) colors.muted else Color(0xFF888888)

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Type of list",
            color = labelMuted,
            fontSize = 12.sp,
            fontFamily = NothingSansFont,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        )
        Spacer(Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            DrawerStyleWireframeCard(
                label = "Default",
                isSmart = false,
                selected = !settings.smartDrawerMode,
                onClick = { prefs.setSmartDrawerMode(false) },
                modifier = Modifier.weight(1f)
            )
            DrawerStyleWireframeCard(
                label = "Smart (Beta)",
                isSmart = true,
                selected = settings.smartDrawerMode,
                onClick = { prefs.setSmartDrawerMode(true) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = "Others",
            color = labelMuted,
            fontSize = 12.sp,
            fontFamily = NothingSansFont,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        )
        Spacer(Modifier.height(4.dp))

        // Row 1: Show app suggestions
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { prefs.setShowAppSuggestions(!settings.showAppSuggestions) }
                .padding(horizontal = 4.dp, vertical = 14.dp)
        ) {
            Text(
                text = "Show app suggestions",
                color = colors.onSurface,
                fontSize = 16.sp,
                fontFamily = NothingSansFont,
                modifier = Modifier.weight(1f)
            )
            NothingPillSwitch(
                checked = settings.showAppSuggestions,
                onCheckedChange = prefs::setShowAppSuggestions,
                monochrome = true
            )
        }

        // Row 2: Swipe up to start search
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { prefs.setSwipeUpToSearch(!settings.swipeUpToSearch) }
                .padding(horizontal = 4.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "Swipe up to start search",
                    color = colors.onSurface,
                    fontSize = 16.sp,
                    fontFamily = NothingSansFont
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Always show keyboard after swiping up on your Home Screen",
                    color = labelMuted,
                    fontSize = 12.sp,
                    fontFamily = NothingSansFont
                )
            }
            NothingPillSwitch(
                checked = settings.swipeUpToSearch,
                onCheckedChange = prefs::setSwipeUpToSearch,
                monochrome = true
            )
        }

        // Row 3: Hide app icons
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenHiddenApps)
                .padding(horizontal = 4.dp, vertical = 14.dp)
        ) {
            Text(
                text = "Hide app icons",
                color = colors.onSurface,
                fontSize = 16.sp,
                fontFamily = NothingSansFont
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Hide app icons from Home Screen and App Drawer",
                color = labelMuted,
                fontSize = 12.sp,
                fontFamily = NothingSansFont
            )
        }
    }
}

@Composable
private fun DrawerStyleWireframeCard(
    label: String,
    isSmart: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    val unselectedBorder = if (colors.isLight) colors.hairline else Color(0xFF2C2C2C)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (colors.isLight) colors.surface else Color(0xFF121214))
                .border(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) colors.onSurface else unselectedBorder,
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(10.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Top search bar pill wireframe (present in both Default and Smart cards)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .clip(CircleShape)
                        .background(if (colors.isLight) colors.surfaceElevated else Color(0xFF222226))
                )

                if (!isSmart) {
                    // Default: 5-dot suggestions strip over 4-dot app grid strip
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (colors.isLight) colors.surfaceElevated else Color(0xFF2A2A2E))
                            .padding(horizontal = 8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            repeat(5) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(colors.muted.copy(alpha = 0.65f))
                                )
                            }
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (colors.isLight) colors.surfaceElevated.copy(alpha = 0.7f) else Color(0xFF1E1E22))
                            .padding(horizontal = 12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            repeat(4) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(colors.muted.copy(alpha = 0.45f))
                                )
                            }
                        }
                    }
                } else {
                    // Smart (Beta): 2x2 dot folder block + 3-dot folder block
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    ) {
                        // Left 2x2 folder block
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (colors.isLight) colors.surfaceElevated else Color(0xFF26262A))
                                .padding(6.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(2) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        repeat(2) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.muted.copy(alpha = 0.55f))
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        // Right 3-dot category block (2 on left + 1 top-right)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (colors.isLight) colors.surfaceElevated.copy(alpha = 0.8f) else Color(0xFF202024))
                                .padding(6.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    repeat(2) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(colors.muted.copy(alpha = 0.50f))
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(colors.muted.copy(alpha = 0.50f))
                                    )
                                    Spacer(Modifier.size(10.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) colors.onSurface else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = label,
                color = if (selected) colors.background else colors.onSurface,
                fontSize = 12.sp,
                fontFamily = NothingSansFont,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
            )
        }
    }
}
