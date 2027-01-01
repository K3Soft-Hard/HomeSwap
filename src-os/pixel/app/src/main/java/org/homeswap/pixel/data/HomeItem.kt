package org.homeswap.pixel.data

import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

sealed interface HomeItem {
    val id: String
    val page: Int
    val col: Int
    val row: Int
    val colSpan: Int
    val rowSpan: Int

    fun withPosition(page: Int, col: Int, row: Int): HomeItem
    fun withSpan(colSpan: Int, rowSpan: Int): HomeItem
}

data class AppHomeItem(
    override val id: String,
    val appKey: String,
    override val page: Int,
    override val col: Int,
    override val row: Int,
    override val colSpan: Int = 1,
    override val rowSpan: Int = 1,
) : HomeItem {
    override fun withPosition(page: Int, col: Int, row: Int) = copy(page = page, col = col, row = row)
    override fun withSpan(colSpan: Int, rowSpan: Int) = copy(colSpan = 1, rowSpan = 1)
}

data class FolderHomeItem(
    override val id: String,
    val title: String,
    val appKeys: List<String>,
    override val page: Int,
    override val col: Int,
    override val row: Int,
    override val colSpan: Int = 1,
    override val rowSpan: Int = 1,
) : HomeItem {
    override fun withPosition(page: Int, col: Int, row: Int) = copy(page = page, col = col, row = row)
    override fun withSpan(colSpan: Int, rowSpan: Int) = copy(colSpan = colSpan, rowSpan = rowSpan)
}

data class BuiltInWidgetHomeItem(
    override val id: String,
    val widgetId: String,
    override val page: Int,
    override val col: Int,
    override val row: Int,
    override val colSpan: Int = 2,
    override val rowSpan: Int = 1,
) : HomeItem {
    override fun withPosition(page: Int, col: Int, row: Int) = copy(page = page, col = col, row = row)
    override fun withSpan(colSpan: Int, rowSpan: Int) = copy(colSpan = colSpan, rowSpan = rowSpan)
}

data class AppWidgetHomeItem(
    override val id: String,
    val appWidgetId: Int,
    val providerLabel: String,
    val packageName: String,
    override val page: Int,
    override val col: Int,
    override val row: Int,
    override val colSpan: Int = 2,
    override val rowSpan: Int = 2,
) : HomeItem {
    override fun withPosition(page: Int, col: Int, row: Int) = copy(page = page, col = col, row = row)
    override fun withSpan(colSpan: Int, rowSpan: Int) = copy(colSpan = colSpan, rowSpan = rowSpan)
}

data class LocalWidgetHomeItem(
    override val id: String,
    val specId: String,
    override val page: Int,
    override val col: Int,
    override val row: Int,
    override val colSpan: Int = 4,
    override val rowSpan: Int = 2,
) : HomeItem {
    override fun withPosition(page: Int, col: Int, row: Int) = copy(page = page, col = col, row = row)
    override fun withSpan(colSpan: Int, rowSpan: Int) = copy(colSpan = colSpan, rowSpan = rowSpan)
}

object HomeGridLogic {
    const val DEFAULT_ROWS = 5

    fun overlaps(
        colA: Int,
        rowA: Int,
        wA: Int,
        hA: Int,
        colB: Int,
        rowB: Int,
        wB: Int,
        hB: Int,
    ): Boolean {
        return colA < colB + wB &&
            colA + wA > colB &&
            rowA < rowB + hB &&
            rowA + hA > rowB
    }

    fun canPlace(
        items: List<HomeItem>,
        page: Int,
        col: Int,
        row: Int,
        colSpan: Int,
        rowSpan: Int,
        cols: Int,
        rows: Int = DEFAULT_ROWS,
        ignoreId: String? = null,
    ): Boolean {
        if (col < 0 || row < 0 || colSpan < 1 || rowSpan < 1) return false
        if (col + colSpan > cols || row + rowSpan > rows) return false
        return items.none { other ->
            other.id != ignoreId &&
                other.page == page &&
                overlaps(col, row, colSpan, rowSpan, other.col, other.row, other.colSpan, other.rowSpan)
        }
    }

    fun findFirstFreeSlot(
        items: List<HomeItem>,
        colSpan: Int,
        rowSpan: Int,
        cols: Int,
        rows: Int = DEFAULT_ROWS,
        startPage: Int = 0,
    ): Triple<Int, Int, Int> {
        val clampedColSpan = colSpan.coerceIn(1, cols)
        val clampedRowSpan = rowSpan.coerceIn(1, rows)
        val maxPage = (items.maxOfOrNull { it.page } ?: 0).coerceAtLeast(startPage) + 1
        for (p in startPage..maxPage) {
            for (r in 0..(rows - clampedRowSpan)) {
                for (c in 0..(cols - clampedColSpan)) {
                    if (canPlace(items, p, c, r, clampedColSpan, clampedRowSpan, cols, rows)) {
                        return Triple(p, c, r)
                    }
                }
            }
        }
        return Triple(maxPage, 0, 0)
    }

