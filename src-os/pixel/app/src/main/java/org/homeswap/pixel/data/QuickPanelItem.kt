package org.homeswap.pixel.data

import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

enum class QuickPanelCategory(val label: String) {
    CONNECTIVITY("Connectivity"),
    DISPLAY("Display"),
    PRIVACY("Privacy & Security"),
    ACCESSIBILITY("Accessibility"),
    UTILITIES("Utilities & Device Controls"),
}

enum class QuickPanelType(
    val key: String,
    val label: String,
    val category: QuickPanelCategory,
    val defaultW: Int,
    val defaultH: Int,
) {
    // 1. Connectivity
    WIFI("wifi", "Internet", QuickPanelCategory.CONNECTIVITY, 2, 1),
    BLUETOOTH("bluetooth", "Bluetooth", QuickPanelCategory.CONNECTIVITY, 2, 1),
    AIRPLANE("airplane", "Airplane mode", QuickPanelCategory.CONNECTIVITY, 1, 1),
    HOTSPOT("hotspot", "Hotspot", QuickPanelCategory.CONNECTIVITY, 1, 1),
    DATA_SAVER("data_saver", "Data Saver", QuickPanelCategory.CONNECTIVITY, 1, 1),
    NFC("nfc", "NFC", QuickPanelCategory.CONNECTIVITY, 1, 1),
    VPN("vpn", "VPN", QuickPanelCategory.CONNECTIVITY, 1, 1),
    CAST("cast", "Screen Cast", QuickPanelCategory.CONNECTIVITY, 1, 1),

    // 2. Display
    DISPLAY("display", "Display", QuickPanelCategory.DISPLAY, 1, 1),
    DARK_THEME("dark_theme", "Dark theme", QuickPanelCategory.DISPLAY, 1, 1),
    NIGHT_LIGHT("night_light", "Night Light", QuickPanelCategory.DISPLAY, 1, 1),

    // 3. Privacy & Security
    LOCATION("location", "Location", QuickPanelCategory.PRIVACY, 1, 1),
    PRIVACY("privacy", "Security & privacy", QuickPanelCategory.PRIVACY, 2, 1),

    // 4. Accessibility
    ACCESSIBILITY("accessibility", "Accessibility", QuickPanelCategory.ACCESSIBILITY, 2, 1),
    CAPTION("caption", "Live Caption", QuickPanelCategory.ACCESSIBILITY, 1, 1),

    // 5. Utilities & Device Controls
    VOLUME("volume", "Media Volume", QuickPanelCategory.UTILITIES, 4, 1),
    FLASHLIGHT("flashlight", "Flashlight", QuickPanelCategory.UTILITIES, 1, 1),
    SOUND("sound", "Modes & DND", QuickPanelCategory.UTILITIES, 1, 1),
    BATTERY_SAVER("battery_saver", "Battery Saver", QuickPanelCategory.UTILITIES, 1, 1),
    ALARM("alarm", "Alarm", QuickPanelCategory.UTILITIES, 1, 1),
    STORAGE("storage", "Storage", QuickPanelCategory.UTILITIES, 1, 1),
    PHONE_SETTINGS("phone_settings", "Settings", QuickPanelCategory.UTILITIES, 1, 1),
    HOMESWAP("homeswap", "HomeSwap", QuickPanelCategory.UTILITIES, 2, 1),
    ;

    companion object {
        fun fromKey(key: String?): QuickPanelType? = when (key) {
            "launcher_settings" -> HOMESWAP
            else -> entries.firstOrNull { it.key == key }
        }
    }
}

data class QuickPanelItem(
    val id: String,
    val type: QuickPanelType,
    val col: Int,
    val row: Int,
    val colSpan: Int,
    val rowSpan: Int,
)

object QuickPanelGridLogic {
    const val COLS = 4
    const val ROWS = 6

