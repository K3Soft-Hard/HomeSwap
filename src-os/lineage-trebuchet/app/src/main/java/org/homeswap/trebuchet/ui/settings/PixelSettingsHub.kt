package org.homeswap.trebuchet.ui.settings

import android.app.role.RoleManager
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.Activity
import org.homeswap.trebuchet.BuildConfig
import org.homeswap.trebuchet.data.AppEntry
import org.homeswap.trebuchet.data.LauncherPreferences
import org.homeswap.trebuchet.data.LauncherSettings
import org.homeswap.trebuchet.data.QuickSettingsCorner
import org.homeswap.trebuchet.data.QuickSettingsTriggerMode
import org.homeswap.trebuchet.ui.icons.PixelIcons
import org.homeswap.trebuchet.ui.quicksettings.QuickSettingsEditorDialog
import org.homeswap.trebuchet.util.BiometricLockHelper
import org.homeswap.trebuchet.util.SafeIntents
import org.homeswap.trebuchet.util.WallpaperHelper

private enum class SettingsCategory(val title: String) {
    MAIN("Trebuchet"),
    HOME_SCREEN("Home screen"),
    QUICK_SETTINGS_BOX("Quick panel"),
    HIDDEN_APPS("Hidden apps"),
    LOCKED_APPS("Locked apps"),
    ABOUT("About"),
}

private enum class SegmentPosition {
    SINGLE,
    TOP,
    MIDDLE,
    BOTTOM,
    ;

    fun shape(): Shape = when (this) {
        SINGLE -> RoundedCornerShape(16.dp)
        TOP -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
        MIDDLE -> RoundedCornerShape(4.dp)
        BOTTOM -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    }
}

