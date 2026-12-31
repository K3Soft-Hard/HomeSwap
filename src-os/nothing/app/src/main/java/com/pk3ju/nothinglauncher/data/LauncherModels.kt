package com.pk3ju.nothinglauncher.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * 56 authentic Nothing OS built-in widgets grouped into 7 categories.
 * Clocks, calendars, weather, torch, and tools can shrink down to 1x1 square or 2x1 compact!
 */
enum class BuiltInWidgetType(
    val title: String,
    val subtitle: String,
    val category: String,
    val defaultColSpan: Int,
    val defaultRowSpan: Int,
    val minColSpan: Int = 1,
    val minRowSpan: Int = 1
) {
    // --- WEATHER & ESSENTIAL (4) ---
    WEATHER_CARD("Nothing Weather", "Live dot-matrix weather & temp", "WEATHER", 2, 1, 1, 1),
    WEATHER_FORECAST("Hourly Forecast", "4-hour dot-matrix weather bar", "WEATHER", 4, 1, 2, 1),
    ESSENTIAL_TODAY("Essential Space", "Live events & tasks from captures", "WEATHER", 2, 2, 2, 1),
    MOON_PHASE("Moon Phase", "Live lunar phase dot-matrix orb", "WEATHER", 1, 1, 1, 1),

    // --- TIME & CLOCKS (10) ---
    DOT_CLOCK("Dot-Matrix Clock", "Digital dot-matrix time & date", "TIME", 2, 1, 1, 1),
    ANALOG_CLOCK("Analog Clock", "60-tick Nothing dial & red hand", "TIME", 2, 2, 1, 1),
    DUAL_CLOCK("World Clock", "Local, UTC & Tokyo live time", "TIME", 2, 1, 1, 1),
    FLIP_CLOCK("Split Flip Clock", "Minimal dual-panel Nothing clock", "TIME", 2, 1, 1, 1),
    WORD_CLOCK("Word Clock", "Minimal typographic time readout", "TIME", 2, 1, 1, 1),
    SECONDS_CIRCLE("Dot Seconds", "Live 60-dot circular seconds ring", "TIME", 1, 1, 1, 1),
    DATE_CARD("Calendar Day", "Large day number & month card", "TIME", 1, 1, 1, 1),
    CALENDAR_MONTH("Month Calendar", "Compact or full monthly calendar", "TIME", 2, 2, 1, 1),
    WEEK_STRIP("Week Strip", "Mon–Sun dot-matrix week bar", "TIME", 4, 1, 2, 1),
    BINARY_CLOCK("Binary Matrix", "Dot-matrix BCD binary clock", "TIME", 2, 1, 1, 1),

    // --- PROGRESS & TRACKERS (8) ---
    DAY_PROGRESS("Day Progress", "Elapsed % of today with dot bar", "PROGRESS", 2, 1, 1, 1),
    WEEK_PROGRESS("Week Progress", "Elapsed % of current week", "PROGRESS", 2, 1, 1, 1),
    MONTH_PROGRESS("Month Progress", "Elapsed % of current month", "PROGRESS", 2, 1, 1, 1),
    YEAR_PROGRESS("Year Progress", "Elapsed % & day number of year", "PROGRESS", 2, 1, 1, 1),
    HABIT_STREAK("Habit Streak", "Interactive 7-day dot streak tracker", "PROGRESS", 2, 1, 2, 1),
    WATER_TRACKER("Hydration Dots", "Interactive 8-cup daily water log", "PROGRESS", 2, 1, 1, 1),
    MOOD_DOTS("Daily Mood", "Interactive 5-dot mood selector", "PROGRESS", 2, 1, 1, 1),
    WEEKEND_COUNTDOWN("Weekend Counter", "Days remaining until weekend", "PROGRESS", 2, 1, 1, 1),

    // --- TOOLS & SENSORS (10) ---
    STOPWATCH("Stopwatch", "Interactive start/pause/reset", "TOOLS", 2, 1, 1, 1),
    COUNTDOWN("Quick Timer", "1m / 5m / 10m countdown timer", "TOOLS", 2, 1, 1, 1),
    POMODORO("Focus 25m", "Pomodoro 25-minute focus dial", "TOOLS", 2, 1, 1, 1),
    BREATHE_BOX("Box Breathe", "4-4-4-4 interactive breathing dot", "TOOLS", 1, 1, 1, 1),
    COMPASS("Live Compass", "Magnetic heading & rotating dial", "TOOLS", 2, 2, 1, 1),
    BUBBLE_LEVEL("Spirit Level", "Live tilt bubble sensor level", "TOOLS", 2, 1, 1, 1),
    LIGHT_METER("Ambient Lux", "Live light sensor lux meter", "TOOLS", 1, 1, 1, 1),
    STEP_COUNTER("Pedometer", "Live hardware step counter", "TOOLS", 1, 1, 1, 1),
    COUNTER("Tally Counter", "Interactive +/- dot counter", "TOOLS", 2, 1, 1, 1),
    DICE_ROLLER("Dot Dice", "Tap to roll a dot-matrix die", "TOOLS", 1, 1, 1, 1),

    // --- NOTES & PLAYFUL (6) ---
    QUICK_NOTE("Quick Note", "Tap to edit home screen memo", "NOTES", 2, 1, 1, 1),
    CHECKLIST("Mini Checklist", "3 interactive checkable tasks", "NOTES", 2, 2, 1, 1),
    DAILY_QUOTE("Nothing Motto", "Minimal quote card (tap to cycle)", "NOTES", 2, 1, 1, 1),
    COIN_FLIP("Coin Flip", "Tap to flip Heads / Tails", "NOTES", 1, 1, 1, 1),
    DECISION_DOT("Yes / No Orb", "Tap for Nothing Red/White answer", "NOTES", 1, 1, 1, 1),
    MORSE_CLOCK("Morse Time", "Live hour/min in Morse dots", "NOTES", 2, 1, 1, 1),

    // --- CONTROLS & SHORTCUTS (11) ---
    TORCH_PILL("Torch Toggle", "Instant flashlight on/off tile", "CONTROLS", 1, 1, 1, 1),
    WIFI_TILE("Wi-Fi", "Quick Wi-Fi status & settings", "CONTROLS", 1, 1, 1, 1),
    BLUETOOTH_TILE("Bluetooth", "Quick Bluetooth tile & settings", "CONTROLS", 1, 1, 1, 1),
    SOUND_TILE("Sound Mode", "Live ringer mode & settings", "CONTROLS", 1, 1, 1, 1),
    VOLUME_WIDGET("Media Volume", "Interactive volume +/- dot bar", "CONTROLS", 2, 1, 1, 1),
    BRIGHTNESS_CARD("Display", "Screen brightness % & settings", "CONTROLS", 2, 1, 1, 1),
    CAMERA_PILL("Camera & Photos", "Quick launch Camera & Gallery", "CONTROLS", 2, 1, 1, 1),
    ALARM_SHORTCUT("Next Alarm", "Next scheduled alarm & Clock", "CONTROLS", 2, 1, 1, 1),
    QUICK_SETTINGS_ROW("Control Trio", "Torch, Wi-Fi & Sound pill bar", "CONTROLS", 2, 1, 2, 1),
    NOTHING_APPS_PILL("Nothing Suite", "Quick launch Weather & Essential", "CONTROLS", 2, 1, 1, 1),
    SEARCH_PILL("Nothing Search", "Minimal dot-matrix search bar", "CONTROLS", 4, 1, 2, 1),

    // --- SYSTEM & DEVICE (7) ---
    BATTERY_BAR("Battery Bar", "Live % & 10-dot charging bar", "SYSTEM", 2, 1, 1, 1),
    BATTERY_RING("Battery Ring", "Circular battery % & dot arc", "SYSTEM", 1, 1, 1, 1),
    BATTERY_TEMP("Battery Temp", "Live °C temp & voltage readout", "SYSTEM", 2, 1, 1, 1),
    STORAGE_BAR("Storage", "Live internal storage usage", "SYSTEM", 2, 1, 1, 1),
    RAM_BAR("Memory (RAM)", "Live device memory usage", "SYSTEM", 2, 1, 1, 1),
    NETWORK_STATUS("Network", "Live Wi-Fi / Cellular status", "SYSTEM", 2, 1, 1, 1),
    UPTIME_CARD("Device Uptime", "Time since boot & OS version", "SYSTEM", 2, 1, 1, 1),
    GLYPH_MATRIX("Glyph Matrix", "Custom dot-matrix art, clock & animations", "TOOLS", 2, 2, 1, 1)
}