    val DEFAULT_ITEMS: List<QuickPanelItem> = listOf(
        QuickPanelItem("qp_wifi", QuickPanelType.WIFI, col = 0, row = 0, colSpan = 2, rowSpan = 1),
        QuickPanelItem("qp_bt", QuickPanelType.BLUETOOTH, col = 2, row = 0, colSpan = 2, rowSpan = 1),
        QuickPanelItem("qp_vol", QuickPanelType.VOLUME, col = 0, row = 1, colSpan = 4, rowSpan = 1),
        QuickPanelItem("qp_torch", QuickPanelType.FLASHLIGHT, col = 0, row = 2, colSpan = 1, rowSpan = 1),
        QuickPanelItem("qp_sound", QuickPanelType.SOUND, col = 1, row = 2, colSpan = 1, rowSpan = 1),
        QuickPanelItem("qp_battery", QuickPanelType.BATTERY_SAVER, col = 2, row = 2, colSpan = 1, rowSpan = 1),
        QuickPanelItem("qp_settings", QuickPanelType.PHONE_SETTINGS, col = 3, row = 2, colSpan = 1, rowSpan = 1),
        QuickPanelItem("qp_homeswap", QuickPanelType.HOMESWAP, col = 0, row = 3, colSpan = 2, rowSpan = 1),
    )

    fun overlaps(
        colA: Int,
        rowA: Int,
        wA: Int,
        hA: Int,
        colB: Int,
        rowB: Int,
        wB: Int,
        hB: Int,
    ): Boolean = colA < colB + wB && colA + wA > colB && rowA < rowB + hB && rowA + hA > rowB

    fun canPlace(
        items: List<QuickPanelItem>,
        col: Int,
        row: Int,
        colSpan: Int,
        rowSpan: Int,
        ignoreId: String? = null,
    ): Boolean {
        if (col < 0 || row < 0 || colSpan < 1 || rowSpan < 1) return false
        if (col + colSpan > COLS || row + rowSpan > ROWS) return false
        return items.none {
            it.id != ignoreId && overlaps(col, row, colSpan, rowSpan, it.col, it.row, it.colSpan, it.rowSpan)
        }
    }

    fun findFirstFreeSlot(items: List<QuickPanelItem>, colSpan: Int, rowSpan: Int): Pair<Int, Int>? {
        for (r in 0..(ROWS - rowSpan).coerceAtLeast(0)) {
            for (c in 0..(COLS - colSpan).coerceAtLeast(0)) {
                if (canPlace(items, c, r, colSpan, rowSpan)) return c to r
            }
        }
        return null
    }

    fun placeWithCollisionPush(
        items: List<QuickPanelItem>,
        updated: QuickPanelItem,
    ): List<QuickPanelItem> {
        val result = items.filterNot { it.id == updated.id }.toMutableList()
        val overlapping = result.filter {
            overlaps(updated.col, updated.row, updated.colSpan, updated.rowSpan, it.col, it.row, it.colSpan, it.rowSpan)
        }
        result.removeAll(overlapping)
        result.add(updated)

        overlapping.forEach { displaced ->
            val best = buildList {
                for (r in 0..(ROWS - displaced.rowSpan).coerceAtLeast(0)) {
                    for (c in 0..(COLS - displaced.colSpan).coerceAtLeast(0)) {
                        if (canPlace(result, c, r, displaced.colSpan, displaced.rowSpan)) {
                            val dist = abs(r - displaced.row) * 4 + abs(c - displaced.col)
                            add(Triple(dist, c, r))
                        }
                    }
                }
            }.minByOrNull { it.first }
            if (best != null) {
                result.add(displaced.copy(col = best.second, row = best.third))
            } else {
                return items
            }
        }
        return result
    }

    fun encode(items: List<QuickPanelItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("type", item.type.key)
                    .put("col", item.col)
                    .put("row", item.row)
                    .put("colSpan", item.colSpan)
                    .put("rowSpan", item.rowSpan),
            )
        }
        return arr.toString()
    }

    fun decode(raw: String?): List<QuickPanelItem> {
        if (raw.isNullOrBlank()) return DEFAULT_ITEMS
        return try {
            val arr = JSONArray(raw)
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val type = QuickPanelType.fromKey(obj.optString("type")) ?: continue
                    val col = obj.optInt("col", 0).coerceIn(0, COLS - 1)
                    val row = obj.optInt("row", 0).coerceIn(0, ROWS - 1)
                    val colSpan = obj.optInt("colSpan", type.defaultW).coerceIn(1, COLS)
                    val rowSpan = obj.optInt("rowSpan", type.defaultH).coerceIn(1, 2)
                    add(QuickPanelItem(id, type, col, row, colSpan, rowSpan))
                }
            }
            list.ifEmpty { DEFAULT_ITEMS }
        } catch (_: Throwable) {
            DEFAULT_ITEMS
        }
    }
}
