package org.homeswap.pixel.data

import android.content.Context
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

enum class LocalWidgetType(val label: String) {
    COUNTDOWN("Countdown"),
    WEATHER("Weather"),
    HABIT_COUNTER("Habit Counter"),
    NOTE_CARD("Note Card"),
    BATTERY_ALARM("Battery & Alarm"),
    WORLD_CLOCK("World Clock"),
}

enum class WidgetAccentToken(val label: String) {
    PRIMARY("Primary"),
    RED("Red"),
    BLUE("Blue"),
    GREEN("Green"),
    MONO("Mono"),
}

data class LocalWidgetSpec(
    val id: String = java.util.UUID.randomUUID().toString(),
    val type: LocalWidgetType = LocalWidgetType.NOTE_CARD,
    val title: String,
    val subtitle: String? = null,
    val targetDateIso: String? = null, // YYYY-MM-DD for COUNTDOWN
    val habitCount: Int = 0,            // for HABIT_COUNTER
    val habitGoal: Int? = null,         // for HABIT_COUNTER
    val accentToken: WidgetAccentToken = WidgetAccentToken.PRIMARY,
    val spanX: Int = 4,
    val spanY: Int = 2,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("type", type.name)
        put("title", title)
        if (subtitle != null) put("subtitle", subtitle)
        if (targetDateIso != null) put("targetDateIso", targetDateIso)
        put("habitCount", habitCount)
        if (habitGoal != null) put("habitGoal", habitGoal)
        put("accentToken", accentToken.name)
        put("spanX", spanX)
        put("spanY", spanY)
        put("createdAtEpochMs", createdAtEpochMs)
    }

    companion object {
        fun fromJson(obj: JSONObject): LocalWidgetSpec? {
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return null
            val title = obj.optString("title").takeIf { it.isNotBlank() } ?: "Widget"
            val type = runCatching {
                LocalWidgetType.valueOf(obj.optString("type"))
            }.getOrDefault(LocalWidgetType.NOTE_CARD)
            val accent = runCatching {
                WidgetAccentToken.valueOf(obj.optString("accentToken"))
            }.getOrDefault(WidgetAccentToken.PRIMARY)
            val subtitle = if (obj.has("subtitle") && !obj.isNull("subtitle")) {
                obj.optString("subtitle").takeIf { it.isNotBlank() }
            } else {
                null
            }
            val targetDateIso = if (obj.has("targetDateIso") && !obj.isNull("targetDateIso")) {
                obj.optString("targetDateIso").takeIf { it.isNotBlank() }
            } else {
                null
            }
            val habitGoal = if (obj.has("habitGoal") && !obj.isNull("habitGoal")) {
                obj.optInt("habitGoal", -1).takeIf { it > 0 }
            } else {
                null
            }
            return LocalWidgetSpec(
                id = id,
                type = type,
                title = title,
                subtitle = subtitle,
                targetDateIso = targetDateIso,
                habitCount = obj.optInt("habitCount", 0).coerceAtLeast(0),
                habitGoal = habitGoal,
                accentToken = accent,
                spanX = obj.optInt("spanX", 4).coerceIn(1, 9),
                spanY = obj.optInt("spanY", 2).coerceIn(1, 8),
                createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis()),
            )
        }
    }
}

class LocalWidgetStore(context: Context) {
    private val file = File(context.filesDir, "local_widgets.json")
    private val _specs = MutableStateFlow(loadFromDisk())
    val specs: StateFlow<Map<String, LocalWidgetSpec>> = _specs.asStateFlow()

    private fun loadFromDisk(): Map<String, LocalWidgetSpec> {
        if (!file.exists()) return emptyMap()
        return try {
            val arr = JSONArray(file.readText())
            buildMap {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val spec = LocalWidgetSpec.fromJson(obj) ?: continue
                    put(spec.id, spec)
                }
            }
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    private fun saveToDisk(map: Map<String, LocalWidgetSpec>) {
        try {
            val arr = JSONArray()
            map.values.forEach { arr.put(it.toJson()) }
            file.writeText(arr.toString())
        } catch (_: Throwable) {
            // Keep running safely if storage write fails
        }
    }

    fun upsert(spec: LocalWidgetSpec) {
        val next = _specs.value.toMutableMap()
        next[spec.id] = spec
        _specs.value = next
        saveToDisk(next)
    }

    fun remove(specId: String) {
        if (!_specs.value.containsKey(specId)) return
        val next = _specs.value.toMutableMap()
        next.remove(specId)
        _specs.value = next
        saveToDisk(next)
    }

    fun adjustHabitCount(specId: String, delta: Int) {
        val existing = _specs.value[specId] ?: return
        val goal = existing.habitGoal
        val nextCount = (existing.habitCount + delta).let { raw ->
            if (goal != null) raw.coerceIn(0, goal.coerceAtLeast(1) * 10) else raw.coerceAtLeast(0)
        }
        upsert(existing.copy(habitCount = nextCount))
    }

    fun resetHabitCount(specId: String) {
        val existing = _specs.value[specId] ?: return
        upsert(existing.copy(habitCount = 0))
    }
}
