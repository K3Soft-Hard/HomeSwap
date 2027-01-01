package org.homeswap.trebuchet.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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

data class LauncherSettings(
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val showHomeLabels: Boolean = true,
    val loopHomePages: Boolean = false,
    val showPageIndicator: Boolean = true,
    val allowHomeRotation: Boolean = false,
    val homePageCount: Int = 1,
    val defaultHomePage: Int = 0,
    val dockSuggestionsEnabled: Boolean = true,
    val dockSuggestionCount: Int = 5,
    val appLaunchCounts: Map<String, Int> = emptyMap(),
    val themedIcons: Boolean = false,
    val customWallpaperPath: String? = null,
    val homeItems: List<HomeItem> = emptyList(),
    val pinnedHomeApps: List<String> = emptyList(),
    val pinnedDockApps: List<String> = emptyList(),
    val hiddenApps: Set<String> = emptySet(),
    val lockedApps: Set<String> = emptySet(),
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
        val rawQsTiles = prefs.getString(KEY_QS_TILES, null)
        val qsTiles = if (rawQsTiles == null) {
            QuickSettingsTile.DEFAULT_ORDER
        } else {
            decodeList(rawQsTiles).mapNotNull { QuickSettingsTile.fromKey(it) }
        }
        val cols = prefs.getInt(KEY_GRID_COLUMNS, 4).coerceIn(4, 9)
        val rows = prefs.getInt(KEY_GRID_ROWS, 5).coerceIn(4, 8)
        val homeItems = HomeGridLogic.decodeItems(prefs.getString(KEY_HOME_ITEMS, null))
        val pageCount = maxOf(
            prefs.getInt(KEY_HOME_PAGE_COUNT, 1),
            (homeItems.maxOfOrNull { it.page } ?: 0) + 1,
            1,
        )
        return LauncherSettings(
            gridColumns = cols,
            gridRows = rows,
            showHomeLabels = prefs.getBoolean(KEY_SHOW_HOME_LABELS, true),
            loopHomePages = prefs.getBoolean(KEY_LOOP_HOME_PAGES, false),
            showPageIndicator = prefs.getBoolean(KEY_SHOW_PAGE_INDICATOR, true),
            allowHomeRotation = prefs.getBoolean(KEY_ALLOW_HOME_ROTATION, false),
            homePageCount = pageCount,
            defaultHomePage = prefs.getInt(KEY_DEFAULT_HOME_PAGE, 0).coerceIn(0, pageCount - 1),
            dockSuggestionsEnabled = prefs.getBoolean(KEY_DOCK_SUGGESTIONS, true),
            dockSuggestionCount = prefs.getInt(KEY_DOCK_SUGGESTION_COUNT, 5).coerceIn(1, MAX_DOCK_APPS),
            appLaunchCounts = decodeLaunchCounts(prefs.getString(KEY_APP_LAUNCH_COUNTS, null)),
            themedIcons = prefs.getBoolean(KEY_THEMED_ICONS, false),
            customWallpaperPath = prefs.getString(KEY_CUSTOM_WALLPAPER_PATH, null)?.takeIf { it.isNotBlank() },
            homeItems = homeItems,
            pinnedHomeApps = decodeList(prefs.getString(KEY_PINNED_HOME, null)),
            pinnedDockApps = decodeList(prefs.getString(KEY_PINNED_DOCK, null)),
            hiddenApps = decodeList(prefs.getString(KEY_HIDDEN_APPS, null)).toSet(),
            lockedApps = decodeList(prefs.getString(KEY_LOCKED_APPS, null)).toSet(),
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
            .putBoolean(KEY_DOCK_SUGGESTIONS, next.dockSuggestionsEnabled)
            .putInt(KEY_DOCK_SUGGESTION_COUNT, next.dockSuggestionCount)
            .putString(KEY_APP_LAUNCH_COUNTS, encodeLaunchCounts(next.appLaunchCounts))
            .putBoolean(KEY_THEMED_ICONS, next.themedIcons)
            .putString(KEY_CUSTOM_WALLPAPER_PATH, next.customWallpaperPath)
            .putString(KEY_HOME_ITEMS, HomeGridLogic.encodeItems(next.homeItems))
            .putString(KEY_PINNED_HOME, encodeList(next.pinnedHomeApps))
            .putString(KEY_PINNED_DOCK, encodeList(next.pinnedDockApps))
            .putString(KEY_HIDDEN_APPS, encodeList(next.hiddenApps.toList()))
            .putString(KEY_LOCKED_APPS, encodeList(next.lockedApps.toList()))
            .putBoolean(KEY_QS_ENABLED, next.quickSettingsEnabled)
            .putBoolean(KEY_QS_SWIPE_ANYWHERE, next.quickSettingsSwipeAnywhere)
            .putString(KEY_QS_TRIGGER_MODE, next.quickSettingsTriggerMode.key)
            .putString(KEY_QS_CORNER, next.quickSettingsCorner.key)
            .putFloat(KEY_QS_BOX_X, next.quickSettingsBoxOffsetX)
            .putFloat(KEY_QS_BOX_Y, next.quickSettingsBoxOffsetY)
            .putInt(KEY_QS_BOX_SIZE, next.quickSettingsBoxSizeDp)
            .putString(KEY_QS_TILES, encodeList(next.quickSettingsTiles.map { it.key }))
            .putString(KEY_QP_ITEMS, QuickPanelGridLogic.encode(next.quickPanelItems))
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
    fun setLockedApps(keys: Set<String>) = update { it.copy(lockedApps = keys) }
    fun toggleLockedApp(componentKey: String) = update { current ->
        val next = current.lockedApps.toMutableSet()
        if (!next.add(componentKey)) next.remove(componentKey)
        current.copy(lockedApps = next)
    }

    fun setDockSuggestionsEnabled(enabled: Boolean) = update { it.copy(dockSuggestionsEnabled = enabled) }
    fun setDockSuggestionCount(count: Int) = update { it.copy(dockSuggestionCount = count.coerceIn(1, MAX_DOCK_APPS)) }
    fun recordAppLaunch(appKey: String) = update { current ->
        val nextCounts = current.appLaunchCounts.toMutableMap()
        nextCounts[appKey] = (nextCounts[appKey] ?: 0) + 1
        current.copy(appLaunchCounts = nextCounts)
    }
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

    fun toggleHiddenApp(componentKey: String) = update { current ->
        val next = current.hiddenApps.toMutableSet()
        if (!next.add(componentKey)) next.remove(componentKey)
        current.copy(hiddenApps = next)
    }

    fun initializeDefaultLayoutIfNeeded(homeKeys: List<String>, dockKeys: List<String>) {
        if (_settings.value.hasInitializedDefaults) return
        update { current ->
            val cols = current.gridColumns
            val rows = current.gridRows
            val items = mutableListOf<HomeItem>()
            // Default Trebuchet Clock widget at top
            items += BuiltInWidgetHomeItem(
                id = "w_init_clock",
                widgetId = WIDGET_CLOCK,
                page = 0,
                col = 0,
                row = 0,
                colSpan = cols,
                rowSpan = 1,
            )
            val startRow = (rows - 2).coerceAtLeast(1)
            homeKeys.distinct().take(cols * 2).forEachIndexed { idx, key ->
                val c = idx % cols
                val r = startRow + (idx / cols)
                if (r < rows) {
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
        val (p, c, r) = HomeGridLogic.findFirstFreeSlot(items, 1, 1, current.gridColumns, current.gridRows, startPage = preferredPage)
        items += AppHomeItem(
            id = "a_${System.nanoTime()}_${componentKey.hashCode()}",
            appKey = componentKey,
            page = p,
            col = c,
            row = r,
        )
        current.copy(
            homeItems = items,
            homePageCount = maxOf(current.homePageCount, p + 1),
            pinnedHomeApps = (current.pinnedHomeApps + componentKey).distinct(),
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

    fun replaceHomeItemApp(itemId: String, newKey: String) = update { current ->
        current.copy(
            homeItems = current.homeItems.map {
                if (it is AppHomeItem && it.id == itemId) it.copy(appKey = newKey) else it
            },
        )
    }

    fun addBuiltInWidgetItem(widgetId: String, colSpan: Int, rowSpan: Int, preferredPage: Int = 0) = update { current ->
        val cols = current.gridColumns
        val rows = current.gridRows
        val spanW = colSpan.coerceIn(1, cols)
        val spanH = rowSpan.coerceIn(1, rows)
        val (p, c, r) = HomeGridLogic.findFirstFreeSlot(current.homeItems, spanW, spanH, cols, rows, startPage = preferredPage)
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
            homePageCount = maxOf(current.homePageCount, p + 1),
        )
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
        val rows = current.gridRows
        val spanW = colSpan.coerceIn(1, cols)
        val spanH = rowSpan.coerceIn(1, rows)
        val (p, c, r) = HomeGridLogic.findFirstFreeSlot(current.homeItems, spanW, spanH, cols, rows, startPage = preferredPage)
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
        current.copy(
            homeItems = current.homeItems + newItem,
            homePageCount = maxOf(current.homePageCount, p + 1),
        )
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

    fun resetHomeLayout(): List<Int> {
        val orphanedIds = _settings.value.homeItems.filterIsInstance<AppWidgetHomeItem>().map { it.appWidgetId }
        update { current ->
            current.copy(
                gridColumns = 4,
                gridRows = 5,
                showHomeLabels = true,
                homeItems = emptyList(),
                pinnedHomeApps = emptyList(),
                pinnedDockApps = emptyList(),
                hasInitializedDefaults = false,
            )
        }
        return orphanedIds
    }

    private fun encodeList(items: List<String>): String = items.joinToString("\n")
    private fun decodeList(raw: String?): List<String> =
        raw?.split("\n")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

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
        private const val PREFS_NAME = "trebuchet_home_prefs"
        private const val KEY_GRID_COLUMNS = "grid_columns"
        private const val KEY_GRID_ROWS = "grid_rows"
        private const val KEY_SHOW_HOME_LABELS = "show_home_labels"
        private const val KEY_LOOP_HOME_PAGES = "loop_home_pages"
        private const val KEY_SHOW_PAGE_INDICATOR = "show_page_indicator"
        private const val KEY_ALLOW_HOME_ROTATION = "allow_home_rotation"
        private const val KEY_HOME_PAGE_COUNT = "home_page_count"
        private const val KEY_DEFAULT_HOME_PAGE = "default_home_page"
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
        private const val KEY_HIDDEN_APPS = "hidden_apps"
        private const val KEY_LOCKED_APPS = "locked_apps"
        private const val KEY_APP_LOCK_PIN = "app_lock_pin"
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

        const val WIDGET_CLOCK = "trebuchet_clock"
    }
}