private fun segmentFor(index: Int, count: Int): SegmentPosition = when {
    count <= 1 -> SegmentPosition.SINGLE
    index == 0 -> SegmentPosition.TOP
    index == count - 1 -> SegmentPosition.BOTTOM
    else -> SegmentPosition.MIDDLE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PixelSettingsHub(
    allApps: List<AppEntry>,
    settings: LauncherSettings,
    preferences: LauncherPreferences,
    onDeleteAppWidgetIds: (List<Int>) -> Unit = {},
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var currentCategory by remember { mutableStateOf(SettingsCategory.MAIN) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showQuickSettingsEditor by remember { mutableStateOf(false) }
    var hideQuery by remember { mutableStateOf("") }
    var lockQuery by remember { mutableStateOf("") }
    val filteredHideApps = remember(allApps, hideQuery) {
        val q = hideQuery.trim().lowercase()
        if (q.isEmpty()) allApps else allApps.filter { it.label.lowercase().contains(q) }
    }
    val realApps = remember(allApps) { allApps.filterNot { it.isBuiltIn } }
    val filteredLockApps = remember(realApps, lockQuery) {
        val q = lockQuery.trim().lowercase()
        if (q.isEmpty()) realApps else realApps.filter { it.label.lowercase().contains(q) }
    }

    val biometricFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            currentCategory = SettingsCategory.LOCKED_APPS
        }
    }

    BackHandler(enabled = currentCategory != SettingsCategory.MAIN) {
        currentCategory = SettingsCategory.MAIN
    }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { _ -> }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = WallpaperHelper.saveCustomWallpaperAsync(context, uri)
                if (savedPath != null) preferences.setCustomWallpaperPath(savedPath)
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            try {
                val json = preferences.exportToJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                android.widget.Toast.makeText(context, "Exported settings & home screen", android.widget.Toast.LENGTH_SHORT).show()
            } catch (_: Throwable) {
                android.widget.Toast.makeText(context, "Export failed", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                val ok = if (json != null) preferences.importFromJson(json) else false
                android.widget.Toast.makeText(
                    context,
                    if (ok) "Imported settings & home screen" else "Invalid backup file",
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            } catch (_: Throwable) {
                android.widget.Toast.makeText(context, "Import failed", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    val isDark = isSystemInDarkTheme()
    val settingsColorScheme = remember(isDark) {
        if (isDark) {
            darkColorScheme(
                primary = Color(0xFFD8D19A),
                onPrimary = Color(0xFF3A3612),
                primaryContainer = Color(0xFF4F4A20),
                onPrimaryContainer = Color(0xFFF5EEA8),
                secondary = Color(0xFFC5C4B4),
                onSecondary = Color(0xFF2E2F24),
                secondaryContainer = Color(0xFF454639),
                onSecondaryContainer = Color(0xFFE2E0D0),
                background = Color(0xFF11110E),
                onBackground = Color(0xFFE8E8E2),
                surface = Color(0xFF11110E),
                onSurface = Color(0xFFE8E8E2),
                surfaceContainerLowest = Color(0xFF11110E),
                surfaceContainerLow = Color(0xFF11110E),
                surfaceContainer = Color(0xFF1A1A16),
                surfaceContainerHigh = Color(0xFF24241E),
                surfaceVariant = Color(0xFF2A2A24),
                onSurfaceVariant = Color(0xFFA0A096),
                outline = Color(0xFF4C4C44),
                outlineVariant = Color(0xFF2E2E28),
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF5D5928),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFE5DFA6),
                onPrimaryContainer = Color(0xFF1B1900),
                secondary = Color(0xFF5F5E4E),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFE5E3CE),
                onSecondaryContainer = Color(0xFF1C1C10),
                background = Color(0xFFFAFAFA),
                onBackground = Color(0xFF1A1A1A),
                surface = Color(0xFFFAFAFA),
                onSurface = Color(0xFF1A1A1A),
                surfaceContainerLowest = Color(0xFFFAFAFA),
                surfaceContainerLow = Color(0xFFFAFAFA),
                surfaceContainer = Color(0xFFF0F0F0),
                surfaceContainerHigh = Color(0xFFE6E6E6),
                surfaceVariant = Color(0xFFE6E6E6),
                onSurfaceVariant = Color(0xFF5F6368),
                outline = Color(0xFFBDBDBD),
                outlineVariant = Color(0xFFE0E0E0),
            )
        }
    }

    MaterialTheme(colorScheme = settingsColorScheme) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = currentCategory.title,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                if (currentCategory != SettingsCategory.MAIN) {
                                    currentCategory = SettingsCategory.MAIN
                                } else {
                                    onClose()
                                }
                            },
                            modifier = Modifier.padding(start = 4.dp),
                        ) {
                            Icon(
                                imageVector = if (currentCategory == SettingsCategory.MAIN) PixelIcons.Close else PixelIcons.ArrowBack,
                                contentDescription = if (currentCategory == SettingsCategory.MAIN) "Close" else "Back",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                when (currentCategory) {
                    SettingsCategory.MAIN -> {
                        item { SectionLabel("Launcher") }
                        item {
                            CategoryMenuRow(
                                position = SegmentPosition.TOP,
                                icon = PixelIcons.Grid,
                                badgeBg = Color(0xFFF6C28B),
                                badgeTint = Color(0xFF3E2712),
                                title = "Home screen",
                                subtitle = "${settings.gridColumns}×${settings.gridRows} · ${if (settings.showHomeLabels) "Labels on" else "Labels off"}",
                                onClick = { currentCategory = SettingsCategory.HOME_SCREEN },
                            )
                        }
                        item {
                            CategoryMenuRow(
                                position = SegmentPosition.MIDDLE,
                                icon = PixelIcons.Display,
                                badgeBg = Color(0xFF80DEEA),
                                badgeTint = Color(0xFF00363D),
                                title = "Quick panel",
                                subtitle = if (settings.quickSettingsEnabled) {
                                    if (settings.quickSettingsSwipeAnywhere) "Swipe anywhere · ${settings.quickSettingsCorner.label}"
                                    else "${settings.quickSettingsCorner.label} · ${settings.quickSettingsTriggerMode.label}"
                                } else {
                                    "Off"
                                },
                                onClick = { currentCategory = SettingsCategory.QUICK_SETTINGS_BOX },
                            )
                        }
                        item {
                            CategoryMenuRow(
                                position = SegmentPosition.MIDDLE,
                                icon = PixelIcons.VisibilityOff,
                                badgeBg = Color(0xFFA8C7FA),
                                badgeTint = Color(0xFF062E6F),
                                title = "Hidden apps",
                                subtitle = if (settings.hiddenApps.isEmpty()) "No apps hidden" else "${settings.hiddenApps.size} hidden",
                                onClick = { currentCategory = SettingsCategory.HIDDEN_APPS },
                            )
                        }
                        item {
                            CategoryMenuRow(
                                position = SegmentPosition.BOTTOM,
                                icon = PixelIcons.Lock,
                                badgeBg = Color(0xFFBCECEB),
                                badgeTint = Color(0xFF002021),
                                title = "Locked apps",
                                subtitle = if (settings.lockedApps.isEmpty()) "No apps locked" else "${settings.lockedApps.size} locked",
                                onClick = {
                                    BiometricLockHelper.authenticate(
                                        activity = context as? Activity,
                                        title = "Locked apps",
                                        subtitle = "Verify identity to manage locked apps",
                                        fallbackIntentLauncher = { intent -> biometricFallbackLauncher.launch(intent) },
                                        onSuccess = { currentCategory = SettingsCategory.LOCKED_APPS },
                                    )
                                },
                            )
                        }

                        item { SectionLabel("Device & system") }
                        item {
                            ActionRow(
                                position = SegmentPosition.TOP,
                                icon = PixelIcons.Settings,
                                badgeBg = Color(0xFF90CAF9),
                                badgeTint = Color(0xFF0A3055),
                                title = "Device settings",
                                subtitle = "Open Android System Settings directly",
                                onClick = {
                                    SafeIntents.openSystemSettings(context, Settings.ACTION_SETTINGS, "Device settings")
                                },
                            )
                        }
                        item {
                            CategoryMenuRow(
                                position = SegmentPosition.BOTTOM,
                                icon = PixelIcons.Info,
                                badgeBg = Color(0xFFDCE1E8),
                                badgeTint = Color(0xFF1E252B),
                                title = "About",
                                subtitle = "Trebuchet v${BuildConfig.VERSION_NAME}",
                                onClick = { currentCategory = SettingsCategory.ABOUT },
                            )
                        }
                    }

                    SettingsCategory.HOME_SCREEN -> {
                        item { SectionLabel("Grid & layout") }
                        item {
                            SegmentedBox(SegmentPosition.TOP) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                ) {
                                    Text("Grid columns (${settings.gridColumns})", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    Spacer(Modifier.height(6.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        (4..9).forEach { cols ->
                                            FilterChip(
                                                selected = settings.gridColumns == cols,
                                                onClick = { preferences.setGridColumns(cols) },
                                                label = { Text("$cols") },
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text("Grid rows (${settings.gridRows})", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                    Spacer(Modifier.height(6.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        (4..8).forEach { r ->
                                            FilterChip(
                                                selected = settings.gridRows == r,
                                                onClick = { preferences.setGridRows(r) },
                                                label = { Text("$r") },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            SwitchRow(
                                position = SegmentPosition.MIDDLE,
                                icon = PixelIcons.Edit,
                                badgeBg = Color(0xFFF2B8E5),
                                badgeTint = Color(0xFF42153A),
                                title = "Show icon labels",
                                subtitle = "Display app names under icons",
                                checked = settings.showHomeLabels,
                                onCheckedChange = { preferences.setShowHomeLabels(it) },
                            )
                        }
                        item {
                            SwitchRow(
                                position = SegmentPosition.MIDDLE,
                                icon = PixelIcons.Refresh,
                                badgeBg = Color(0xFFC8E6C9),
                                badgeTint = Color(0xFF1B5E20),
                                title = "Loop home screen pages",
                                subtitle = "Swipe continuously from last page back to first",
                                checked = settings.loopHomePages,
                                onCheckedChange = { preferences.setLoopHomePages(it) },
                            )
                        }
                        item {
                            SwitchRow(
                                position = SegmentPosition.MIDDLE,
                                icon = PixelIcons.Home,
                                badgeBg = Color(0xFFD0E4FF),
                                badgeTint = Color(0xFF062E6F),
                                title = "Page indicator dots",
                                subtitle = "Show page dots above the dock when multiple screens exist",
                                checked = settings.showPageIndicator,
                                onCheckedChange = { preferences.setShowPageIndicator(it) },
                            )
                        }
                        item {
                            SwitchRow(
                                position = SegmentPosition.MIDDLE,
                                icon = PixelIcons.Display,
                                badgeBg = Color(0xFFD7CCF8),
                                badgeTint = Color(0xFF28175C),
                                title = "Rotate to landscape",
                                subtitle = "Allow home screen to rotate with device orientation",
                                checked = settings.allowHomeRotation,
                                onCheckedChange = { preferences.setAllowHomeRotation(it) },
                            )
                        }
                        item {
                            SwitchRow(
                                position = SegmentPosition.MIDDLE,
                                icon = PixelIcons.Palette,
                                badgeBg = Color(0xFFB7E5C4),
                                badgeTint = Color(0xFF0A3818),
                                title = "Themed icons",
                                subtitle = "Tint icons using wallpaper cyan/accent colors",
                                checked = settings.themedIcons,
                                onCheckedChange = { preferences.setThemedIcons(it) },
                            )
                        }
                        item {
                            val hasCustomWall = settings.customWallpaperPath != null
                            ActionRow(
                                position = SegmentPosition.MIDDLE,
                                icon = PixelIcons.Wallpaper,
                                badgeBg = Color(0xFFFAD269),
                                badgeTint = Color(0xFF3F2E00),
                                title = "Launcher-only wallpaper",
                                subtitle = if (hasCustomWall) {
                                    "Custom launcher wallpaper active (tap to change)"
                                } else {
                                    "Pick an image only for Trebuchet (or use default Trebuchet wallpaper)"
                                },
                                onClick = {
                                    wallpaperPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                            )
                        }
                        if (!WallpaperHelper.isSystemWallpaper(settings.customWallpaperPath)) {
                            item {
                                ActionRow(
                                    position = SegmentPosition.MIDDLE,
                                    icon = PixelIcons.Wallpaper,
                                    badgeBg = Color(0xFFB3E5FC),
                                    badgeTint = Color(0xFF01579B),
                                    title = "Use system wallpaper",
                                    subtitle = "Show your Android system / live wallpaper behind Trebuchet",
                                    onClick = {
                                        WallpaperHelper.clearCustomWallpaper(context)
                                        preferences.setCustomWallpaperPath(WallpaperHelper.SYSTEM_WALLPAPER_SENTINEL)
                                    },
                                )
                            }
                        }
                        if (settings.customWallpaperPath != null) {
                            item {
                                ActionRow(
                                    position = SegmentPosition.MIDDLE,
                                    icon = PixelIcons.Close,
                                    badgeBg = Color(0xFFF2B8B5),
                                    badgeTint = Color(0xFF601410),
                                    title = "Use Trebuchet wallpaper",
                                    subtitle = "Restore built-in Trebuchet default wallpaper",
                                    onClick = {
                                        WallpaperHelper.clearCustomWallpaper(context)
                                        preferences.setCustomWallpaperPath(null)
                                    },
                                )
                            }
                        }
                        item {
                            ActionRow(
                                position = SegmentPosition.BOTTOM,
                                icon = PixelIcons.Refresh,
                                badgeBg = Color(0xFFF2B8B5),
                                badgeTint = Color(0xFF601410),
                                title = "Reset home layout",
                                subtitle = "Restore default 4×5 grid, clock widget, and dock",
                                onClick = { showResetDialog = true },
                            )
                        }
                        item { SectionLabel("Backup & restore") }
                        item {
                            ActionRow(
                                position = SegmentPosition.TOP,
                                icon = PixelIcons.ArrowRight,
                                badgeBg = Color(0xFFC8E6C9),
                                badgeTint = Color(0xFF1B5E20),
                                title = "Export settings & home screen",
                                subtitle = "Save layout, dock, and preferences to a JSON file",
                                onClick = { exportLauncher.launch("trebuchet-backup.json") },
                            )
                        }
                        item {
                            ActionRow(
                                position = SegmentPosition.BOTTOM,
                                icon = PixelIcons.Add,
                                badgeBg = Color(0xFFD0E4FF),
                                badgeTint = Color(0xFF062E6F),
                                title = "Import settings & home screen",
                                subtitle = "Restore layout and preferences from a JSON file",
                                onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            )
                        }
                    }

                    SettingsCategory.QUICK_SETTINGS_BOX -> {
                        item { SectionLabel("Quick Settings panel") }
                        item {
                            SwitchRow(
                                position = if (settings.quickSettingsEnabled) SegmentPosition.TOP else SegmentPosition.SINGLE,
                                icon = PixelIcons.Display,
                                badgeBg = Color(0xFF80DEEA),
                                badgeTint = Color(0xFF00363D),
                                title = "Enable Quick Settings panel",
                                subtitle = "In-launcher Pixel Quick Settings shade (zero overlay permission)",
                                checked = settings.quickSettingsEnabled,
                                onCheckedChange = { preferences.setQuickSettingsEnabled(it) },
                            )
                        }
                        if (settings.quickSettingsEnabled) {
                            item {
                                SwitchRow(
                                    position = SegmentPosition.MIDDLE,
                                    icon = PixelIcons.ArrowDown,
                                    badgeBg = Color(0xFFA8C7FA),
                                    badgeTint = Color(0xFF062E6F),
                                    title = "Swipe down anywhere on Home",
                                    subtitle = "Pull down anywhere on the home screen to open Quick Settings",
                                    checked = settings.quickSettingsSwipeAnywhere,
                                    onCheckedChange = { preferences.setQuickSettingsSwipeAnywhere(it) },
                                )
                            }
                            item {
                                SegmentedBox(SegmentPosition.BOTTOM) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                    ) {
                                        Text("Corner box trigger", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            QuickSettingsTriggerMode.entries.forEach { mode ->
                                                FilterChip(
                                                    selected = settings.quickSettingsTriggerMode == mode,
                                                    onClick = { preferences.setQuickSettingsTriggerMode(mode) },
                                                    label = { Text(mode.label) },
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(12.dp))
                                        Text("Anchor corner", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            QuickSettingsCorner.entries.forEach { corner ->
                                                FilterChip(
                                                    selected = settings.quickSettingsCorner == corner,
                                                    onClick = { preferences.setQuickSettingsCorner(corner) },
                                                    label = { Text(corner.label) },
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(14.dp))
                                        Text("Box size (${settings.quickSettingsBoxSizeDp} dp)", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                        Text(
                                            "Drag the dashed box on screen to position the corner trigger",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Slider(
                                            value = settings.quickSettingsBoxSizeDp.toFloat(),
                                            onValueChange = { preferences.setQuickSettingsBoxSizeDp(it.toInt()) },
                                            valueRange = 48f..140f,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(
                                                selected = settings.quickSettingsBoxSizeDp <= 56,
                                                onClick = {
                                                    preferences.setQuickSettingsBoxSizeDp(52)
                                                    preferences.setQuickSettingsBoxOffset(0f, 0f)
                                                },
                                                label = { Text("Compact") },
                                            )
                                            FilterChip(
                                                selected = settings.quickSettingsBoxSizeDp in 57..90,
                                                onClick = {
                                                    preferences.setQuickSettingsBoxSizeDp(72)
                                                    preferences.setQuickSettingsBoxOffset(0f, 0f)
                                                },
                                                label = { Text("Pixel Default") },
                                            )
                                            FilterChip(
                                                selected = settings.quickSettingsBoxSizeDp > 90,
                                                onClick = {
                                                    preferences.setQuickSettingsBoxSizeDp(112)
                                                    preferences.setQuickSettingsBoxOffset(0f, 0f)
                                                },
                                                label = { Text("Large") },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsCategory.HIDDEN_APPS -> {
                        item { SectionLabel("Visibility (${settings.hiddenApps.size} hidden)") }
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = PixelIcons.Search,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (hideQuery.isEmpty()) {
                                            Text(
                                                "Search apps…",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 15.sp,
                                            )
                                        }
                                        BasicTextField(
                                            value = hideQuery,
                                            onValueChange = { hideQuery = it },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontSize = 15.sp,
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    if (hideQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { hideQuery = "" },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = PixelIcons.Close,
                                                contentDescription = "Clear",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        val next = settings.hiddenApps + filteredHideApps.map { it.key }
                                        preferences.setHiddenApps(next)
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Hide all")
                                }
                                FilledTonalButton(
                                    onClick = {
                                        val toShow = filteredHideApps.map { it.key }.toSet()
                                        preferences.setHiddenApps(settings.hiddenApps - toShow)
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Show all")
                                }
                            }
                        }
                        items(filteredHideApps.size) { index ->
                            val app = filteredHideApps[index]
                            val isHidden = app.key in settings.hiddenApps
                            SegmentedBox(segmentFor(index, filteredHideApps.size)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { preferences.toggleHiddenApp(app.key) }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = isHidden,
                                        onCheckedChange = { preferences.toggleHiddenApp(app.key) },
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    SettingsCategory.LOCKED_APPS -> {
                        item { SectionLabel("Protected with system biometrics (${settings.lockedApps.size} locked)") }
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = PixelIcons.Search,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (lockQuery.isEmpty()) {
                                            Text(
                                                "Search apps…",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 15.sp,
                                            )
                                        }
                                        BasicTextField(
                                            value = lockQuery,
                                            onValueChange = { lockQuery = it },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontSize = 15.sp,
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    if (lockQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { lockQuery = "" },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = PixelIcons.Close,
                                                contentDescription = "Clear",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        val next = settings.lockedApps + filteredLockApps.map { it.key }
                                        preferences.setLockedApps(next)
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Lock all")
                                }
                                FilledTonalButton(
                                    onClick = {
                                        val toUnlock = filteredLockApps.map { it.key }.toSet()
                                        preferences.setLockedApps(settings.lockedApps - toUnlock)
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Unlock all")
                                }
                            }
                        }
                        items(filteredLockApps.size) { index ->
                            val app = filteredLockApps[index]
                            val isLocked = app.key in settings.lockedApps
                            SegmentedBox(segmentFor(index, filteredLockApps.size)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { preferences.toggleLockedApp(app.key) }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = isLocked,
                                        onCheckedChange = { preferences.toggleLockedApp(app.key) },
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    SettingsCategory.ABOUT -> {
                        item { SectionLabel("Launcher") }
                        item {
                            SegmentedBox(SegmentPosition.TOP) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = PixelIcons.Home,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column {
                                        Text(
                                            "Trebuchet Launcher",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            "Custom modern remake (unofficial)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            SegmentedBox(SegmentPosition.BOTTOM) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        "Version",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(18.dp)) }
            }
        }

        // Live draggable dashed trigger box overlay when Quick panel sub-page is open
        if (currentCategory == SettingsCategory.QUICK_SETTINGS_BOX && settings.quickSettingsEnabled) {
            val boxW = settings.quickSettingsBoxSizeDp.dp
            val boxH = (settings.quickSettingsBoxSizeDp * 0.78f).dp
            val maxOffX = (maxWidth - boxW).coerceAtLeast(1.dp)
            val maxOffY = (maxHeight * 0.55f).coerceAtLeast(1.dp)
            val maxOffXPx = with(density) { maxOffX.toPx() }
            val maxOffYPx = with(density) { maxOffY.toPx() }
            val liveBoxX by rememberUpdatedState(settings.quickSettingsBoxOffsetX)
            val liveBoxY by rememberUpdatedState(settings.quickSettingsBoxOffsetY)
            val liveCorner by rememberUpdatedState(settings.quickSettingsCorner)

            val xOff = if (settings.quickSettingsCorner == QuickSettingsCorner.TOP_RIGHT) {
                -(maxOffX * settings.quickSettingsBoxOffsetX)
            } else {
                maxOffX * settings.quickSettingsBoxOffsetX
            }
            val yOff = maxOffY * settings.quickSettingsBoxOffsetY
            val cornerAlign = if (settings.quickSettingsCorner == QuickSettingsCorner.TOP_RIGHT) {
                Alignment.TopEnd
            } else {
                Alignment.TopStart
            }
            val primaryColor = MaterialTheme.colorScheme.primary

            Box(
                modifier = Modifier
                    .align(cornerAlign)
                    .statusBarsPadding()
                    .offset(x = xOff, y = yOff)
                    .size(width = boxW, height = boxH)
                    .pointerInput(Unit) {
                        var accumX = 0f
                        var accumY = 0f
                        detectDragGestures(
                            onDragStart = {
                                accumX = liveBoxX
                                accumY = liveBoxY
                            },
                            onDrag = { _, dragAmount ->
                                val dxNorm = dragAmount.x / maxOffXPx
                                val dyNorm = dragAmount.y / maxOffYPx
                                accumX = if (liveCorner == QuickSettingsCorner.TOP_RIGHT) {
                                    (accumX - dxNorm).coerceIn(0f, 1f)
                                } else {
                                    (accumX + dxNorm).coerceIn(0f, 1f)
                                }
                                accumY = (accumY + dyNorm).coerceIn(0f, 1f)
                                preferences.setQuickSettingsBoxOffset(accumX, accumY)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = primaryColor.copy(alpha = 0.22f),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    )
                    drawRoundRect(
                        color = primaryColor,
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                        ),
                    )
                }
                Text(
                    text = "DRAG",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                )
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset home layout?") },
            text = { Text("This restores the default 4×5 grid, Trebuchet Clock widget, and bottom dock.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val orphanedIds = preferences.resetHomeLayout()
                        onDeleteAppWidgetIds(orphanedIds)
                        showResetDialog = false
                    },
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showQuickSettingsEditor) {
        QuickSettingsEditorDialog(
            settings = settings,
            preferences = preferences,
            onDismiss = { showQuickSettingsEditor = false },
        )
    }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 6.dp),
    )
}

@Composable
private fun SegmentedBox(
    @Suppress("UNUSED_PARAMETER") position: SegmentPosition,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    ) {
        content()
    }
}

@Composable
private fun CategoryMenuRow(
    @Suppress("UNUSED_PARAMETER") position: SegmentPosition,
    @Suppress("UNUSED_PARAMETER") icon: ImageVector,
    @Suppress("UNUSED_PARAMETER") badgeBg: Color,
    @Suppress("UNUSED_PARAMETER") badgeTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ActionRow(
    @Suppress("UNUSED_PARAMETER") position: SegmentPosition,
    @Suppress("UNUSED_PARAMETER") icon: ImageVector,
    @Suppress("UNUSED_PARAMETER") badgeBg: Color,
    @Suppress("UNUSED_PARAMETER") badgeTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    @Suppress("UNUSED_PARAMETER") position: SegmentPosition,
    @Suppress("UNUSED_PARAMETER") icon: ImageVector,
    @Suppress("UNUSED_PARAMETER") badgeBg: Color,
    @Suppress("UNUSED_PARAMETER") badgeTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
