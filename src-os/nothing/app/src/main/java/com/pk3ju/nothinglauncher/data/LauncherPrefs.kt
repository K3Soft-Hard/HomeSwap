package com.pk3ju.nothinglauncher.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class QuickPanelItem(
    val id: String,
    val tileId: String,
    val col: Int,
    val row: Int,
    val colSpan: Int = 1,
    val rowSpan: Int = 1
)

data class LauncherSettings(
    val isLightTheme: Boolean = false,
    val iconStyleMode: String = LauncherPrefs.ICON_STYLE_NOTHING_BW,
    val circleIcons: Boolean = true,
    val showLabels: Boolean = false,
    val gridColumns: Int = 4,
    val gridRows: Int = 6,
    val dockSlots: Int = 4,
    val dockScale: Float = 1.0f,
    val showDockSearchBar: Boolean = true,
    val dockQsbWidgetId: Int = -1,
    val iconScale: Float = 1.0f,
    val widgetTextScale: Float = 1.0f,
    val drawerGridMode: Boolean = true,
    val drawerSortMode: String = LauncherPrefs.DRAWER_SORT_ALPHA,
    val appUsageCounts: Map<String, Int> = emptyMap(),
    val showPageIndicator: Boolean = true,
    val loopHomePages: Boolean = false,
    val wallpaperAtmosphere: Boolean = false,
    val wallpaperGlass: Boolean = false,
    val smartDrawerMode: Boolean = false,
    val showAppSuggestions: Boolean = false,
    val swipeUpToSearch: Boolean = false,
    val themeSurfaceStyle: String = LauncherPrefs.THEME_STYLE_CLASSIC,
    val themeAccentColor: String = LauncherPrefs.ACCENT_RED,
    val iconsHomeOnly: Boolean = false,
    val searchBarMode: String = LauncherPrefs.SEARCH_MODE_APP,
    val wallpaperPreset: String = LauncherPrefs.WALLPAPER_GLASS,
    val customWallpaperPath: String? = null,
    val wallpaperScale: Float = 1f,
    val wallpaperOffsetX: Float = 0f,
    val wallpaperOffsetY: Float = 0f,
    val wallpaperDimAlpha: Float = 0.25f,
    val pageCount: Int = 2,
    val mainPage: Int = 0,
    val homeItems: List<HomeItem> = emptyList(),
    val dockPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val hasSeededLayout: Boolean = false,
    val quickNoteText: String = "Tap to write a note",
    val checklistStates: List<Boolean> = listOf(false, false, false),
    val checklistLabels: List<String> = listOf("Check schedule", "Reply messages", "Focus session"),
    val waterCups: Int = 3,
    val habitMask: Int = 0b0011101,
    val moodIndex: Int = 3,
    val weatherCity: String = "",
    val openWeatherApiKey: String = "",
    val weatherUseFahrenheit: Boolean = false,
    val weatherUseGps: Boolean = false,
    val weatherSavedCities: List<String> = emptyList(),
    val allowLandscape: Boolean = false,
    val isBwColorScheme: Boolean = false,
    val quickSettingsEnabled: Boolean = false,
    val quickSettingsTriggerMode: String = LauncherPrefs.QS_TRIGGER_TAP,
    val quickSettingsCorner: String = LauncherPrefs.QS_CORNER_TOP_RIGHT,
    val quickSettingsTiles: List<String> = LauncherPrefs.DEFAULT_QS_TILES,
    val quickSettingsItems: List<QuickPanelItem> = LauncherPrefs.DEFAULT_QS_ITEMS,
    val quickSettingsBoxX: Float = 1f,
    val quickSettingsBoxY: Float = 0f,
    val quickSettingsBoxScale: Float = 1f,
    val quickSettingsAnywhere: Boolean = false,
    val glyphDesigns: List<GlyphDesign> = GlyphPresets.builtInDesigns(),
    val activeGlyphDesignId: String = "preset_time",
    val widgetGlyphMap: Map<String, String> = emptyMap(),
    val glyphTapAction: String = LauncherPrefs.GLYPH_TAP_EDITOR,
    val glyphTapAppPackage: String = "",
    val glyphShowTimer: Boolean = false,
    val glyphTimerSeconds: Int = 600,
    val glyphTimerMuteAlarm: Boolean = false,
    val glyphTimerNonce: Long = 0L
) {
    val monochromeIcons: Boolean get() = iconStyleMode != LauncherPrefs.ICON_STYLE_SYSTEM
    val redAccentIcons: Boolean get() = iconStyleMode == LauncherPrefs.ICON_STYLE_NOTHING_RED

    val activeGlyphDesign: GlyphDesign
        get() = glyphDesigns.firstOrNull { it.id == activeGlyphDesignId }
            ?: glyphDesigns.firstOrNull()
            ?: GlyphPresets.timeClockPreset()

    fun designForWidget(widgetId: String): GlyphDesign {
        val id = widgetGlyphMap[widgetId] ?: activeGlyphDesignId
        return glyphDesigns.firstOrNull { it.id == id } ?: activeGlyphDesign
    }
}