sealed class HomeItem {
    abstract val id: String
    abstract val page: Int
    abstract val col: Int
    abstract val row: Int
    abstract val colSpan: Int
    abstract val rowSpan: Int

    data class App(
        override val id: String = UUID.randomUUID().toString(),
        override val page: Int,
        override val col: Int,
        override val row: Int,
        override val colSpan: Int = 1,
        override val rowSpan: Int = 1,
        val packageName: String
    ) : HomeItem()

    data class Folder(
        override val id: String = UUID.randomUUID().toString(),
        override val page: Int,
        override val col: Int,
        override val row: Int,
        override val colSpan: Int = 1,
        override val rowSpan: Int = 1,
        val title: String = "Folder",
        val packages: List<String>
    ) : HomeItem()

    data class BuiltInWidget(
        override val id: String = UUID.randomUUID().toString(),
        override val page: Int,
        override val col: Int,
        override val row: Int,
        override val colSpan: Int,
        override val rowSpan: Int,
        val widgetType: BuiltInWidgetType
    ) : HomeItem()

    data class ExternalWidget(
        override val id: String = UUID.randomUUID().toString(),
        override val page: Int,
        override val col: Int,
        override val row: Int,
        override val colSpan: Int = 4,
        override val rowSpan: Int = 2,
        val appWidgetId: Int
    ) : HomeItem()

