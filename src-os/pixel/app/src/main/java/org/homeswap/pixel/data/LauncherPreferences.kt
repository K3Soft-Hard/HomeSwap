package org.homeswap.pixel.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val key: String, val label: String) {
    LIGHT("light", "Light"),
    DARK("dark", "Dark"),
    ;

    companion object {
        fun fromKey(key: String?): ThemeMode = when (key) {
            LIGHT.key -> LIGHT
            else -> DARK
        }
    }
}

enum class AccentPreset(val key: String, val label: String, val colorHex: Long) {
    PIXEL_BLUE("blue", "Pixel Blue", 0xFF1A73E8),
    EMERALD("emerald", "Emerald", 0xFF1E8E3E),
    AMBER("amber", "Amber", 0xFFF9AB00),
    CORAL("coral", "Coral", 0xFFD93025),
    LAVENDER("lavender", "Lavender", 0xFF9334E6),
    SLATE("slate", "Monochrome", 0xFF5F6368),
    ;

    companion object {
        fun fromKey(key: String?): AccentPreset =
            entries.firstOrNull { it.key == key } ?: PIXEL_BLUE
    }
}

enum class QuickSettingsTriggerMode(val key: String, val label: String) {
    TAP("tap", "Corner Tap"),
    SWIPE("swipe", "Corner Swipe-In"),
    ;

    companion object {
        fun fromKey(key: String?): QuickSettingsTriggerMode =
            entries.firstOrNull { it.key == key } ?: TAP
    }
}

enum class QuickSettingsCorner(val key: String, val label: String) {
    TOP_RIGHT("top_right", "Top-Right"),
    TOP_LEFT("top_left", "Top-Left"),
    ;

    companion object {
        fun fromKey(key: String?): QuickSettingsCorner =
            entries.firstOrNull { it.key == key } ?: TOP_RIGHT
    }
}

enum class QuickSettingsTile(val key: String, val label: String) {
    WIFI("wifi", "Internet"),
    BLUETOOTH("bluetooth", "Bluetooth"),
    FLASHLIGHT("flashlight", "Flashlight"),
    SOUND("sound", "Sound & DND"),
    DISPLAY("display", "Display"),
    PHONE_SETTINGS("phone_settings", "Phone settings"),
    LAUNCHER_SETTINGS("launcher_settings", "Home settings"),
    ;

    companion object {
        val DEFAULT_ORDER = listOf(
            WIFI,
            BLUETOOTH,
            FLASHLIGHT,
            SOUND,
            DISPLAY,
            LAUNCHER_SETTINGS,
        )

        fun fromKey(key: String): QuickSettingsTile? = entries.firstOrNull { it.key == key }
    }
}

data class SavedWeatherLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val isCurrentLocation: Boolean = false,
)

data class LauncherSettings(
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val showHomeLabels: Boolean = true,
    val loopHomePages: Boolean = false,
    val showPageIndicator: Boolean = true,
    val allowHomeRotation: Boolean = false,
    val homePageCount: Int = 1,
    val defaultHomePage: Int = 0,
    val showAtAGlance: Boolean = true,
    val hasAskedAtAGlance: Boolean = false,
    val useGoogleAtAGlance: Boolean = false,
    val showSongSearchInPill: Boolean = true,
    val showDockSearchBar: Boolean = true,
    val dockSearchOpensGoogle: Boolean = true,
    val dockGoogleWidgetId: Int = -1,
    val dockSuggestionsEnabled: Boolean = true,
    val dockSuggestionCount: Int = 5,
    val appLaunchCounts: Map<String, Int> = emptyMap(),
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = true,
    val accentPreset: AccentPreset = AccentPreset.PIXEL_BLUE,
    val themedIcons: Boolean = false,
    val customWallpaperPath: String? = null,
    val homeItems: List<HomeItem> = emptyList(),
    val pinnedHomeApps: List<String> = emptyList(),
    val pinnedDockApps: List<String> = emptyList(),
    val pinnedWidgets: List<String> = listOf(
        LauncherPreferences.WIDGET_AT_A_GLANCE,
        LauncherPreferences.WIDGET_CLOCK,
        LauncherPreferences.WIDGET_WEATHER,
    ),
    val hiddenApps: Set<String> = emptySet(),
    val weatherCity: String = "",
    val weatherUseCelsius: Boolean = true,
    val savedWeatherLocations: List<SavedWeatherLocation> = emptyList(),
    val selectedWeatherLocationIndex: Int = 0,
    val quickSettingsEnabled: Boolean = false,
    val quickSettingsSwipeAnywhere: Boolean = false,
    val quickSettingsTriggerMode: QuickSettingsTriggerMode = QuickSettingsTriggerMode.TAP,
    val quickSettingsCorner: QuickSettingsCorner = QuickSettingsCorner.TOP_RIGHT,
    val quickSettingsBoxOffsetX: Float = 0f,
    val quickSettingsBoxOffsetY: Float = 0f,
    val quickSettingsBoxSizeDp: Int = 72,
    val quickSettingsTiles: List<QuickSettingsTile> = QuickSettingsTile.DEFAULT_ORDER,
    val quickPanelItems: List<QuickPanelItem> = QuickPanelGridLogic.DEFAULT_ITEMS,
    val hasInitializedDefaults: Boolean = false,
)

class LauncherPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private fun load(): LauncherSettings {
        val rawWidgets = prefs.getString(KEY_PINNED_WIDGETS, null)
        val widgets = if (rawWidgets == null) {
            listOf(WIDGET_AT_A_GLANCE, WIDGET_CLOCK, WIDGET_WEATHER)
        } else {
            decodeList(rawWidgets)
        }
        val rawQsTiles = prefs.getString(KEY_QS_TILES, null)
        val qsTiles = if (rawQsTiles == null) {
            QuickSettingsTile.DEFAULT_ORDER
        } else {
            decodeList(rawQsTiles).mapNotNull { QuickSettingsTile.fromKey(it) }
        }
        val cols = prefs.getInt(KEY_GRID_COLUMNS, 4).coerceIn(4, 9)
        val rows = prefs.getInt(KEY_GRID_ROWS, 5).coerceIn(4, 8)
        val legacyHomeApps = decodeList(prefs.getString(KEY_PINNED_HOME, null))
        val decodedItems = HomeGridLogic.decodeItems(prefs.getString(KEY_HOME_ITEMS, null))
        val homeItems = (if (decodedItems.isEmpty() && (legacyHomeApps.isNotEmpty() || widgets.isNotEmpty()) && prefs.getBoolean(KEY_INITIALIZED, false)) {
            migrateLegacyToGrid(cols, rows, widgets, legacyHomeApps)
        } else {
            decodedItems
        }).filterNot { it is BuiltInWidgetHomeItem && it.widgetId == WIDGET_AT_A_GLANCE }
        val savedLocs = decodeLocations(prefs.getString(KEY_WEATHER_LOCATIONS, null))
        val selIdx = prefs.getInt(KEY_WEATHER_LOC_INDEX, 0).coerceIn(0, (savedLocs.size - 1).coerceAtLeast(0))
        return LauncherSettings(
            gridColumns = cols,
            gridRows = rows,
            showHomeLabels = prefs.getBoolean(KEY_SHOW_HOME_LABELS, true),
            loopHomePages = prefs.getBoolean(KEY_LOOP_HOME_PAGES, false),
            showPageIndicator = prefs.getBoolean(KEY_SHOW_PAGE_INDICATOR, true),
            allowHomeRotation = prefs.getBoolean(KEY_ALLOW_HOME_ROTATION, false),
            homePageCount = maxOf(
                prefs.getInt(KEY_HOME_PAGE_COUNT, 1),
                (homeItems.maxOfOrNull { it.page } ?: 0) + 1,
                1,
            ),
            defaultHomePage = prefs.getInt(KEY_DEFAULT_HOME_PAGE, 0).coerceIn(
                0,
                maxOf(
                    prefs.getInt(KEY_HOME_PAGE_COUNT, 1),
                    (homeItems.maxOfOrNull { it.page } ?: 0) + 1,
                    1,
                ) - 1,
            ),
            showAtAGlance = prefs.getBoolean(KEY_SHOW_AT_A_GLANCE, true),
            hasAskedAtAGlance = prefs.getBoolean(KEY_ASKED_AT_A_GLANCE, false),
            useGoogleAtAGlance = prefs.getBoolean(KEY_USE_GOOGLE_AT_A_GLANCE, false),
            showSongSearchInPill = prefs.getBoolean(KEY_SHOW_SONG_SEARCH, true),
            showDockSearchBar = prefs.getBoolean(KEY_SHOW_DOCK_SEARCH_BAR, true),
            dockSearchOpensGoogle = prefs.getBoolean(KEY_DOCK_SEARCH_GOOGLE, true),
            dockGoogleWidgetId = prefs.getInt(KEY_DOCK_GOOGLE_WIDGET_ID, -1),
            dockSuggestionsEnabled = prefs.getBoolean(KEY_DOCK_SUGGESTIONS, true),
            dockSuggestionCount = prefs.getInt(KEY_DOCK_SUGGESTION_COUNT, 5).coerceIn(1, MAX_DOCK_APPS),
            appLaunchCounts = decodeLaunchCounts(prefs.getString(KEY_APP_LAUNCH_COUNTS, null)),
            themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.key)),
            dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, true),
            accentPreset = AccentPreset.fromKey(prefs.getString(KEY_ACCENT_PRESET, AccentPreset.PIXEL_BLUE.key)),
            themedIcons = prefs.getBoolean(KEY_THEMED_ICONS, false),
            customWallpaperPath = prefs.getString(KEY_CUSTOM_WALLPAPER_PATH, null)?.takeIf { it.isNotBlank() },
            homeItems = homeItems,
            pinnedHomeApps = legacyHomeApps,
            pinnedDockApps = decodeList(prefs.getString(KEY_PINNED_DOCK, null)),
            pinnedWidgets = widgets,
            hiddenApps = decodeList(prefs.getString(KEY_HIDDEN_APPS, null)).toSet(),
            weatherCity = savedLocs.getOrNull(selIdx)?.name ?: prefs.getString(KEY_WEATHER_CITY, "").orEmpty(),
            weatherUseCelsius = prefs.getBoolean(KEY_WEATHER_CELSIUS, true),
            savedWeatherLocations = savedLocs,
            selectedWeatherLocationIndex = selIdx,
            quickSettingsEnabled = prefs.getBoolean(KEY_QS_ENABLED, false),
            quickSettingsSwipeAnywhere = prefs.getBoolean(KEY_QS_SWIPE_ANYWHERE, false),
            quickSettingsTriggerMode = QuickSettingsTriggerMode.fromKey(
                prefs.getString(KEY_QS_TRIGGER_MODE, QuickSettingsTriggerMode.TAP.key),
            ),
            quickSettingsCorner = QuickSettingsCorner.fromKey(
                prefs.getString(KEY_QS_CORNER, QuickSettingsCorner.TOP_RIGHT.key),
            ),
            quickSettingsBoxOffsetX = prefs.getFloat(KEY_QS_BOX_X, 0f).coerceIn(0f, 1f),
            quickSettingsBoxOffsetY = prefs.getFloat(KEY_QS_BOX_Y, 0f).coerceIn(0f, 1f),
            quickSettingsBoxSizeDp = prefs.getInt(KEY_QS_BOX_SIZE, 72).coerceIn(48, 140),
            quickSettingsTiles = qsTiles,
            quickPanelItems = QuickPanelGridLogic.decode(prefs.getString(KEY_QP_ITEMS, null)),
            hasInitializedDefaults = prefs.getBoolean(KEY_INITIALIZED, false),
        )
    }

    private fun migrateLegacyToGrid(cols: Int, rows: Int, widgets: List<String>, homeApps: List<String>): List<HomeItem> {
        val items = mutableListOf<HomeItem>()
        widgets.forEachIndexed { idx, widgetId ->
            val spanW = if (widgetId == WIDGET_AT_A_GLANCE) cols else 2
            val (p, c, r) = HomeGridLogic.findFirstFreeSlot(items, spanW, 1, cols, rows)
            items += BuiltInWidgetHomeItem("w_${widgetId}_$idx", widgetId, p, c, r, spanW, 1)
        }
        homeApps.forEachIndexed { idx, key ->
            val (p, c, r) = HomeGridLogic.findFirstFreeSlot(items, 1, 1, cols, rows)
            items += AppHomeItem("a_${idx}_${key.hashCode()}", key, p, c, r, 1, 1)
        }
        return items
    }

    private fun update(transform: (LauncherSettings) -> LauncherSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putInt(KEY_GRID_COLUMNS, next.gridColumns)
            .putInt(KEY_GRID_ROWS, next.gridRows)
            .putBoolean(KEY_SHOW_HOME_LABELS, next.showHomeLabels)
            .putBoolean(KEY_LOOP_HOME_PAGES, next.loopHomePages)
            .putBoolean(KEY_SHOW_PAGE_INDICATOR, next.showPageIndicator)
            .putBoolean(KEY_ALLOW_HOME_ROTATION, next.allowHomeRotation)
            .putInt(KEY_HOME_PAGE_COUNT, next.homePageCount)
            .putInt(KEY_DEFAULT_HOME_PAGE, next.defaultHomePage)
            .putBoolean(KEY_SHOW_AT_A_GLANCE, next.showAtAGlance)
            .putBoolean(KEY_ASKED_AT_A_GLANCE, next.hasAskedAtAGlance)
            .putBoolean(KEY_USE_GOOGLE_AT_A_GLANCE, next.useGoogleAtAGlance)
            .putBoolean(KEY_SHOW_SONG_SEARCH, next.showSongSearchInPill)
            .putBoolean(KEY_SHOW_DOCK_SEARCH_BAR, next.showDockSearchBar)
            .putBoolean(KEY_DOCK_SEARCH_GOOGLE, next.dockSearchOpensGoogle)
            .putInt(KEY_DOCK_GOOGLE_WIDGET_ID, next.dockGoogleWidgetId)
            .putBoolean(KEY_DOCK_SUGGESTIONS, next.dockSuggestionsEnabled)
            .putInt(KEY_DOCK_SUGGESTION_COUNT, next.dockSuggestionCount)
            .putString(KEY_APP_LAUNCH_COUNTS, encodeLaunchCounts(next.appLaunchCounts))
            .putString(KEY_THEME_MODE, next.themeMode.key)
            .putBoolean(KEY_DYNAMIC_COLOR, next.dynamicColor)
            .putString(KEY_ACCENT_PRESET, next.accentPreset.key)
            .putBoolean(KEY_THEMED_ICONS, next.themedIcons)
            .putString(KEY_CUSTOM_WALLPAPER_PATH, next.customWallpaperPath)
            .putString(KEY_HOME_ITEMS, HomeGridLogic.encodeItems(next.homeItems))
            .putString(KEY_PINNED_HOME, encodeList(next.pinnedHomeApps))
            .putString(KEY_PINNED_DOCK, encodeList(next.pinnedDockApps))
            .putString(KEY_PINNED_WIDGETS, encodeList(next.pinnedWidgets))
            .putString(KEY_HIDDEN_APPS, encodeList(next.hiddenApps.toList()))
            .putString(KEY_WEATHER_CITY, next.weatherCity)
            .putBoolean(KEY_WEATHER_CELSIUS, next.weatherUseCelsius)
            .putString(KEY_WEATHER_LOCATIONS, encodeLocations(next.savedWeatherLocations))
            .putInt(KEY_WEATHER_LOC_INDEX, next.selectedWeatherLocationIndex)
            .putBoolean(KEY_QS_ENABLED, next.quickSettingsEnabled)
            .putBoolean(KEY_QS_SWIPE_ANYWHERE, next.quickSettingsSwipeAnywhere)
            .putString(KEY_QS_TRIGGER_MODE, next.quickSettingsTriggerMode.key)
            .putString(KEY_QS_CORNER, next.quickSettingsCorner.key)
            .putFloat(KEY_QS_BOX_X, next.quickSettingsBoxOffsetX)
            .putFloat(KEY_QS_BOX_Y, next.quickSettingsBoxOffsetY)
            .putInt(KEY_QS_BOX_SIZE, next.quickSettingsBoxSizeDp)
            .putString(KEY_QS_TILES, encodeList(next.quickSettingsTiles.map { it.key }))
            .putString(KEY_QP_ITEMS, QuickPanelGridLogic.decode(null).let { QuickPanelGridLogic.encode(next.quickPanelItems) })
            .putBoolean(KEY_INITIALIZED, next.hasInitializedDefaults)
            .apply()
    }

    fun exportToJson(): String {
        val root = org.json.JSONObject()
        root.put("version", 1)
        val prefsObj = org.json.JSONObject()
        for ((k, v) in prefs.all) {
            when (v) {
                is Boolean -> prefsObj.put(k, v)
                is Int -> prefsObj.put(k, v)
                is Long -> prefsObj.put(k, v)
                is Float -> prefsObj.put(k, v.toDouble())
                is String -> prefsObj.put(k, v)
            }
        }
        root.put("prefs", prefsObj)
        return root.toString(2)
    }

    fun importFromJson(jsonStr: String): Boolean {
        return try {
            val root = org.json.JSONObject(jsonStr)
            val prefsObj = root.optJSONObject("prefs") ?: root
            val editor = prefs.edit()
            val floatKeys = setOf(KEY_QS_BOX_X, KEY_QS_BOX_Y)
            val keys = prefsObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = prefsObj.opt(k) ?: continue
                when {
                    v is Boolean -> editor.putBoolean(k, v)
                    k in floatKeys && v is Number -> editor.putFloat(k, v.toFloat())
                    v is Int -> editor.putInt(k, v)
                    v is Long -> editor.putInt(k, v.toInt())
                    v is Double -> editor.putFloat(k, v.toFloat())
                    v is String -> editor.putString(k, v)
                }
            }
            editor.apply()
            _settings.value = load()
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun setGridColumns(columns: Int) = update { it.copy(gridColumns = columns.coerceIn(4, 9)) }
    fun setGridRows(rows: Int) = update { it.copy(gridRows = rows.coerceIn(4, 8)) }
    fun setShowHomeLabels(show: Boolean) = update { it.copy(showHomeLabels = show) }
    fun setLoopHomePages(loop: Boolean) = update { it.copy(loopHomePages = loop) }
    fun setShowPageIndicator(show: Boolean) = update { it.copy(showPageIndicator = show) }
    fun setAllowHomeRotation(allow: Boolean) = update { it.copy(allowHomeRotation = allow) }
    fun setHiddenApps(keys: Set<String>) = update { it.copy(hiddenApps = keys) }
    fun setShowDockSearchBar(show: Boolean) = update { it.copy(showDockSearchBar = show) }
    fun setShowAtAGlance(show: Boolean) = update { it.copy(showAtAGlance = show) }
    fun setAtAGlanceChoice(useGoogle: Boolean, asked: Boolean = true) = update {
        it.copy(useGoogleAtAGlance = useGoogle, hasAskedAtAGlance = asked, showAtAGlance = true)
    }
    fun setShowSongSearchInPill(show: Boolean) = update { it.copy(showSongSearchInPill = show) }
    fun setDockSearchOpensGoogle(enabled: Boolean) = update { it.copy(dockSearchOpensGoogle = enabled) }
    fun setDockGoogleWidgetId(id: Int) = update { it.copy(dockGoogleWidgetId = id) }
    fun setDockSuggestionsEnabled(enabled: Boolean) = update { it.copy(dockSuggestionsEnabled = enabled) }
    fun setDockSuggestionCount(count: Int) = update { it.copy(dockSuggestionCount = count.coerceIn(1, MAX_DOCK_APPS)) }
    fun recordAppLaunch(appKey: String) = update { current ->
        val nextCounts = current.appLaunchCounts.toMutableMap()
        nextCounts[appKey] = (nextCounts[appKey] ?: 0) + 1
        current.copy(appLaunchCounts = nextCounts)
    }
    fun setThemeMode(mode: ThemeMode) = update { it.copy(themeMode = mode) }
    fun setDynamicColor(enabled: Boolean) = update { it.copy(dynamicColor = enabled) }
    fun setAccentPreset(preset: AccentPreset) = update { it.copy(accentPreset = preset, dynamicColor = false) }
    fun setThemedIcons(enabled: Boolean) = update { it.copy(themedIcons = enabled) }
    fun setCustomWallpaperPath(path: String?) = update { it.copy(customWallpaperPath = path) }
    fun setQuickSettingsEnabled(enabled: Boolean) = update { it.copy(quickSettingsEnabled = enabled) }
    fun setQuickSettingsSwipeAnywhere(enabled: Boolean) = update { it.copy(quickSettingsSwipeAnywhere = enabled) }
    fun setQuickSettingsTriggerMode(mode: QuickSettingsTriggerMode) = update { it.copy(quickSettingsTriggerMode = mode) }
    fun setQuickSettingsCorner(corner: QuickSettingsCorner) = update {
        it.copy(quickSettingsCorner = corner, quickSettingsBoxOffsetX = 0f)
    }
    fun setQuickSettingsBoxOffset(x: Float, y: Float) = update {
        it.copy(
            quickSettingsBoxOffsetX = x.coerceIn(0f, 1f),
            quickSettingsBoxOffsetY = y.coerceIn(0f, 1f),
        )
    }

    fun setQuickSettingsBoxSizeDp(sizeDp: Int) = update {
        it.copy(quickSettingsBoxSizeDp = sizeDp.coerceIn(48, 140))
    }

    fun commitQuickPanelTransform(
        itemId: String,
        targetCol: Int,
        targetRow: Int,
        targetColSpan: Int,
        targetRowSpan: Int,
    ) = update { current ->
        val item = current.quickPanelItems.firstOrNull { it.id == itemId } ?: return@update current
        val w = targetColSpan.coerceIn(1, QuickPanelGridLogic.COLS)
        val h = targetRowSpan.coerceIn(1, 2)
        val c = targetCol.coerceIn(0, QuickPanelGridLogic.COLS - w)
        val r = targetRow.coerceIn(0, QuickPanelGridLogic.ROWS - h)
        val updated = item.copy(col = c, row = r, colSpan = w, rowSpan = h)
        current.copy(quickPanelItems = QuickPanelGridLogic.placeWithCollisionPush(current.quickPanelItems, updated))
    }

    fun addQuickPanelItem(type: QuickPanelType) = update { current ->
        val slot = QuickPanelGridLogic.findFirstFreeSlot(current.quickPanelItems, type.defaultW, type.defaultH)
            ?: QuickPanelGridLogic.findFirstFreeSlot(current.quickPanelItems, 1, 1)
            ?: return@update current
        val w = if (QuickPanelGridLogic.canPlace(current.quickPanelItems, slot.first, slot.second, type.defaultW, type.defaultH)) type.defaultW else 1
        val h = if (QuickPanelGridLogic.canPlace(current.quickPanelItems, slot.first, slot.second, w, type.defaultH)) type.defaultH else 1
        val newItem = QuickPanelItem(
            id = "qp_${type.key}_${System.nanoTime()}",
            type = type,
            col = slot.first,
            row = slot.second,
            colSpan = w,
            rowSpan = h,
        )
        current.copy(quickPanelItems = current.quickPanelItems + newItem)
    }

    fun removeQuickPanelItem(itemId: String) = update { current ->
        current.copy(quickPanelItems = current.quickPanelItems.filterNot { it.id == itemId })
    }

    fun resetQuickPanelItems() = update { current ->
        current.copy(quickPanelItems = QuickPanelGridLogic.DEFAULT_ITEMS)
    }

    fun toggleQuickSettingsTile(tile: QuickSettingsTile) = update { current ->
        val list = current.quickSettingsTiles.toMutableList()
        if (tile in list) list.remove(tile) else list.add(tile)
        current.copy(quickSettingsTiles = list)
    }

    fun moveQuickSettingsTile(tile: QuickSettingsTile, delta: Int) = update { current ->
        val list = current.quickSettingsTiles.toMutableList()
        val idx = list.indexOf(tile)
        val target = idx + delta
        if (idx in list.indices && target in list.indices) {
            list.removeAt(idx)
            list.add(target, tile)
        }
        current.copy(quickSettingsTiles = list)
    }

    fun addOrSelectWeatherLocation(location: SavedWeatherLocation) = update { current ->
        val list = current.savedWeatherLocations.toMutableList()
        if (location.isCurrentLocation) {
            list.removeAll { it.isCurrentLocation }
            list.add(0, location)
            current.copy(
                savedWeatherLocations = list,
                selectedWeatherLocationIndex = 0,
                weatherCity = location.name,
            )
        } else {
            val existingIdx = list.indexOfFirst {
                !it.isCurrentLocation && it.name.equals(location.name, ignoreCase = true)
            }
            val targetIdx = if (existingIdx >= 0) {
                list[existingIdx] = location
                existingIdx
            } else {
                list.add(location)
                list.lastIndex
            }
            current.copy(
                savedWeatherLocations = list,
                selectedWeatherLocationIndex = targetIdx,
                weatherCity = location.name,
            )
        }
    }

    fun selectWeatherLocation(index: Int) = update { current ->
        val loc = current.savedWeatherLocations.getOrNull(index) ?: return@update current
        current.copy(
            selectedWeatherLocationIndex = index,
            weatherCity = loc.name,
        )
    }

    fun removeWeatherLocation(index: Int) = update { current ->
        if (index !in current.savedWeatherLocations.indices) return@update current
        val nextList = current.savedWeatherLocations.toMutableList().apply { removeAt(index) }
        val nextIdx = current.selectedWeatherLocationIndex.coerceIn(0, (nextList.size - 1).coerceAtLeast(0))
        current.copy(
            savedWeatherLocations = nextList,
            selectedWeatherLocationIndex = nextIdx,
            weatherCity = nextList.getOrNull(nextIdx)?.name ?: "",
        )
    }

    fun setWeatherUseCelsius(useCelsius: Boolean) = update { it.copy(weatherUseCelsius = useCelsius) }

    fun toggleHiddenApp(componentKey: String) = update { current ->
        val next = current.hiddenApps.toMutableSet()
        if (!next.add(componentKey)) next.remove(componentKey)
        current.copy(hiddenApps = next)
    }

    fun initializeDefaultLayoutIfNeeded(homeKeys: List<String>, dockKeys: List<String>) {
        if (_settings.value.hasInitializedDefaults) return
        update { current ->
            val cols = current.gridColumns
            val items = mutableListOf<HomeItem>()
            homeKeys.distinct().take(cols * 2).forEachIndexed { idx, key ->
                val c = idx % cols
                val r = idx / cols
                if (r < HomeGridLogic.DEFAULT_ROWS) {
                    items += AppHomeItem(
                        id = "a_init_${idx}_${key.hashCode()}",
                        appKey = key,
                        page = 0,
                        col = c,
                        row = r,
                    )
                }
            }
            current.copy(
                homeItems = items,
                pinnedHomeApps = homeKeys.distinct(),
                pinnedDockApps = dockKeys.distinct().take(MAX_DOCK_APPS),
                hasInitializedDefaults = true,
            )
        }
    }

    fun pinToHome(componentKey: String, preferredPage: Int = 0) = update { current ->
        val items = current.homeItems.toMutableList()
        val (p, c, r) = HomeGridLogic.findFirstFreeSlot(items, 1, 1, current.gridColumns, startPage = preferredPage)
        items += AppHomeItem(
            id = "a_${System.nanoTime()}_${componentKey.hashCode()}",
            appKey = componentKey,
            page = p,
            col = c,
            row = r,
        )
        current.copy(
            homeItems = items,
            pinnedHomeApps = (current.pinnedHomeApps + componentKey).distinct(),
        )
    }

    fun unpinFromHome(componentKey: String) = update { current ->
        current.copy(
            homeItems = current.homeItems.filterNot { it is AppHomeItem && it.appKey == componentKey },
            pinnedHomeApps = current.pinnedHomeApps.filterNot { it == componentKey },
        )
    }

    fun removeHomeItem(itemId: String): HomeItem? {
        var removed: HomeItem? = null
        update { current ->
            removed = current.homeItems.firstOrNull { it.id == itemId }
            current.copy(homeItems = current.homeItems.filterNot { it.id == itemId })
        }
        return removed
    }

    fun commitHomeItemTransform(
        itemId: String,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        targetColSpan: Int,
        targetRowSpan: Int,
        mergeTargetId: String? = null,
    ) = update { current ->
        val dragged = current.homeItems.firstOrNull { it.id == itemId } ?: return@update current
        val cols = current.gridColumns
        val rows = current.gridRows
        if (mergeTargetId != null && dragged is AppHomeItem) {
            val mergeTarget = current.homeItems.firstOrNull { it.id == mergeTargetId && it.id != itemId }
            when (mergeTarget) {
                is AppHomeItem -> {
                    val folder = FolderHomeItem(
                        id = "f_${System.nanoTime()}",
                        title = "Folder",
                        appKeys = listOf(mergeTarget.appKey, dragged.appKey).distinct(),
                        page = mergeTarget.page,
                        col = mergeTarget.col,
                        row = mergeTarget.row,
                    )
                    val remaining = current.homeItems.filterNot { it.id == itemId || it.id == mergeTargetId } + folder
                    return@update current.copy(homeItems = remaining)
                }
                is FolderHomeItem -> {
                    val updatedFolder = mergeTarget.copy(appKeys = (mergeTarget.appKeys + dragged.appKey).distinct())
                    val remaining = current.homeItems.filterNot { it.id == itemId }.map {
                        if (it.id == mergeTargetId) updatedFolder else it
                    }
                    return@update current.copy(homeItems = remaining)
                }
                else -> Unit
            }
        }
        val clampedW = targetColSpan.coerceIn(1, cols)
        val clampedH = targetRowSpan.coerceIn(1, rows)
        val clampedC = targetCol.coerceIn(0, (cols - clampedW).coerceAtLeast(0))
        val clampedR = targetRow.coerceIn(0, (rows - clampedH).coerceAtLeast(0))
        val clampedP = targetPage.coerceAtLeast(0)
        val updated = dragged.withPosition(clampedP, clampedC, clampedR).withSpan(clampedW, clampedH)
        val nextPageCount = maxOf(current.homePageCount, clampedP + 1)
        current.copy(
            homeItems = HomeGridLogic.placeWithCollisionPush(current.homeItems, updated, cols, rows),
            homePageCount = nextPageCount,
        )
    }

    fun addHomePage(): Int {
        var newIndex = 0
        update { current ->
            val currentCount = maxOf(current.homePageCount, (current.homeItems.maxOfOrNull { it.page } ?: 0) + 1, 1)
            newIndex = currentCount
            current.copy(homePageCount = currentCount + 1)
        }
        return newIndex
    }

    fun removeHomePage(pageIndex: Int): List<HomeItem> {
        var removedItems: List<HomeItem> = emptyList()
        update { current ->
            val currentCount = maxOf(current.homePageCount, (current.homeItems.maxOfOrNull { it.page } ?: 0) + 1, 1)
            if (currentCount <= 1 || pageIndex !in 0 until currentCount) return@update current
            removedItems = current.homeItems.filter { it.page == pageIndex }
            val nextItems = current.homeItems
                .filterNot { it.page == pageIndex }
                .map { item ->
                    if (item.page > pageIndex) item.withPosition(item.page - 1, item.col, item.row) else item
                }
            val nextCount = (currentCount - 1).coerceAtLeast(1)
            val nextDefault = when {
                current.defaultHomePage == pageIndex -> (pageIndex - 1).coerceAtLeast(0)
                current.defaultHomePage > pageIndex -> current.defaultHomePage - 1
                else -> current.defaultHomePage
            }.coerceIn(0, nextCount - 1)
            current.copy(
                homeItems = nextItems,
                homePageCount = nextCount,
                defaultHomePage = nextDefault,
            )
        }
        return removedItems
    }

    fun setDefaultHomePage(pageIndex: Int) = update { current ->
        val currentCount = maxOf(current.homePageCount, (current.homeItems.maxOfOrNull { it.page } ?: 0) + 1, 1)
        current.copy(defaultHomePage = pageIndex.coerceIn(0, currentCount - 1))
    }

    fun removeAppFromFolder(folderId: String, appKey: String) = update { current ->
        val folder = current.homeItems.firstOrNull { it.id == folderId } as? FolderHomeItem ?: return@update current
        val nextKeys = folder.appKeys.filterNot { it == appKey }
        val updatedItems = when {
            nextKeys.isEmpty() -> current.homeItems.filterNot { it.id == folderId }
            nextKeys.size == 1 -> current.homeItems.map {
                if (it.id == folderId) AppHomeItem("a_${System.nanoTime()}", nextKeys.first(), folder.page, folder.col, folder.row) else it
            }
            else -> current.homeItems.map {
                if (it.id == folderId) folder.copy(appKeys = nextKeys) else it
            }
        }
        current.copy(homeItems = updatedItems)
    }

    fun renameFolder(folderId: String, newTitle: String) = update { current ->
        val trimmed = newTitle.trim().ifBlank { "Folder" }
        current.copy(
            homeItems = current.homeItems.map {
                if (it is FolderHomeItem && it.id == folderId) it.copy(title = trimmed) else it
            },
        )
    }

    fun moveHomeItem(itemId: String, targetPage: Int, targetCol: Int, targetRow: Int) = update { current ->
        val target = current.homeItems.firstOrNull { it.id == itemId } ?: return@update current
        val cols = current.gridColumns
        val clampedCol = targetCol.coerceIn(0, (cols - target.colSpan).coerceAtLeast(0))
        val clampedRow = targetRow.coerceIn(0, (HomeGridLogic.DEFAULT_ROWS - target.rowSpan).coerceAtLeast(0))
        val clampedPage = targetPage.coerceAtLeast(0)
        if (HomeGridLogic.canPlace(current.homeItems, clampedPage, clampedCol, clampedRow, target.colSpan, target.rowSpan, cols, ignoreId = itemId)) {
            current.copy(
                homeItems = current.homeItems.map {
                    if (it.id == itemId) it.withPosition(clampedPage, clampedCol, clampedRow) else it
                },
            )
        } else {
            val (freePage, freeCol, freeRow) = HomeGridLogic.findFirstFreeSlot(
                current.homeItems.filterNot { it.id == itemId },
                target.colSpan,
                target.rowSpan,
                cols,
                startPage = clampedPage,
            )
            current.copy(
                homeItems = current.homeItems.map {
                    if (it.id == itemId) it.withPosition(freePage, freeCol, freeRow) else it
                },
            )
        }
    }

    fun resizeHomeItem(itemId: String, newColSpan: Int, newRowSpan: Int) = update { current ->
        val target = current.homeItems.firstOrNull { it.id == itemId } ?: return@update current
        if (target is AppHomeItem) return@update current
        val cols = current.gridColumns
        val clampedColSpan = newColSpan.coerceIn(1, (cols - target.col).coerceAtLeast(1))
        val clampedRowSpan = newRowSpan.coerceIn(1, (HomeGridLogic.DEFAULT_ROWS - target.row).coerceAtLeast(1))
        if (HomeGridLogic.canPlace(current.homeItems, target.page, target.col, target.row, clampedColSpan, clampedRowSpan, cols, ignoreId = itemId)) {
            current.copy(
                homeItems = current.homeItems.map {
                    if (it.id == itemId) it.withSpan(clampedColSpan, clampedRowSpan) else it
                },
            )
        } else {
            current
        }
    }

    fun replaceHomeItemApp(itemId: String, newKey: String) = update { current ->
        current.copy(
            homeItems = current.homeItems.map {
                if (it is AppHomeItem && it.id == itemId) it.copy(appKey = newKey) else it
            },
        )
    }

    fun addBuiltInWidgetItem(widgetId: String, colSpan: Int, rowSpan: Int, preferredPage: Int = 0) = update { current ->
        val cols = current.gridColumns
        val spanW = colSpan.coerceIn(1, cols)
        val spanH = rowSpan.coerceIn(1, HomeGridLogic.DEFAULT_ROWS)
        val (p, c, r) = HomeGridLogic.findFirstFreeSlot(current.homeItems, spanW, spanH, cols, startPage = preferredPage)
        val newItem = BuiltInWidgetHomeItem(
            id = "w_${widgetId}_${System.nanoTime()}",
            widgetId = widgetId,
            page = p,
            col = c,
            row = r,
            colSpan = spanW,
            rowSpan = spanH,
        )
        current.copy(
            homeItems = current.homeItems + newItem,
            pinnedWidgets = (current.pinnedWidgets + widgetId).distinct(),
        )
    }

    fun addLocalWidgetItem(specId: String, colSpan: Int, rowSpan: Int, preferredPage: Int = 0) = update { current ->
        val cols = current.gridColumns
        val rows = current.gridRows
        val spanW = colSpan.coerceIn(1, cols)
        val spanH = rowSpan.coerceIn(1, rows)
        val (p, c, r) = HomeGridLogic.findFirstFreeSlot(current.homeItems, spanW, spanH, cols, rows, startPage = preferredPage)
        val newItem = LocalWidgetHomeItem(
            id = "lw_${specId}_${System.nanoTime()}",
            specId = specId,
            page = p,
            col = c,
            row = r,
            colSpan = spanW,
            rowSpan = spanH,
        )
        current.copy(homeItems = current.homeItems + newItem)
    }

    fun addAppWidgetItem(
        appWidgetId: Int,
        providerLabel: String,
        packageName: String,
        colSpan: Int,
        rowSpan: Int,
        preferredPage: Int = 0,
    ) = update { current ->
        val cols = current.gridColumns
        val spanW = colSpan.coerceIn(1, cols)
        val spanH = rowSpan.coerceIn(1, HomeGridLogic.DEFAULT_ROWS)
        val (p, c, r) = HomeGridLogic.findFirstFreeSlot(current.homeItems, spanW, spanH, cols, startPage = preferredPage)
        val newItem = AppWidgetHomeItem(
            id = "aw_${appWidgetId}_${System.nanoTime()}",
            appWidgetId = appWidgetId,
            providerLabel = providerLabel,
            packageName = packageName,
            page = p,
            col = c,
            row = r,
            colSpan = spanW,
            rowSpan = spanH,
        )
        current.copy(homeItems = current.homeItems + newItem)
    }

    fun moveHomeApp(componentKey: String, delta: Int) = update { current ->
        val list = current.pinnedHomeApps.toMutableList()
        val idx = list.indexOf(componentKey)
        val target = idx + delta
        if (idx in list.indices && target in list.indices) {
            list.removeAt(idx)
            list.add(target, componentKey)
        }
        current.copy(pinnedHomeApps = list)
    }

    fun replaceHomeApp(oldKey: String, newKey: String) = update { current ->
        val updated = current.pinnedHomeApps.map { if (it == oldKey) newKey else it }.distinct()
        current.copy(pinnedHomeApps = updated)
    }

    fun pinToDock(componentKey: String) = update { current ->
        if (componentKey in current.pinnedDockApps) {
            current
        } else {
            val trimmed = if (current.pinnedDockApps.size >= MAX_DOCK_APPS) {
                current.pinnedDockApps.drop(1) + componentKey
            } else {
                current.pinnedDockApps + componentKey
            }
            current.copy(pinnedDockApps = trimmed)
        }
    }

    fun unpinFromDock(componentKey: String) = update { current ->
        current.copy(pinnedDockApps = current.pinnedDockApps.filterNot { it == componentKey })
    }

    fun replaceDockApp(oldKey: String, newKey: String) = update { current ->
        val updated = current.pinnedDockApps.map { if (it == oldKey) newKey else it }.distinct().take(MAX_DOCK_APPS)
        current.copy(pinnedDockApps = updated)
    }

    fun addWidget(widgetId: String) = addBuiltInWidgetItem(widgetId, colSpan = if (widgetId == WIDGET_AT_A_GLANCE) 4 else 2, rowSpan = 1)

    fun removeWidget(widgetId: String) = update { current ->
        current.copy(
            homeItems = current.homeItems.filterNot { it is BuiltInWidgetHomeItem && it.widgetId == widgetId },
            pinnedWidgets = current.pinnedWidgets.filterNot { it == widgetId },
        )
    }

    fun resetHomeLayout(): List<Int> {
        val orphanedIds = _settings.value.homeItems.filterIsInstance<AppWidgetHomeItem>().map { it.appWidgetId }
        update { current ->
            current.copy(
                gridColumns = 4,
                showHomeLabels = true,
                showAtAGlance = true,
                homeItems = emptyList(),
                pinnedHomeApps = emptyList(),
                pinnedDockApps = emptyList(),
                pinnedWidgets = listOf(WIDGET_AT_A_GLANCE, WIDGET_CLOCK, WIDGET_WEATHER),
                hasInitializedDefaults = false,
            )
        }
        return orphanedIds
    }

    private fun encodeList(items: List<String>): String = items.joinToString("\n")
    private fun decodeList(raw: String?): List<String> =
        raw?.split("\n")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

    private fun encodeLocations(items: List<SavedWeatherLocation>): String {
        val arr = org.json.JSONArray()
        items.forEach { loc ->
            arr.put(
                org.json.JSONObject()
                    .put("name", loc.name)
                    .put("lat", loc.latitude)
                    .put("lon", loc.longitude)
                    .put("cur", loc.isCurrentLocation),
            )
        }
        return arr.toString()
    }

    private fun decodeLocations(raw: String?): List<SavedWeatherLocation> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                    add(
                        SavedWeatherLocation(
                            name = name,
                            latitude = obj.optDouble("lat", 0.0),
                            longitude = obj.optDouble("lon", 0.0),
                            isCurrentLocation = obj.optBoolean("cur", false),
                        ),
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun encodeLaunchCounts(counts: Map<String, Int>): String {
        val obj = org.json.JSONObject()
        counts.entries.sortedByDescending { it.value }.take(40).forEach { (k, v) ->
            obj.put(k, v)
        }
        return obj.toString()
    }

    private fun decodeLaunchCounts(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optInt(k, 0))
                }
            }
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    companion object {
        private const val PREFS_NAME = "pixel_home_prefs"
        private const val KEY_GRID_COLUMNS = "grid_columns"
        private const val KEY_GRID_ROWS = "grid_rows"
        private const val KEY_SHOW_HOME_LABELS = "show_home_labels"
        private const val KEY_LOOP_HOME_PAGES = "loop_home_pages"
        private const val KEY_SHOW_PAGE_INDICATOR = "show_page_indicator"
        private const val KEY_ALLOW_HOME_ROTATION = "allow_home_rotation"
        private const val KEY_HOME_PAGE_COUNT = "home_page_count"
        private const val KEY_DEFAULT_HOME_PAGE = "default_home_page"
        private const val KEY_SHOW_AT_A_GLANCE = "show_at_a_glance"
        private const val KEY_ASKED_AT_A_GLANCE = "asked_at_a_glance"
        private const val KEY_USE_GOOGLE_AT_A_GLANCE = "use_google_at_a_glance"
        private const val KEY_SHOW_SONG_SEARCH = "show_song_search_pill"
        private const val KEY_SHOW_DOCK_SEARCH_BAR = "show_dock_search_bar"
        private const val KEY_DOCK_SEARCH_GOOGLE = "dock_search_google"
        private const val KEY_DOCK_GOOGLE_WIDGET_ID = "dock_google_widget_id"
        private const val KEY_DOCK_SUGGESTIONS = "dock_suggestions_enabled"
        private const val KEY_DOCK_SUGGESTION_COUNT = "dock_suggestion_count"
        private const val KEY_APP_LAUNCH_COUNTS = "app_launch_counts_json"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_ACCENT_PRESET = "accent_preset"
        private const val KEY_THEMED_ICONS = "themed_icons"
        private const val KEY_CUSTOM_WALLPAPER_PATH = "custom_wallpaper_path"
        private const val KEY_HOME_ITEMS = "home_items_v2"
        private const val KEY_PINNED_HOME = "pinned_home_apps"
        private const val KEY_PINNED_DOCK = "pinned_dock_apps"
        private const val KEY_PINNED_WIDGETS = "pinned_widgets"
        private const val KEY_HIDDEN_APPS = "hidden_apps"
        private const val KEY_WEATHER_CITY = "weather_city"
        private const val KEY_WEATHER_CELSIUS = "weather_celsius"
        private const val KEY_WEATHER_LOCATIONS = "weather_locations_json"
        private const val KEY_WEATHER_LOC_INDEX = "weather_location_index"
        private const val KEY_QS_ENABLED = "qs_enabled"
        private const val KEY_QS_SWIPE_ANYWHERE = "qs_swipe_anywhere"
        private const val KEY_QS_TRIGGER_MODE = "qs_trigger_mode"
        private const val KEY_QS_CORNER = "qs_corner"
        private const val KEY_QS_BOX_X = "qs_box_x"
        private const val KEY_QS_BOX_Y = "qs_box_y"
        private const val KEY_QS_BOX_SIZE = "qs_box_size_dp"
        private const val KEY_QS_TILES = "qs_tiles"
        private const val KEY_QP_ITEMS = "qp_grid_items"
        private const val KEY_INITIALIZED = "has_initialized_defaults"
        const val MAX_DOCK_APPS = 5

        const val WIDGET_AT_A_GLANCE = "at_a_glance"
        const val WIDGET_CLOCK = "clock"
        const val WIDGET_ANALOG_CLOCK = "analog_clock"
        const val WIDGET_WEATHER = "weather"
        const val WIDGET_WEATHER_FORECAST = "weather_forecast"
        const val WIDGET_BATTERY = "battery"
        const val WIDGET_CALENDAR = "calendar"
        const val WIDGET_WORLD_CLOCK = "world_clock"
        const val WIDGET_SEARCH_BAR = "search_bar"
        const val WIDGET_QUICK_NOTES = "quick_notes"
        const val WIDGET_STORAGE = "storage"
        const val WIDGET_SCREEN_TIME = "screen_time"
        const val WIDGET_QUICK_SETTINGS_CARD = "qs_card"
        const val WIDGET_STOPWATCH = "stopwatch"
        const val WIDGET_DAILY_QUOTE = "daily_quote"
        const val WIDGET_NOW_PLAYING = "now_playing"
    }
}