    /**
     * Commits [updatedItem] into [items], pushing any overlapping items on the target page
     * to the nearest free (col, row) cells using `abs(r - origRow) * 4 + abs(c - origCol)`.
     */
    fun placeWithCollisionPush(
        items: List<HomeItem>,
        updatedItem: HomeItem,
        cols: Int,
        rows: Int = DEFAULT_ROWS,
    ): List<HomeItem> {
        val result = items.filterNot { it.id == updatedItem.id }.toMutableList()
        val overlapping = result.filter {
            it.page == updatedItem.page &&
                overlaps(
                    updatedItem.col,
                    updatedItem.row,
                    updatedItem.colSpan,
                    updatedItem.rowSpan,
                    it.col,
                    it.row,
                    it.colSpan,
                    it.rowSpan,
                )
        }
        result.removeAll(overlapping)
        result.add(updatedItem)

        overlapping.forEach { displaced ->
            val candidates = buildList {
                for (r in 0..(rows - displaced.rowSpan).coerceAtLeast(0)) {
                    for (c in 0..(cols - displaced.colSpan).coerceAtLeast(0)) {
                        if (canPlace(result, displaced.page, c, r, displaced.colSpan, displaced.rowSpan, cols, rows)) {
                            val dist = abs(r - displaced.row) * 4 + abs(c - displaced.col)
                            add(Triple(dist, c, r))
                        }
                    }
                }
            }.minByOrNull { it.first }

            if (candidates != null) {
                result.add(displaced.withPosition(displaced.page, candidates.second, candidates.third))
            } else {
                val (p, c, r) = findFirstFreeSlot(result, displaced.colSpan, displaced.rowSpan, cols, rows, startPage = displaced.page + 1)
                result.add(displaced.withPosition(p, c, r))
            }
        }
        return result
    }

    fun encodeItems(items: List<HomeItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
                .put("id", item.id)
                .put("page", item.page)
                .put("col", item.col)
                .put("row", item.row)
                .put("colSpan", item.colSpan)
                .put("rowSpan", item.rowSpan)
            when (item) {
                is AppHomeItem -> obj.put("type", "app").put("appKey", item.appKey)
                is FolderHomeItem -> obj.put("type", "folder")
                    .put("title", item.title)
                    .put("appKeys", JSONArray(item.appKeys))
                is BuiltInWidgetHomeItem -> obj.put("type", "builtin_widget").put("widgetId", item.widgetId)
                is LocalWidgetHomeItem -> obj.put("type", "local_widget").put("specId", item.specId)
                is AppWidgetHomeItem -> obj.put("type", "app_widget")
                    .put("appWidgetId", item.appWidgetId)
                    .put("providerLabel", item.providerLabel)
                    .put("packageName", item.packageName)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeItems(raw: String?): List<HomeItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val page = obj.optInt("page", 0).coerceAtLeast(0)
                    val col = obj.optInt("col", 0).coerceAtLeast(0)
                    val row = obj.optInt("row", 0).coerceAtLeast(0)
                    val colSpan = obj.optInt("colSpan", 1).coerceAtLeast(1)
                    val rowSpan = obj.optInt("rowSpan", 1).coerceAtLeast(1)
                    when (obj.optString("type")) {
                        "app" -> {
                            val key = obj.optString("appKey")
                            if (key.isNotBlank()) add(AppHomeItem(id, key, page, col, row, 1, 1))
                        }
                        "folder" -> {
                            val keysArr = obj.optJSONArray("appKeys")
                            val keys = buildList {
                                if (keysArr != null) {
                                    for (j in 0 until keysArr.length()) {
                                        val k = keysArr.optString(j)
                                        if (k.isNotBlank()) add(k)
                                    }
                                }
                            }
                            if (keys.isNotEmpty()) {
                                add(FolderHomeItem(id, obj.optString("title", "Folder"), keys, page, col, row, colSpan, rowSpan))
                            }
                        }
                        "builtin_widget" -> {
                            val widgetId = obj.optString("widgetId")
                            if (widgetId.isNotBlank()) add(BuiltInWidgetHomeItem(id, widgetId, page, col, row, colSpan, rowSpan))
                        }
                        "local_widget" -> {
                            val specId = obj.optString("specId")
                            if (specId.isNotBlank()) add(LocalWidgetHomeItem(id, specId, page, col, row, colSpan, rowSpan))
                        }
                        "app_widget" -> {
                            val appWidgetId = obj.optInt("appWidgetId", -1)
                            if (appWidgetId >= 0) {
                                add(
                                    AppWidgetHomeItem(
                                        id = id,
                                        appWidgetId = appWidgetId,
                                        providerLabel = obj.optString("providerLabel", "Widget"),
                                        packageName = obj.optString("packageName", ""),
                                        page = page,
                                        col = col,
                                        row = row,
                                        colSpan = colSpan,
                                        rowSpan = rowSpan,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