    fun withBounds(
        page: Int = this.page,
        col: Int = this.col,
        row: Int = this.row,
        colSpan: Int = this.colSpan,
        rowSpan: Int = this.rowSpan
    ): HomeItem = when (this) {
        is App -> copy(page = page, col = col, row = row, colSpan = colSpan, rowSpan = rowSpan)
        is Folder -> copy(page = page, col = col, row = row, colSpan = colSpan, rowSpan = rowSpan)
        is BuiltInWidget -> copy(page = page, col = col, row = row, colSpan = colSpan, rowSpan = rowSpan)
        is ExternalWidget -> copy(page = page, col = col, row = row, colSpan = colSpan, rowSpan = rowSpan)
    }
}

object GridMath {
    fun overlaps(
        colA: Int, rowA: Int, colSpanA: Int, rowSpanA: Int,
        colB: Int, rowB: Int, colSpanB: Int, rowSpanB: Int
    ): Boolean {
        val noOverlap = colA + colSpanA <= colB ||
            colB + colSpanB <= colA ||
            rowA + rowSpanA <= rowB ||
            rowB + rowSpanB <= rowA
        return !noOverlap
    }

    fun isAreaFree(
        items: List<HomeItem>,
        page: Int,
        col: Int,
        row: Int,
        colSpan: Int,
        rowSpan: Int,
        gridCols: Int,
        gridRows: Int,
        ignoreItemId: String? = null
    ): Boolean {
        if (col < 0 || row < 0 || col + colSpan > gridCols || row + rowSpan > gridRows) return false
        return items.none { other ->
            other.page == page &&
                other.id != ignoreItemId &&
                overlaps(col, row, colSpan, rowSpan, other.col, other.row, other.colSpan, other.rowSpan)
        }
    }