class LauncherPrefs(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val isTabletDefault: Boolean =
        appContext.resources.configuration.smallestScreenWidthDp >= 600

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private fun readSettings(): LauncherSettings {
        val dock = prefs.getString(KEY_DOCK_PACKAGES, null)
            ?.split("|")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

        val hidden = prefs.getString(KEY_HIDDEN_PACKAGES, null)
            ?.split("|")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()

        val items = HomeItemSerializer.decode(prefs.getString(KEY_HOME_ITEMS_JSON, null))
        val pageCount = prefs.getInt(KEY_PAGE_COUNT, 2).coerceIn(1, 7)
        val mainPage = prefs.getInt(KEY_MAIN_PAGE, 0).coerceIn(0, pageCount - 1)

        val checkStates = prefs.getString(KEY_CHECKLIST_STATES, "0,0,0")
            ?.split(",")
            ?.map { it == "1" }
            ?.take(3)
            ?.let { if (it.size == 3) it else listOf(false, false, false) }
            ?: listOf(false, false, false)

        val defaultCols = if (isTabletDefault) 6 else 4
        val defaultRows = if (isTabletDefault) 5 else 6
        val defaultDock = if (isTabletDefault) 5 else 4
        val defaultTextScale = if (isTabletDefault) 1.20f else 1.0f

        val legacyMono = prefs.getBoolean(KEY_MONOCHROME, true)
        val savedIconMode = prefs.getString(KEY_ICON_STYLE_MODE, null)
            ?: if (legacyMono) ICON_STYLE_NOTHING_BW else ICON_STYLE_SYSTEM

        return LauncherSettings(
            isLightTheme = prefs.getBoolean(KEY_LIGHT_THEME, false),
            iconStyleMode = savedIconMode,
            circleIcons = prefs.getBoolean(KEY_CIRCLE_ICONS, true),
            showLabels = prefs.getBoolean(KEY_SHOW_LABELS, false),
            gridColumns = prefs.getInt(KEY_GRID_COLUMNS, defaultCols).coerceIn(4, 12),
            gridRows = prefs.getInt(KEY_GRID_ROWS, defaultRows).coerceIn(4, 12),
            dockSlots = prefs.getInt(KEY_DOCK_SLOTS, defaultDock).coerceIn(4, 6),
            dockScale = prefs.getFloat(KEY_DOCK_SCALE, if (isTabletDefault) 1.12f else 1.0f).coerceIn(0.75f, 1.40f),
            showDockSearchBar = prefs.getBoolean(KEY_SHOW_DOCK_SEARCH, true),
            dockQsbWidgetId = prefs.getInt(KEY_DOCK_QSB_WIDGET_ID, -1),
            iconScale = prefs.getFloat(KEY_ICON_SCALE, 1.0f).coerceIn(0.85f, 1.15f),
            widgetTextScale = prefs.getFloat(KEY_WIDGET_TEXT_SCALE, defaultTextScale).coerceIn(0.80f, 1.45f),
            drawerGridMode = prefs.getBoolean(KEY_DRAWER_GRID, true),
            wallpaperPreset = prefs.getString(KEY_WALLPAPER_PRESET, WALLPAPER_GLASS) ?: WALLPAPER_GLASS,
            customWallpaperPath = prefs.getString(KEY_WALLPAPER_PATH, null),
            wallpaperScale = prefs.getFloat(KEY_WALLPAPER_SCALE, 1f).coerceIn(1f, 3.5f),
            wallpaperOffsetX = prefs.getFloat(KEY_WALLPAPER_OFFSET_X, 0f),
            wallpaperOffsetY = prefs.getFloat(KEY_WALLPAPER_OFFSET_Y, 0f),
            wallpaperDimAlpha = prefs.getFloat(KEY_WALLPAPER_DIM, 0.25f).coerceIn(0f, 0.8f),
            pageCount = pageCount,
            mainPage = mainPage,
            homeItems = items,
            dockPackages = dock,
            hiddenPackages = hidden,
            hasSeededLayout = prefs.getBoolean(KEY_HAS_SEEDED_V3, false),
            quickNoteText = prefs.getString(KEY_QUICK_NOTE, "Tap to write a note") ?: "Tap to write a note",
            checklistStates = checkStates,
            waterCups = prefs.getInt(KEY_WATER_CUPS, 3).coerceIn(0, 8),
            habitMask = prefs.getInt(KEY_HABIT_MASK, 0b0011101),
            moodIndex = prefs.getInt(KEY_MOOD_INDEX, 3).coerceIn(0, 4),
            weatherCity = prefs.getString(KEY_WEATHER_CITY, "") ?: "",
            openWeatherApiKey = prefs.getString(KEY_OPENWEATHER_KEY, "") ?: "",
            weatherUseFahrenheit = prefs.getBoolean(KEY_WEATHER_FAHRENHEIT, false),
            weatherUseGps = prefs.getBoolean(KEY_WEATHER_USE_GPS, false),
            weatherSavedCities = prefs.getString(KEY_WEATHER_SAVED_CITIES, "")
                ?.split("|")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList(),
            allowLandscape = prefs.getBoolean(KEY_ALLOW_LANDSCAPE, false),
            isBwColorScheme = prefs.getBoolean(KEY_BW_COLOR_SCHEME, false),
            quickSettingsEnabled = prefs.getBoolean(KEY_QS_ENABLED, false),
            quickSettingsTriggerMode = prefs.getString(KEY_QS_TRIGGER_MODE, QS_TRIGGER_TAP) ?: QS_TRIGGER_TAP,
            quickSettingsCorner = prefs.getString(KEY_QS_CORNER, QS_CORNER_TOP_RIGHT) ?: QS_CORNER_TOP_RIGHT,
            quickSettingsTiles = prefs.getString(KEY_QS_TILES, null)
                ?.split("|")?.map { it.trim() }?.filter { it.isNotEmpty() }
                ?: DEFAULT_QS_TILES,
            quickSettingsItems = decodeQuickPanelItems(prefs.getString(KEY_QS_ITEMS_JSON, null))
                ?.let { saved ->
                    val hasCoreLayout = saved.any {
                        it.tileId == "VOLUME_SLIDER" || it.tileId == "BRIGHTNESS_SLIDER" ||
                            it.tileId == "MOBILE_DATA" || it.tileId == "AIRPLANE"
                    }
                    if (!hasCoreLayout && saved.size <= 8 && saved.all { it.row <= 1 }) DEFAULT_QS_ITEMS else saved
                }
                ?: DEFAULT_QS_ITEMS,
            quickSettingsBoxX = prefs.getFloat(KEY_QS_BOX_X, 1f).coerceIn(0f, 1f),
            quickSettingsBoxY = prefs.getFloat(KEY_QS_BOX_Y, 0f).coerceIn(0f, 0.45f),
            quickSettingsBoxScale = prefs.getFloat(KEY_QS_BOX_SCALE, 1f).coerceIn(0.75f, 1.5f),
            quickSettingsAnywhere = prefs.getBoolean(KEY_QS_ANYWHERE, false),
            glyphDesigns = GlyphJson.decodeDesignList(prefs.getString(KEY_GLYPH_DESIGNS_JSON, null))
                ?: GlyphPresets.builtInDesigns(),
            activeGlyphDesignId = prefs.getString(KEY_ACTIVE_GLYPH_ID, "preset_time") ?: "preset_time",
            widgetGlyphMap = decodeStringMap(prefs.getString(KEY_WIDGET_GLYPH_MAP, null)),
            glyphTapAction = prefs.getString(KEY_GLYPH_TAP_ACTION, GLYPH_TAP_EDITOR) ?: GLYPH_TAP_EDITOR,
            glyphTapAppPackage = prefs.getString(KEY_GLYPH_TAP_APP, "") ?: "",
            glyphShowTimer = prefs.getBoolean(KEY_GLYPH_SHOW_TIMER, false),
            glyphTimerSeconds = prefs.getInt(
                KEY_GLYPH_TIMER_SEC,
                prefs.getInt(KEY_GLYPH_TIMER_MIN, 10) * 60
            ).coerceIn(1, 24 * 3600 - 1),
            glyphTimerMuteAlarm = prefs.getBoolean(KEY_GLYPH_TIMER_MUTE, false),
            drawerSortMode = prefs.getString(KEY_DRAWER_SORT, DRAWER_SORT_ALPHA) ?: DRAWER_SORT_ALPHA,
            appUsageCounts = decodeIntMap(prefs.getString(KEY_APP_USAGE_COUNTS, null)),
            showPageIndicator = prefs.getBoolean(KEY_SHOW_PAGE_INDICATOR, true),
            loopHomePages = prefs.getBoolean(KEY_LOOP_HOME_PAGES, false),
            wallpaperAtmosphere = prefs.getBoolean(KEY_WALLPAPER_ATMOSPHERE, false),
            wallpaperGlass = prefs.getBoolean(KEY_WALLPAPER_GLASS, false),
            smartDrawerMode = prefs.getBoolean(KEY_SMART_DRAWER, false),
            showAppSuggestions = prefs.getBoolean(KEY_SHOW_APP_SUGGESTIONS, false),
            swipeUpToSearch = prefs.getBoolean(KEY_SWIPE_UP_TO_SEARCH, false),
            themeSurfaceStyle = prefs.getString(KEY_THEME_SURFACE_STYLE, THEME_STYLE_CLASSIC) ?: THEME_STYLE_CLASSIC,
            themeAccentColor = prefs.getString(KEY_THEME_ACCENT_COLOR, ACCENT_RED) ?: ACCENT_RED,
            iconsHomeOnly = prefs.getBoolean(KEY_ICONS_HOME_ONLY, false),
            searchBarMode = prefs.getString(KEY_SEARCH_BAR_MODE, SEARCH_MODE_APP) ?: SEARCH_MODE_APP
        )
    }

    private fun update(block: (LauncherSettings) -> LauncherSettings) {
        val updated = block(_settings.value)
        _settings.value = updated
        prefs.edit()
            .putBoolean(KEY_LIGHT_THEME, updated.isLightTheme)
            .putString(KEY_ICON_STYLE_MODE, updated.iconStyleMode)
            .putBoolean(KEY_MONOCHROME, updated.monochromeIcons)
            .putBoolean(KEY_CIRCLE_ICONS, updated.circleIcons)
            .putBoolean(KEY_SHOW_LABELS, updated.showLabels)
            .putInt(KEY_GRID_COLUMNS, updated.gridColumns)
            .putInt(KEY_GRID_ROWS, updated.gridRows)
            .putInt(KEY_DOCK_SLOTS, updated.dockSlots)
            .putFloat(KEY_DOCK_SCALE, updated.dockScale)
            .putBoolean(KEY_SHOW_DOCK_SEARCH, updated.showDockSearchBar)
            .putInt(KEY_DOCK_QSB_WIDGET_ID, updated.dockQsbWidgetId)
            .putFloat(KEY_ICON_SCALE, updated.iconScale)
            .putFloat(KEY_WIDGET_TEXT_SCALE, updated.widgetTextScale)
            .putBoolean(KEY_DRAWER_GRID, updated.drawerGridMode)
            .putString(KEY_WALLPAPER_PRESET, updated.wallpaperPreset)
            .putString(KEY_WALLPAPER_PATH, updated.customWallpaperPath)
            .putFloat(KEY_WALLPAPER_SCALE, updated.wallpaperScale)
            .putFloat(KEY_WALLPAPER_OFFSET_X, updated.wallpaperOffsetX)
            .putFloat(KEY_WALLPAPER_OFFSET_Y, updated.wallpaperOffsetY)
            .putFloat(KEY_WALLPAPER_DIM, updated.wallpaperDimAlpha)
            .putInt(KEY_PAGE_COUNT, updated.pageCount)
            .putInt(KEY_MAIN_PAGE, updated.mainPage)
            .putString(KEY_HOME_ITEMS_JSON, HomeItemSerializer.encode(updated.homeItems))
            .putString(KEY_DOCK_PACKAGES, updated.dockPackages.joinToString("|"))
            .putString(KEY_HIDDEN_PACKAGES, updated.hiddenPackages.joinToString("|"))
            .putBoolean(KEY_HAS_SEEDED_V3, updated.hasSeededLayout)
            .putString(KEY_QUICK_NOTE, updated.quickNoteText)
            .putString(KEY_CHECKLIST_STATES, updated.checklistStates.joinToString(",") { if (it) "1" else "0" })
            .putInt(KEY_WATER_CUPS, updated.waterCups)
            .putInt(KEY_HABIT_MASK, updated.habitMask)
            .putInt(KEY_MOOD_INDEX, updated.moodIndex)
            .putString(KEY_WEATHER_CITY, updated.weatherCity)
            .putString(KEY_OPENWEATHER_KEY, updated.openWeatherApiKey)
            .putBoolean(KEY_WEATHER_FAHRENHEIT, updated.weatherUseFahrenheit)
            .putBoolean(KEY_WEATHER_USE_GPS, updated.weatherUseGps)
            .putString(KEY_WEATHER_SAVED_CITIES, updated.weatherSavedCities.joinToString("|"))
            .putBoolean(KEY_ALLOW_LANDSCAPE, updated.allowLandscape)
            .putBoolean(KEY_BW_COLOR_SCHEME, updated.isBwColorScheme)
            .putBoolean(KEY_QS_ENABLED, updated.quickSettingsEnabled)
            .putString(KEY_QS_TRIGGER_MODE, updated.quickSettingsTriggerMode)
            .putString(KEY_QS_CORNER, updated.quickSettingsCorner)
            .putString(KEY_QS_TILES, updated.quickSettingsTiles.joinToString("|"))
            .putString(KEY_QS_ITEMS_JSON, encodeQuickPanelItems(updated.quickSettingsItems))
            .putFloat(KEY_QS_BOX_X, updated.quickSettingsBoxX)
            .putFloat(KEY_QS_BOX_Y, updated.quickSettingsBoxY)
            .putFloat(KEY_QS_BOX_SCALE, updated.quickSettingsBoxScale)
            .putBoolean(KEY_QS_ANYWHERE, updated.quickSettingsAnywhere)
            .putString(KEY_GLYPH_DESIGNS_JSON, GlyphJson.encodeDesignList(updated.glyphDesigns))
            .putString(KEY_ACTIVE_GLYPH_ID, updated.activeGlyphDesignId)
            .putString(KEY_WIDGET_GLYPH_MAP, encodeStringMap(updated.widgetGlyphMap))
            .putString(KEY_GLYPH_TAP_ACTION, updated.glyphTapAction)
            .putString(KEY_GLYPH_TAP_APP, updated.glyphTapAppPackage)
            .putBoolean(KEY_GLYPH_SHOW_TIMER, updated.glyphShowTimer)
            .putInt(KEY_GLYPH_TIMER_SEC, updated.glyphTimerSeconds)
            .putBoolean(KEY_GLYPH_TIMER_MUTE, updated.glyphTimerMuteAlarm)
            .putString(KEY_DRAWER_SORT, updated.drawerSortMode)
            .putString(KEY_APP_USAGE_COUNTS, encodeIntMap(updated.appUsageCounts))
            .putBoolean(KEY_SHOW_PAGE_INDICATOR, updated.showPageIndicator)
            .putBoolean(KEY_LOOP_HOME_PAGES, updated.loopHomePages)
            .putBoolean(KEY_WALLPAPER_ATMOSPHERE, updated.wallpaperAtmosphere)
            .putBoolean(KEY_WALLPAPER_GLASS, updated.wallpaperGlass)
            .putBoolean(KEY_SMART_DRAWER, updated.smartDrawerMode)
            .putBoolean(KEY_SHOW_APP_SUGGESTIONS, updated.showAppSuggestions)
            .putBoolean(KEY_SWIPE_UP_TO_SEARCH, updated.swipeUpToSearch)
            .putString(KEY_THEME_SURFACE_STYLE, updated.themeSurfaceStyle)
            .putString(KEY_THEME_ACCENT_COLOR, updated.themeAccentColor)
            .putBoolean(KEY_ICONS_HOME_ONLY, updated.iconsHomeOnly)
            .putString(KEY_SEARCH_BAR_MODE, updated.searchBarMode)
            .apply()
    }

    fun setLightTheme(light: Boolean) = update { it.copy(isLightTheme = light) }
    fun setIconStyleMode(mode: String) = update { it.copy(iconStyleMode = mode) }
    fun setMonochromeIcons(enabled: Boolean) = update {
        it.copy(iconStyleMode = if (enabled) ICON_STYLE_NOTHING_BW else ICON_STYLE_SYSTEM)
    }
    fun setCircleIcons(circle: Boolean) = update { it.copy(circleIcons = circle) }
    fun setShowLabels(show: Boolean) = update { it.copy(showLabels = show) }
    fun setShowPageIndicator(show: Boolean) = update { it.copy(showPageIndicator = show) }
    fun setLoopHomePages(loop: Boolean) = update { it.copy(loopHomePages = loop) }
    fun setWallpaperAtmosphere(enabled: Boolean) = update { it.copy(wallpaperAtmosphere = enabled) }
    fun setWallpaperGlass(enabled: Boolean) = update { it.copy(wallpaperGlass = enabled) }
    fun setSmartDrawerMode(enabled: Boolean) = update { it.copy(smartDrawerMode = enabled) }
    fun setShowAppSuggestions(enabled: Boolean) = update { it.copy(showAppSuggestions = enabled) }
    fun setSwipeUpToSearch(enabled: Boolean) = update { it.copy(swipeUpToSearch = enabled) }
    fun setThemeSurfaceStyle(style: String) = update { it.copy(themeSurfaceStyle = style) }
    fun setThemeAccentColor(accent: String) = update { it.copy(themeAccentColor = accent) }
    fun setIconsHomeOnly(homeOnly: Boolean) = update { it.copy(iconsHomeOnly = homeOnly) }
    fun setSearchBarMode(mode: String) = update { it.copy(searchBarMode = mode) }
    fun setDrawerSortMode(mode: String) = update { it.copy(drawerSortMode = mode) }
    fun incrementAppUsage(packageName: String) = update { state ->
        val next = state.appUsageCounts.toMutableMap()
        next[packageName] = (next[packageName] ?: 0) + 1
        state.copy(appUsageCounts = next)
    }
    fun setDockSlots(slots: Int) = update { it.copy(dockSlots = slots.coerceIn(4, 6)) }
    fun setDockScale(scale: Float) = update { it.copy(dockScale = scale.coerceIn(0.75f, 1.40f)) }
    fun setShowDockSearchBar(show: Boolean) = update { it.copy(showDockSearchBar = show) }
    fun setDockQsbWidgetId(widgetId: Int) = update { it.copy(dockQsbWidgetId = widgetId) }
    fun setIconScale(scale: Float) = update { it.copy(iconScale = scale.coerceIn(0.85f, 1.15f)) }
    fun setWidgetTextScale(scale: Float) = update { it.copy(widgetTextScale = scale.coerceIn(0.80f, 1.45f)) }
    fun setDrawerGridMode(grid: Boolean) = update { it.copy(drawerGridMode = grid) }
    fun setWallpaperPreset(preset: String) = update { it.copy(wallpaperPreset = preset) }
    fun setWallpaperDimAlpha(alpha: Float) = update { it.copy(wallpaperDimAlpha = alpha.coerceIn(0f, 0.8f)) }
    fun setQuickNoteText(text: String) = update { it.copy(quickNoteText = text.trim().ifEmpty { "Tap to write a note" }) }
    fun setWaterCups(cups: Int) = update { it.copy(waterCups = cups.coerceIn(0, 8)) }
    fun toggleHabitDay(dayIdx: Int) = update { it.copy(habitMask = it.habitMask xor (1 shl dayIdx.coerceIn(0, 6))) }
    fun setMoodIndex(idx: Int) = update { it.copy(moodIndex = idx.coerceIn(0, 4)) }
    fun setWeatherCity(city: String) = update { it.copy(weatherCity = city.trim()) }
    fun setOpenWeatherApiKey(key: String) = update { it.copy(openWeatherApiKey = key.trim()) }
    fun setWeatherUseFahrenheit(useF: Boolean) = update { it.copy(weatherUseFahrenheit = useF) }
    fun setWeatherUseGps(useGps: Boolean) = update { it.copy(weatherUseGps = useGps) }
    fun setAllowLandscape(allow: Boolean) = update { it.copy(allowLandscape = allow) }
    fun setBwColorScheme(bw: Boolean) = update { it.copy(isBwColorScheme = bw) }
    fun setQuickSettingsEnabled(enabled: Boolean) = update { it.copy(quickSettingsEnabled = enabled) }
    fun setQuickSettingsTriggerMode(mode: String) = update { it.copy(quickSettingsTriggerMode = mode) }
    fun setQuickSettingsCorner(corner: String) = update {
        val x = if (corner == QS_CORNER_TOP_LEFT) 0f else 1f
        it.copy(quickSettingsCorner = corner, quickSettingsBoxX = x, quickSettingsBoxY = 0f)
    }
    fun setQuickSettingsTiles(tiles: List<String>) = update { it.copy(quickSettingsTiles = tiles) }
    fun setQuickSettingsItems(items: List<QuickPanelItem>) = update { it.copy(quickSettingsItems = items) }
    fun resetQuickSettingsItems() = update { it.copy(quickSettingsItems = DEFAULT_QS_ITEMS) }
    fun setQuickSettingsBoxPosition(x: Float, y: Float) = update {
        it.copy(
            quickSettingsBoxX = x.coerceIn(0f, 1f),
            quickSettingsBoxY = y.coerceIn(0f, 0.45f),
            quickSettingsCorner = if (x < 0.5f) QS_CORNER_TOP_LEFT else QS_CORNER_TOP_RIGHT
        )
    }
    fun setQuickSettingsBoxScale(scale: Float) = update {
        it.copy(quickSettingsBoxScale = scale.coerceIn(0.75f, 1.5f))
    }
    fun setQuickSettingsAnywhere(anywhere: Boolean) = update { it.copy(quickSettingsAnywhere = anywhere) }

    fun setActiveGlyphDesign(id: String) = update { state ->
        if (state.glyphDesigns.any { it.id == id }) {
            state.copy(
                activeGlyphDesignId = id,
                widgetGlyphMap = emptyMap(),
                glyphShowTimer = false
            )
        } else {
            state
        }
    }

    fun saveGlyphDesign(design: GlyphDesign, setActive: Boolean = true) = update { state ->
        val existingIdx = state.glyphDesigns.indexOfFirst { it.id == design.id }
        val nextList = if (existingIdx >= 0) {
            state.glyphDesigns.toMutableList().apply { this[existingIdx] = design }
        } else {
            state.glyphDesigns + design
        }
        state.copy(
            glyphDesigns = nextList,
            activeGlyphDesignId = if (setActive) design.id else state.activeGlyphDesignId,
            widgetGlyphMap = if (setActive) emptyMap() else state.widgetGlyphMap,
            glyphShowTimer = if (setActive) false else state.glyphShowTimer
        )
    }

    fun deleteGlyphDesign(id: String) = update { state ->
        if (state.glyphDesigns.size <= 1) return@update state
        val nextList = state.glyphDesigns.filterNot { it.id == id }
        val nextActive = if (state.activeGlyphDesignId == id) nextList.first().id else state.activeGlyphDesignId
        val nextMap = state.widgetGlyphMap.filterValues { it != id }
        state.copy(
            glyphDesigns = nextList,
            activeGlyphDesignId = nextActive,
            widgetGlyphMap = nextMap
        )
    }

    fun setWidgetGlyph(widgetId: String, designId: String) = update { state ->
        val next = state.widgetGlyphMap.toMutableMap()
        next[widgetId] = designId
        state.copy(widgetGlyphMap = next, activeGlyphDesignId = designId)
    }

    fun setGlyphTapAction(action: String) = update { it.copy(glyphTapAction = action) }
    fun setGlyphTapAppPackage(pkg: String) = update { it.copy(glyphTapAppPackage = pkg) }
    fun setGlyphShowTimer(show: Boolean) = update {
        it.copy(
            glyphShowTimer = show,
            glyphTimerNonce = if (show) System.currentTimeMillis() else it.glyphTimerNonce
        )
    }
    fun setGlyphTimerSeconds(sec: Int) = update {
        it.copy(
            glyphTimerSeconds = sec.coerceIn(1, 24 * 3600 - 1),
            glyphTimerNonce = System.currentTimeMillis()
        )
    }
    fun setGlyphTimerMuteAlarm(v: Boolean) = update { it.copy(glyphTimerMuteAlarm = v) }

    fun resetLauncherSettings() = update { state ->
        val defaults = LauncherSettings()
        state.copy(
            isLightTheme = defaults.isLightTheme,
            iconStyleMode = defaults.iconStyleMode,
            circleIcons = defaults.circleIcons,
            showLabels = defaults.showLabels,
            gridColumns = if (isTabletDefault) 6 else 4,
            gridRows = if (isTabletDefault) 5 else 6,
            dockSlots = if (isTabletDefault) 5 else 4,
            dockScale = if (isTabletDefault) 1.12f else 1.0f,
            showDockSearchBar = defaults.showDockSearchBar,
            iconScale = defaults.iconScale,
            widgetTextScale = if (isTabletDefault) 1.20f else 1.0f,
            drawerGridMode = defaults.drawerGridMode,
            wallpaperPreset = defaults.wallpaperPreset,
            customWallpaperPath = null,
            wallpaperDimAlpha = defaults.wallpaperDimAlpha,
            hiddenPackages = emptySet(),
            allowLandscape = defaults.allowLandscape,
            isBwColorScheme = defaults.isBwColorScheme,
            themeSurfaceStyle = defaults.themeSurfaceStyle,
            themeAccentColor = defaults.themeAccentColor,
            iconsHomeOnly = defaults.iconsHomeOnly,
            searchBarMode = defaults.searchBarMode,
            quickSettingsEnabled = defaults.quickSettingsEnabled,
            quickSettingsTriggerMode = defaults.quickSettingsTriggerMode,
            quickSettingsCorner = defaults.quickSettingsCorner,
            quickSettingsBoxX = defaults.quickSettingsBoxX,
            quickSettingsBoxY = defaults.quickSettingsBoxY,
            quickSettingsBoxScale = defaults.quickSettingsBoxScale,
            quickSettingsAnywhere = defaults.quickSettingsAnywhere
        )
    }

    fun exportAllToJson(): String {
        val root = JSONObject()
        root.put("type", "nothing_launcher_backup")
        root.put("version", 1)
        val mapObj = JSONObject()
        for ((key, value) in prefs.all) {
            if (key == KEY_DOCK_QSB_WIDGET_ID || key == KEY_WALLPAPER_PATH) continue
            val entry = JSONObject()
            when (value) {
                is Boolean -> {
                    entry.put("t", "b")
                    entry.put("v", value)
                }
                is Int -> {
                    entry.put("t", "i")
                    entry.put("v", value)
                }
                is Long -> {
                    entry.put("t", "l")
                    entry.put("v", value)
                }
                is Float -> {
                    entry.put("t", "f")
                    entry.put("v", value.toDouble())
                }
                is String -> {
                    entry.put("t", "s")
                    entry.put("v", value)
                }
                else -> continue
            }
            mapObj.put(key, entry)
        }
        root.put("prefs", mapObj)
        return root.toString(2)
    }

    fun importAllFromJson(rawJson: String): Result<Int> = runCatching {
        val root = JSONObject(rawJson)
        require(root.optString("type") == "nothing_launcher_backup") {
            "Invalid backup file"
        }
        val mapObj = root.getJSONObject("prefs")
        val editor = prefs.edit().clear()
        var count = 0
        val keys = mapObj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key == KEY_DOCK_QSB_WIDGET_ID || key == KEY_WALLPAPER_PATH) continue
            val entry = mapObj.optJSONObject(key) ?: continue
            when (entry.optString("t")) {
                "b" -> { editor.putBoolean(key, entry.getBoolean("v")); count++ }
                "i" -> { editor.putInt(key, entry.getInt("v")); count++ }
                "l" -> { editor.putLong(key, entry.getLong("v")); count++ }
                "f" -> { editor.putFloat(key, entry.getDouble("v").toFloat()); count++ }
                "s" -> { editor.putString(key, entry.getString("v")); count++ }
            }
        }
        editor.commit()
        _settings.value = readSettings()
        count
    }
    fun addSavedWeatherCity(city: String) = update { state ->
        val trimmed = city.trim()
        if (trimmed.isEmpty() || state.weatherSavedCities.any { it.equals(trimmed, ignoreCase = true) }) state
        else state.copy(weatherSavedCities = (state.weatherSavedCities + trimmed).takeLast(12))
    }
    fun removeSavedWeatherCity(city: String) = update { state ->
        state.copy(weatherSavedCities = state.weatherSavedCities.filterNot { it.equals(city, ignoreCase = true) })
    }

    fun toggleHiddenPackage(packageName: String) = update { state ->
        val next = state.hiddenPackages.toMutableSet()
        if (packageName in next) next.remove(packageName) else next.add(packageName)
        state.copy(
            hiddenPackages = next,
            dockPackages = state.dockPackages.filterNot { it in next }
        )
    }

    fun setHiddenPackages(packages: Set<String>) = update { state ->
        state.copy(
            hiddenPackages = packages,
            dockPackages = state.dockPackages.filterNot { it in packages }
        )
    }

    fun toggleChecklistItem(index: Int) = update { state ->
        if (index !in state.checklistStates.indices) state
        else {
            val next = state.checklistStates.toMutableList()
            next[index] = !next[index]
            state.copy(checklistStates = next)
        }
    }

    fun setGridSize(columns: Int, rows: Int) = update { state ->
        val c = columns.coerceIn(4, 12)
        val r = rows.coerceIn(4, 12)
        val placed = mutableListOf<HomeItem>()
        state.homeItems.forEach { item ->
            val newColSpan = item.colSpan.coerceAtMost(c)
            val newRowSpan = item.rowSpan.coerceAtMost(r)
            val desiredCol = item.col.coerceIn(0, (c - newColSpan).coerceAtLeast(0))
            val desiredRow = item.row.coerceIn(0, (r - newRowSpan).coerceAtLeast(0))
            val spot = GridMath.findNearestFreeSpot(
                items = placed,
                page = item.page,
                desiredCol = desiredCol,
                desiredRow = desiredRow,
                colSpan = newColSpan,
                rowSpan = newRowSpan,
                gridCols = c,
                gridRows = r
            )
            if (spot != null) {
                placed.add(item.withBounds(col = spot.first, row = spot.second, colSpan = newColSpan, rowSpan = newRowSpan))
            } else {
                placed.add(item.withBounds(col = desiredCol, row = desiredRow, colSpan = newColSpan, rowSpan = newRowSpan))
            }
        }
        state.copy(gridColumns = c, gridRows = r, homeItems = placed)
    }

    fun setCustomWallpaperPath(path: String?) = update {
        it.copy(
            customWallpaperPath = path,
            wallpaperPreset = if (!path.isNullOrBlank()) WALLPAPER_CUSTOM else WALLPAPER_GLASS
        )
    }

    // --- Multi-page management ---
    fun addPage() = update { state ->
        if (state.pageCount >= 12) state
        else state.copy(pageCount = state.pageCount + 1)
    }

    fun deletePage(pageIndex: Int): List<Int> {
        val removedExternalIds = mutableListOf<Int>()
        update { state ->
            if (state.pageCount <= 1 || pageIndex !in 0 until state.pageCount) return@update state
            val keptItems = state.homeItems.mapNotNull { item ->
                when {
                    item.page == pageIndex -> {
                        if (item is HomeItem.ExternalWidget) removedExternalIds.add(item.appWidgetId)
                        null
                    }
                    item.page > pageIndex -> item.withBounds(page = item.page - 1)
                    else -> item
                }
            }
            val newCount = (state.pageCount - 1).coerceAtLeast(1)
            val newMain = when {
                state.mainPage == pageIndex -> 0
                state.mainPage > pageIndex -> state.mainPage - 1
                else -> state.mainPage
            }.coerceIn(0, newCount - 1)
            state.copy(pageCount = newCount, mainPage = newMain, homeItems = keptItems)
        }
        return removedExternalIds
    }

    fun setMainPage(pageIndex: Int) = update { state ->
        state.copy(mainPage = pageIndex.coerceIn(0, state.pageCount - 1))
    }

    // --- Item placement, drag, drop, folder merge, resize ---
    fun addBuiltInWidget(type: BuiltInWidgetType, targetPage: Int): String? {
        var createdId: String? = null
        update { state ->
            val w = type.defaultColSpan.coerceAtMost(state.gridColumns)
            val h = type.defaultRowSpan.coerceAtMost(state.gridRows)
            val spot = GridMath.findFirstFreeSpot(state.homeItems, targetPage, w, h, state.gridColumns, state.gridRows)
            val (pageToUse, pos) = if (spot != null) {
                targetPage to spot
            } else if (state.pageCount < 7) {
                state.pageCount to (0 to 0)
            } else {
                return@update state
            }
            val newWidget = HomeItem.BuiltInWidget(
                page = pageToUse,
                col = pos.first,
                row = pos.second,
                colSpan = w,
                rowSpan = h,
                widgetType = type
            )
            createdId = newWidget.id
            state.copy(
                pageCount = maxOf(state.pageCount, pageToUse + 1),
                homeItems = state.homeItems + newWidget
            )
        }
        return createdId
    }

    fun addExternalWidget(
        appWidgetId: Int,
        targetPage: Int,
        desiredColSpan: Int = 4,
        desiredRowSpan: Int = 2
    ): String {
        var createdId = ""
        update { state ->
            val w = desiredColSpan.coerceIn(1, state.gridColumns)
            val h = desiredRowSpan.coerceIn(1, state.gridRows)
            val spot = GridMath.findFirstFreeSpot(state.homeItems, targetPage, w, h, state.gridColumns, state.gridRows)
            val (pageToUse, pos) = if (spot != null) {
                targetPage to spot
            } else {
                val newPage = if (state.pageCount < 7) state.pageCount else targetPage
                newPage to (0 to 0)
            }
            val widget = HomeItem.ExternalWidget(
                page = pageToUse,
                col = pos.first,
                row = pos.second,
                colSpan = w,
                rowSpan = h,
                appWidgetId = appWidgetId
            )
            createdId = widget.id
            state.copy(
                pageCount = maxOf(state.pageCount, pageToUse + 1),
                homeItems = state.homeItems + widget
            )
        }
        return createdId
    }

    fun addAppToPage(packageName: String, targetPage: Int) = update { state ->
        val spot = GridMath.findFirstFreeSpot(state.homeItems, targetPage, 1, 1, state.gridColumns, state.gridRows)
        val (pageToUse, pos) = if (spot != null) {
            targetPage to spot
        } else if (state.pageCount < 7) {
            state.pageCount to (0 to 0)
        } else {
            return@update state
        }
        val appItem = HomeItem.App(page = pageToUse, col = pos.first, row = pos.second, packageName = packageName)
        state.copy(
            pageCount = maxOf(state.pageCount, pageToUse + 1),
            homeItems = state.homeItems + appItem
        )
    }

    fun removeItem(itemId: String) = update { state ->
        state.copy(homeItems = state.homeItems.filter { it.id != itemId })
    }

    fun moveOrMergeItem(
        itemId: String,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        allowFolderMerge: Boolean = true
    ) = update { state ->
        val item = state.homeItems.firstOrNull { it.id == itemId } ?: return@update state

        // 1. Check if dropping a 1x1 App onto the center of another App or Folder -> merge into Folder!
        if (allowFolderMerge && item is HomeItem.App && item.colSpan == 1 && item.rowSpan == 1) {
            val occupant = GridMath.findItemAt(state.homeItems, targetPage, targetCol, targetRow, ignoreItemId = item.id)
            if (occupant is HomeItem.App && occupant.packageName != item.packageName) {
                val folder = HomeItem.Folder(
                    page = occupant.page,
                    col = occupant.col,
                    row = occupant.row,
                    colSpan = occupant.colSpan,
                    rowSpan = occupant.rowSpan,
                    title = "Folder",
                    packages = listOf(occupant.packageName, item.packageName)
                )
                val updated = state.homeItems.filter { it.id != item.id && it.id != occupant.id } + folder
                return@update state.copy(homeItems = updated)
            }
            if (occupant is HomeItem.Folder) {
                val nextPkgs = if (item.packageName in occupant.packages) occupant.packages else occupant.packages + item.packageName
                val updatedFolder = occupant.copy(packages = nextPkgs)
                val updated = state.homeItems.mapNotNull {
                    when (it.id) {
                        item.id -> null
                        occupant.id -> updatedFolder
                        else -> it
                    }
                }
                return@update state.copy(homeItems = updated)
            }
        }

        // 2. Place at exact target cell and push any colliding icons/widgets smoothly to nearest free cells!
        val rearranged = GridMath.resolvePlacementWithPush(
            allItems = state.homeItems,
            movingItem = item,
            targetPage = targetPage,
            targetCol = targetCol,
            targetRow = targetRow,
            targetColSpan = item.colSpan,
            targetRowSpan = item.rowSpan,
            gridCols = state.gridColumns,
            gridRows = state.gridRows
        )
        if (rearranged != null) {
            return@update state.copy(homeItems = rearranged)
        }

        // 3. Fallback if page is too packed to push: snap to nearest free spot
        val nearest = GridMath.findNearestFreeSpot(
            items = state.homeItems,
            page = targetPage,
            desiredCol = targetCol,
            desiredRow = targetRow,
            colSpan = item.colSpan,
            rowSpan = item.rowSpan,
            gridCols = state.gridColumns,
            gridRows = state.gridRows,
            ignoreItemId = item.id
        )
        if (nearest != null) {
            val updated = state.homeItems.map {
                if (it.id == item.id) it.withBounds(page = targetPage, col = nearest.first, row = nearest.second) else it
            }
            return@update state.copy(homeItems = updated)
        }
        state
    }

    fun moveItemToPage(itemId: String, targetPage: Int) = update { state ->
        if (targetPage !in 0 until state.pageCount) return@update state
        val item = state.homeItems.firstOrNull { it.id == itemId } ?: return@update state
        val spot = GridMath.findFirstFreeSpot(state.homeItems, targetPage, item.colSpan, item.rowSpan, state.gridColumns, state.gridRows)
            ?: return@update state
        val updated = state.homeItems.map {
            if (it.id == item.id) it.withBounds(page = targetPage, col = spot.first, row = spot.second) else it
        }
        state.copy(homeItems = updated)
    }

    fun resizeItem(itemId: String, newCol: Int, newRow: Int, newColSpan: Int, newRowSpan: Int) = update { state ->
        val item = state.homeItems.firstOrNull { it.id == itemId } ?: return@update state
        val minW = when (item) {
            is HomeItem.BuiltInWidget -> item.widgetType.minColSpan
            else -> 1
        }
        val minH = when (item) {
            is HomeItem.BuiltInWidget -> item.widgetType.minRowSpan
            else -> 1
        }
        val w = newColSpan.coerceIn(minW, state.gridColumns)
        val h = newRowSpan.coerceIn(minH, state.gridRows)
        val c = newCol.coerceIn(0, (state.gridColumns - w).coerceAtLeast(0))
        val r = newRow.coerceIn(0, (state.gridRows - h).coerceAtLeast(0))

        // Resize and automatically push colliding icons/widgets aside cleanly!
        val rearranged = GridMath.resolvePlacementWithPush(
            allItems = state.homeItems,
            movingItem = item,
            targetPage = item.page,
            targetCol = c,
            targetRow = r,
            targetColSpan = w,
            targetRowSpan = h,
            gridCols = state.gridColumns,
            gridRows = state.gridRows
        )
        if (rearranged != null) {
            state.copy(homeItems = rearranged)
        } else {
            state
        }
    }

    fun renameFolder(folderId: String, title: String) = update { state ->
        val updated = state.homeItems.map {
            if (it is HomeItem.Folder && it.id == folderId) it.copy(title = title.trim().ifEmpty { "Folder" }) else it
        }
        state.copy(homeItems = updated)
    }

    fun removeAppFromFolder(folderId: String, packageName: String) = update { state ->
        val updated = state.homeItems.mapNotNull { item ->
            if (item is HomeItem.Folder && item.id == folderId) {
                val remaining = item.packages.filter { it != packageName }
                when {
                    remaining.isEmpty() -> null
                    remaining.size == 1 -> HomeItem.App(
                        page = item.page, col = item.col, row = item.row, packageName = remaining.first()
                    )
                    else -> item.copy(packages = remaining)
                }
            } else item
        }
        state.copy(homeItems = updated)
    }

    fun setWallpaperTransform(scale: Float, offsetX: Float, offsetY: Float) = update {
        it.copy(
            wallpaperScale = scale.coerceIn(1f, 3.5f),
            wallpaperOffsetX = offsetX.coerceIn(-1f, 1f),
            wallpaperOffsetY = offsetY.coerceIn(-1f, 1f)
        )
    }

    fun replaceDockApp(slotIndex: Int, packageName: String) = update { state ->
        val list = state.dockPackages.toMutableList()
        while (list.size <= slotIndex) list.add("")
        list[slotIndex] = packageName
        state.copy(dockPackages = list.filter { it.isNotBlank() }.distinct().take(6))
    }

    fun addToDock(packageName: String, visibleInstalledPackages: Set<String>? = null) = update { state ->
        if (packageName.isBlank()) return@update state
        val maxSlots = state.dockSlots.coerceIn(4, 6)
        val cleaned = state.dockPackages.filter { pkg ->
            pkg !in state.hiddenPackages && (visibleInstalledPackages == null || pkg in visibleInstalledPackages)
        }
        if (packageName in cleaned) {
            return@update if (cleaned != state.dockPackages) state.copy(dockPackages = cleaned) else state
        }
        val next = if (cleaned.size < maxSlots) {
            cleaned + packageName
        } else {
            cleaned.dropLast(1) + packageName
        }
        state.copy(dockPackages = next.distinct().take(maxSlots))
    }

    fun removeFromDock(packageName: String) = update { state ->
        state.copy(dockPackages = state.dockPackages.filterNot { it == packageName })
    }

    fun seedDefaultLayoutIfNeeded(defaultPackages: List<String>) {
        if (!_settings.value.hasSeededLayout && defaultPackages.isNotEmpty()) {
            resetHomeLayout(defaultPackages)
        }
    }

    fun resetHomeLayout(defaultPackages: List<String>) = update { state ->
        val cols = state.gridColumns
        val rows = state.gridRows
        val dock = defaultPackages.take(6)
        val extraApps = defaultPackages.drop(4)
        val items = mutableListOf<HomeItem>()

        // Page 0 (Main): Iconic Nothing OS Bento home adapted for both phone & tablet grids
        items.add(HomeItem.BuiltInWidget(page = 0, col = 0, row = 0, colSpan = 2, rowSpan = 2, widgetType = BuiltInWidgetType.DOT_CLOCK))
        items.add(HomeItem.BuiltInWidget(page = 0, col = 2, row = 0, colSpan = 2, rowSpan = 2, widgetType = BuiltInWidgetType.WEATHER_CARD))
        if (cols >= 6) {
            items.add(HomeItem.BuiltInWidget(page = 0, col = 4, row = 0, colSpan = 2, rowSpan = 2, widgetType = BuiltInWidgetType.ANALOG_CLOCK))
        }
        items.add(HomeItem.BuiltInWidget(page = 0, col = 0, row = 2, colSpan = 2, rowSpan = 1, widgetType = BuiltInWidgetType.TORCH_PILL))
        items.add(HomeItem.BuiltInWidget(page = 0, col = 2, row = 2, colSpan = 2, rowSpan = 1, widgetType = BuiltInWidgetType.BATTERY_BAR))
        if (cols >= 6) {
            items.add(HomeItem.BuiltInWidget(page = 0, col = 4, row = 2, colSpan = 2, rowSpan = 1, widgetType = BuiltInWidgetType.ESSENTIAL_TODAY))
        }

        // Row 3: App icons
        extraApps.take(cols).forEachIndexed { idx, pkg ->
            items.add(HomeItem.App(page = 0, col = idx, row = 3, packageName = pkg))
        }

        // Row 4 (if grid has >= 5 rows): Nothing Folder + Quick Note / Weather-style tools
        if (rows >= 5) {
            val folderApps = extraApps.drop(cols).take(4)
            if (folderApps.size >= 2) {
                items.add(HomeItem.Folder(page = 0, col = 0, row = 4, colSpan = 2, rowSpan = 1, title = "Apps", packages = folderApps))
            }
            if (cols < 6) {
                items.add(HomeItem.BuiltInWidget(page = 0, col = 2, row = 4, colSpan = 2, rowSpan = 1, widgetType = BuiltInWidgetType.ESSENTIAL_TODAY))
            } else {
                items.add(HomeItem.BuiltInWidget(page = 0, col = 2, row = 4, colSpan = 2, rowSpan = 1, widgetType = BuiltInWidgetType.STOPWATCH))
                items.add(HomeItem.BuiltInWidget(page = 0, col = 4, row = 4, colSpan = 2, rowSpan = 1, widgetType = BuiltInWidgetType.VOLUME_WIDGET))
            }
        }

        // Page 1: Tools, Forecast & Calendar page
        items.add(HomeItem.BuiltInWidget(page = 1, col = 0, row = 0, colSpan = 2, rowSpan = 2, widgetType = BuiltInWidgetType.COMPASS))
        items.add(HomeItem.BuiltInWidget(page = 1, col = 2, row = 0, colSpan = 2, rowSpan = 2, widgetType = BuiltInWidgetType.DATE_CARD))
        items.add(HomeItem.BuiltInWidget(page = 1, col = 0, row = 2, colSpan = minOf(4, cols), rowSpan = 2, widgetType = BuiltInWidgetType.CALENDAR_MONTH))
        if (rows >= 5) {
            items.add(HomeItem.BuiltInWidget(page = 1, col = 0, row = 4, colSpan = minOf(4, cols), rowSpan = 1, widgetType = BuiltInWidgetType.WEATHER_FORECAST))
        }

        state.copy(
            pageCount = 2,
            mainPage = 0,
            homeItems = items,
            dockPackages = dock,
            hasSeededLayout = true
        )
    }

    companion object {
        const val WALLPAPER_SYSTEM = "SYSTEM"
        const val WALLPAPER_GLASS = "NOTHING_GLASS"
        const val WALLPAPER_DOTS = "NOTHING_DOTS"
        const val WALLPAPER_OLED = "OLED_BLACK"
        const val WALLPAPER_CUSTOM = "CUSTOM"

        const val ICON_STYLE_SYSTEM = "SYSTEM"
        const val ICON_STYLE_NOTHING_BW = "NOTHING_BW"
        const val ICON_STYLE_NOTHING_RED = "NOTHING_RED"

        const val QS_TRIGGER_TAP = "TAP"
        const val QS_TRIGGER_SWIPE = "SWIPE"
        const val QS_CORNER_TOP_RIGHT = "TOP_RIGHT"
        const val QS_CORNER_TOP_LEFT = "TOP_LEFT"
        val DEFAULT_QS_TILES = listOf("FLASHLIGHT", "DICE", "COIN", "STOPWATCH", "POMODORO", "BREATHE", "DARK_MODE", "MUTE_MEDIA")
        val DEFAULT_QS_ITEMS = listOf(
            QuickPanelItem("qs_mobile", "MOBILE_DATA", col = 0, row = 0, colSpan = 2, rowSpan = 1),
            QuickPanelItem("qs_airplane", "AIRPLANE", col = 0, row = 1, colSpan = 2, rowSpan = 1),
            QuickPanelItem("qs_volume", "VOLUME_SLIDER", col = 2, row = 0, colSpan = 1, rowSpan = 2),
            QuickPanelItem("qs_brightness", "BRIGHTNESS_SLIDER", col = 3, row = 0, colSpan = 1, rowSpan = 2),
            QuickPanelItem("qs_torch", "FLASHLIGHT", col = 0, row = 2, colSpan = 1, rowSpan = 1),
            QuickPanelItem("qs_dice", "DICE", col = 1, row = 2, colSpan = 1, rowSpan = 1),
            QuickPanelItem("qs_coin", "COIN", col = 2, row = 2, colSpan = 1, rowSpan = 1),
            QuickPanelItem("qs_mute", "MUTE_MEDIA", col = 3, row = 2, colSpan = 1, rowSpan = 1),
            QuickPanelItem("qs_sw", "STOPWATCH", col = 0, row = 3, colSpan = 1, rowSpan = 1),
            QuickPanelItem("qs_pomo", "POMODORO", col = 1, row = 3, colSpan = 1, rowSpan = 1),
            QuickPanelItem("qs_breathe", "BREATHE", col = 2, row = 3, colSpan = 1, rowSpan = 1),
            QuickPanelItem("qs_dark", "DARK_MODE", col = 3, row = 3, colSpan = 1, rowSpan = 1)
        )

        private fun encodeQuickPanelItems(items: List<QuickPanelItem>): String {
            val arr = JSONArray()
            items.forEach { item ->
                arr.put(JSONObject().apply {
                    put("id", item.id)
                    put("tileId", item.tileId)
                    put("col", item.col)
                    put("row", item.row)
                    put("colSpan", item.colSpan)
                    put("rowSpan", item.rowSpan)
                })
            }
            return arr.toString()
        }

        private fun decodeQuickPanelItems(raw: String?): List<QuickPanelItem>? {
            if (raw.isNullOrBlank()) return null
            return try {
                val arr = JSONArray(raw)
                val out = mutableListOf<QuickPanelItem>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    out.add(
                        QuickPanelItem(
                            id = o.optString("id", "qs_${i}_${System.nanoTime()}"),
                            tileId = o.getString("tileId"),
                            col = o.optInt("col", 0),
                            row = o.optInt("row", 0),
                            colSpan = o.optInt("colSpan", 1).coerceIn(1, 4),
                            rowSpan = o.optInt("rowSpan", 1).coerceIn(1, 2)
                        )
                    )
                }
                out
            } catch (_: Exception) {
                null
            }
        }

        private fun encodeStringMap(map: Map<String, String>): String {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v) }
            return obj.toString()
        }

        private fun decodeStringMap(raw: String?): Map<String, String> {
            if (raw.isNullOrBlank()) return emptyMap()
            return try {
                val obj = JSONObject(raw)
                val out = mutableMapOf<String, String>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    out[k] = obj.optString(k)
                }
                out
            } catch (_: Exception) {
                emptyMap()
            }
        }

        private fun encodeIntMap(map: Map<String, Int>): String {
            val obj = JSONObject()
            map.forEach { (k, v) -> obj.put(k, v) }
            return obj.toString()
        }

        private fun decodeIntMap(raw: String?): Map<String, Int> {
            if (raw.isNullOrBlank()) return emptyMap()
            return try {
                val obj = JSONObject(raw)
                val out = mutableMapOf<String, Int>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    out[k] = obj.optInt(k, 0)
                }
                out
            } catch (_: Exception) {
                emptyMap()
            }
        }

        const val GLYPH_TAP_NONE = "NONE"
        const val GLYPH_TAP_EDITOR = "EDITOR"
        const val GLYPH_TAP_NEXT = "NEXT"
        const val GLYPH_TAP_PLAY_PAUSE = "PLAY_PAUSE"
        const val GLYPH_TAP_TIMER = "TIMER"
        const val GLYPH_TAP_APP = "APP"

        const val DRAWER_SORT_ALPHA = "ALPHA"
        const val DRAWER_SORT_MOST_USED = "MOST_USED"

        const val THEME_STYLE_LUCENT = "lucent"
        const val THEME_STYLE_CLASSIC = "classic"
        const val THEME_STYLE_DYNAMIC = "dynamic"

        const val ACCENT_RED = "red"
        const val ACCENT_AMBER = "amber"
        const val ACCENT_BLUE = "blue"

        const val SEARCH_MODE_APP = "app"
        const val SEARCH_MODE_GOOGLE = "google"

        private const val PREFS_NAME = "nothing_os_launcher_prefs"
        private const val KEY_LIGHT_THEME = "light_theme"
        private const val KEY_ICON_STYLE_MODE = "icon_style_mode"
        private const val KEY_MONOCHROME = "monochrome_icons"
        private const val KEY_CIRCLE_ICONS = "circle_icons"
        private const val KEY_SHOW_LABELS = "show_labels"
        private const val KEY_GRID_COLUMNS = "grid_columns"
        private const val KEY_GRID_ROWS = "grid_rows"
        private const val KEY_DOCK_SLOTS = "dock_slots"
        private const val KEY_DOCK_SCALE = "dock_scale"
        private const val KEY_SHOW_DOCK_SEARCH = "show_dock_search"
        private const val KEY_SHOW_PAGE_INDICATOR = "show_page_indicator"
        private const val KEY_LOOP_HOME_PAGES = "loop_home_pages"
        private const val KEY_WALLPAPER_ATMOSPHERE = "wallpaper_atmosphere"
        private const val KEY_WALLPAPER_GLASS = "wallpaper_glass"
        private const val KEY_SMART_DRAWER = "smart_drawer"
        private const val KEY_SHOW_APP_SUGGESTIONS = "show_app_suggestions"
        private const val KEY_SWIPE_UP_TO_SEARCH = "swipe_up_to_search"
        private const val KEY_THEME_SURFACE_STYLE = "theme_surface_style"
        private const val KEY_THEME_ACCENT_COLOR = "theme_accent_color"
        private const val KEY_ICONS_HOME_ONLY = "icons_home_only"
        private const val KEY_SEARCH_BAR_MODE = "search_bar_mode"
        private const val KEY_DOCK_QSB_WIDGET_ID = "dock_qsb_widget_id"
        private const val KEY_ICON_SCALE = "icon_scale"
        private const val KEY_WIDGET_TEXT_SCALE = "widget_text_scale"
        private const val KEY_DRAWER_GRID = "drawer_grid"
        private const val KEY_DRAWER_SORT = "drawer_sort"
        private const val KEY_APP_USAGE_COUNTS = "app_usage_counts"
        private const val KEY_WALLPAPER_PRESET = "wallpaper_preset"
        private const val KEY_WALLPAPER_PATH = "wallpaper_path"
        private const val KEY_WALLPAPER_SCALE = "wallpaper_scale"
        private const val KEY_WALLPAPER_OFFSET_X = "wallpaper_offset_x"
        private const val KEY_WALLPAPER_OFFSET_Y = "wallpaper_offset_y"
        private const val KEY_WALLPAPER_DIM = "wallpaper_dim"
        private const val KEY_PAGE_COUNT = "page_count_v3"
        private const val KEY_MAIN_PAGE = "main_page_v3"
        private const val KEY_HOME_ITEMS_JSON = "home_items_json_v3"
        private const val KEY_DOCK_PACKAGES = "dock_packages_v3"
        private const val KEY_HIDDEN_PACKAGES = "hidden_packages"
        private const val KEY_HAS_SEEDED_V3 = "has_seeded_v3"
        private const val KEY_QUICK_NOTE = "quick_note"
        private const val KEY_CHECKLIST_STATES = "checklist_states"
        private const val KEY_WATER_CUPS = "water_cups"
        private const val KEY_HABIT_MASK = "habit_mask"
        private const val KEY_MOOD_INDEX = "mood_index"
        private const val KEY_WEATHER_CITY = "weather_city"
        private const val KEY_OPENWEATHER_KEY = "openweather_api_key"
        private const val KEY_WEATHER_FAHRENHEIT = "weather_fahrenheit"
        private const val KEY_WEATHER_USE_GPS = "weather_use_gps"
        private const val KEY_WEATHER_SAVED_CITIES = "weather_saved_cities"
        private const val KEY_ALLOW_LANDSCAPE = "allow_landscape"
        private const val KEY_BW_COLOR_SCHEME = "bw_color_scheme"
        private const val KEY_QS_ENABLED = "qs_enabled"
        private const val KEY_QS_TRIGGER_MODE = "qs_trigger_mode"
        private const val KEY_QS_CORNER = "qs_corner"
        private const val KEY_QS_TILES = "qs_tiles"
        private const val KEY_QS_ITEMS_JSON = "qs_items_json"
        private const val KEY_QS_BOX_X = "qs_box_x"
        private const val KEY_QS_BOX_Y = "qs_box_y"
        private const val KEY_QS_BOX_SCALE = "qs_box_scale"
        private const val KEY_QS_ANYWHERE = "qs_anywhere"
        private const val KEY_GLYPH_DESIGNS_JSON = "glyph_designs_json"
        private const val KEY_ACTIVE_GLYPH_ID = "active_glyph_id"
        private const val KEY_WIDGET_GLYPH_MAP = "widget_glyph_map"
        private const val KEY_GLYPH_TAP_ACTION = "glyph_tap_action"
        private const val KEY_GLYPH_TAP_APP = "glyph_tap_app"
        private const val KEY_GLYPH_SHOW_TIMER = "glyph_show_timer"
        private const val KEY_GLYPH_TIMER_MIN = "glyph_timer_min"
        private const val KEY_GLYPH_TIMER_SEC = "glyph_timer_sec"
        private const val KEY_GLYPH_TIMER_MUTE = "glyph_timer_mute"
    }
}