    fun findFirstFreeSpot(
        items: List<HomeItem>,
        page: Int,
        colSpan: Int,
        rowSpan: Int,
        gridCols: Int,
        gridRows: Int
    ): Pair<Int, Int>? {
        val safeW = colSpan.coerceAtMost(gridCols)
        val safeH = rowSpan.coerceAtMost(gridRows)
        for (r in 0..(gridRows - safeH)) {
            for (c in 0..(gridCols - safeW)) {
                if (isAreaFree(items, page, c, r, safeW, safeH, gridCols, gridRows)) {
                    return c to r
                }
            }
        }
        return null
    }

    fun findItemAt(
        items: List<HomeItem>,
        page: Int,
        col: Int,
        row: Int,
        ignoreItemId: String? = null
    ): HomeItem? {
        return items.firstOrNull { item ->
            item.page == page &&
                item.id != ignoreItemId &&
                col in item.col until (item.col + item.colSpan) &&
                row in item.row until (item.row + item.rowSpan)
        }
    }

    fun findNearestFreeSpot(
        items: List<HomeItem>,
        page: Int,
        desiredCol: Int,
        desiredRow: Int,
        colSpan: Int,
        rowSpan: Int,
        gridCols: Int,
        gridRows: Int,
        ignoreItemId: String? = null
    ): Pair<Int, Int>? {
        val maxCol = (gridCols - colSpan).coerceAtLeast(0)
        val maxRow = (gridRows - rowSpan).coerceAtLeast(0)
        val clampedCol = desiredCol.coerceIn(0, maxCol)
        val clampedRow = desiredRow.coerceIn(0, maxRow)
        if (isAreaFree(items, page, clampedCol, clampedRow, colSpan, rowSpan, gridCols, gridRows, ignoreItemId)) {
            return clampedCol to clampedRow
        }
        var best: Pair<Int, Int>? = null
        var bestDistSq = Int.MAX_VALUE
        for (r in 0..maxRow) {
            for (c in 0..maxCol) {
                if (isAreaFree(items, page, c, r, colSpan, rowSpan, gridCols, gridRows, ignoreItemId)) {
                    val dc = c - clampedCol
                    val dr = r - clampedRow
                    val distSq = dc * dc + dr * dr
                    if (distSq < bestDistSq) {
                        bestDistSq = distSq
                        best = c to r
                    }
                }
            }
        }
        return best
    }

    /**
     * Launcher3 / Lawnchair style push-aside rearrangement:
     * Places [movingItem] at ([targetCol], [targetRow], [targetColSpan], [targetRowSpan]) on [targetPage],
     * automatically relocating any overlapping items on that page to their nearest free cells.
     * Returns the updated full items list if rearrangement succeeds, or null if the page cannot fit all items.
     */
    fun resolvePlacementWithPush(
        allItems: List<HomeItem>,
        movingItem: HomeItem,
        targetPage: Int,
        targetCol: Int,
        targetRow: Int,
        targetColSpan: Int,
        targetRowSpan: Int,
        gridCols: Int,
        gridRows: Int
    ): List<HomeItem>? {
        val w = targetColSpan.coerceIn(1, gridCols)
        val h = targetRowSpan.coerceIn(1, gridRows)
        val c = targetCol.coerceIn(0, (gridCols - w).coerceAtLeast(0))
        val r = targetRow.coerceIn(0, (gridRows - h).coerceAtLeast(0))

        val placedMoving = movingItem.withBounds(
            page = targetPage,
            col = c,
            row = r,
            colSpan = w,
            rowSpan = h
        )

        val otherPages = allItems.filter { it.page != targetPage && it.id != movingItem.id }
        val samePageOthers = allItems.filter { it.page == targetPage && it.id != movingItem.id }

        val colliders = samePageOthers.filter { other ->
            overlaps(c, r, w, h, other.col, other.row, other.colSpan, other.rowSpan)
        }
        if (colliders.isEmpty()) {
            return otherPages + samePageOthers + placedMoving
        }

        val colliderIds = colliders.map { it.id }.toSet()
        val working = (samePageOthers.filter { it.id !in colliderIds } + placedMoving).toMutableList()

        // Relocate larger colliding widgets first, then 1x1 app icons, preferring each item's closest free spot
        val sortedColliders = colliders.sortedByDescending { it.colSpan * it.rowSpan }
        for (colItem in sortedColliders) {
            val spot = findNearestFreeSpot(
                items = working,
                page = targetPage,
                desiredCol = colItem.col,
                desiredRow = colItem.row,
                colSpan = colItem.colSpan,
                rowSpan = colItem.rowSpan,
                gridCols = gridCols,
                gridRows = gridRows
            ) ?: return null
            working.add(colItem.withBounds(col = spot.first, row = spot.second))
        }

        return otherPages + working
    }
}

object HomeItemSerializer {
    fun encode(items: List<HomeItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("page", item.page)
            obj.put("col", item.col)
            obj.put("row", item.row)
            obj.put("colSpan", item.colSpan)
            obj.put("rowSpan", item.rowSpan)
            when (item) {
                is HomeItem.App -> {
                    obj.put("type", "APP")
                    obj.put("pkg", item.packageName)
                }
                is HomeItem.Folder -> {
                    obj.put("type", "FOLDER")
                    obj.put("title", item.title)
                    val pkgs = JSONArray()
                    item.packages.forEach { pkgs.put(it) }
                    obj.put("pkgs", pkgs)
                }
                is HomeItem.BuiltInWidget -> {
                    obj.put("type", "BUILTIN")
                    obj.put("widgetType", item.widgetType.name)
                }
                is HomeItem.ExternalWidget -> {
                    obj.put("type", "EXTERNAL")
                    obj.put("widgetId", item.appWidgetId)
                }
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decode(raw: String?): List<HomeItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<HomeItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", UUID.randomUUID().toString())
                val page = obj.optInt("page", 0).coerceAtLeast(0)
                val col = obj.optInt("col", 0).coerceAtLeast(0)
                val row = obj.optInt("row", 0).coerceAtLeast(0)
                val colSpan = obj.optInt("colSpan", 1).coerceAtLeast(1)
                val rowSpan = obj.optInt("rowSpan", 1).coerceAtLeast(1)
                when (obj.optString("type")) {
                    "APP" -> {
                        val pkg = obj.optString("pkg")
                        if (pkg.isNotBlank()) {
                            result.add(HomeItem.App(id, page, col, row, colSpan, rowSpan, pkg))
                        }
                    }
                    "FOLDER" -> {
                        val title = obj.optString("title", "Folder")
                        val pkgsArr = obj.optJSONArray("pkgs")
                        val pkgs = mutableListOf<String>()
                        if (pkgsArr != null) {
                            for (j in 0 until pkgsArr.length()) {
                                val p = pkgsArr.optString(j)
                                if (p.isNotBlank()) pkgs.add(p)
                            }
                        }
                        if (pkgs.isNotEmpty()) {
                            result.add(HomeItem.Folder(id, page, col, row, colSpan, rowSpan, title, pkgs))
                        }
                    }
                    "BUILTIN" -> {
                        val typeName = obj.optString("widgetType")
                        // Map legacy WORLD_CLOCK -> DUAL_CLOCK cleanly
                        val wt = BuiltInWidgetType.entries.firstOrNull { it.name == typeName }
                            ?: if (typeName == "WORLD_CLOCK") BuiltInWidgetType.DUAL_CLOCK else null
                        if (wt != null) {
                            result.add(HomeItem.BuiltInWidget(id, page, col, row, colSpan, rowSpan, wt))
                        }
                    }
                    "EXTERNAL" -> {
                        val wid = obj.optInt("widgetId", -1)
                        if (wid >= 0) {
                            result.add(HomeItem.ExternalWidget(id, page, col, row, colSpan, rowSpan, wid))
                        }
                    }
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }
}
