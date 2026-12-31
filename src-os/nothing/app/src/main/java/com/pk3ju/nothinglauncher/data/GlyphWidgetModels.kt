package com.pk3ju.nothinglauncher.data

import android.graphics.Bitmap
import android.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class GlyphMode {
    STATIC,         // Single frame
    ANIMATION,      // Multi-frame loop (configurable FPS)
    IMAGE_TO_GLYPH, // Converted from user-selected gallery image
    TIME_BASED,     // Live HH:MM dot-matrix clock
    BATTERY_BASED,  // Live battery % bar/ring/number
    CUSTOM_PREBUILT // Built-in presets
}

data class GlyphFrame(
    val pixels: List<Int> // Length = width * height; brightness 0..255 (negative = Nothing Red accent)
)

data class GlyphDesign(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val width: Int = 17,
    val height: Int = 17,
    val maskCircular: Boolean = true,
    val mode: GlyphMode = GlyphMode.STATIC,
    val fps: Int = 6,
    val frames: List<GlyphFrame> = listOf(GlyphFrame(List(17 * 17) { 0 })),
    val accentRed: Boolean = false
)

object GlyphJson {
    fun encodeDesign(design: GlyphDesign): String = toJsonObject(design).toString(2)

    fun decodeDesign(raw: String): GlyphDesign? = runCatching {
        fromJsonObject(JSONObject(raw))
    }.getOrNull()

    fun encodeDesignList(list: List<GlyphDesign>): String {
        val arr = JSONArray()
        list.forEach { arr.put(toJsonObject(it)) }
        return arr.toString()
    }

    fun decodeDesignList(raw: String?): List<GlyphDesign>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val arr = JSONArray(raw)
            val out = mutableListOf<GlyphDesign>()
            for (i in 0 until arr.length()) {
                out.add(fromJsonObject(arr.getJSONObject(i)))
            }
            out.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun toJsonObject(d: GlyphDesign): JSONObject {
        val framesArr = JSONArray()
        d.frames.forEach { frame ->
            val pixArr = JSONArray()
            frame.pixels.forEach { pixArr.put(it) }
            framesArr.put(pixArr)
        }
        return JSONObject()
            .put("id", d.id)
            .put("name", d.name)
            .put("width", d.width)
            .put("height", d.height)
            .put("maskCircular", d.maskCircular)
            .put("mode", d.mode.name)
            .put("fps", d.fps.coerceIn(1, 15))
            .put("accentRed", d.accentRed)
            .put("frames", framesArr)
    }

    private fun fromJsonObject(obj: JSONObject): GlyphDesign {
        val w = obj.optInt("width", 17).coerceIn(9, 32)
        val h = obj.optInt("height", 17).coerceIn(9, 32)
        val expected = w * h
        val modeName = obj.optString("mode", GlyphMode.STATIC.name)
        val mode = GlyphMode.entries.firstOrNull { it.name == modeName } ?: GlyphMode.STATIC
        val framesArr = obj.optJSONArray("frames")
        val frames = mutableListOf<GlyphFrame>()
        if (framesArr != null) {
            for (i in 0 until framesArr.length()) {
                val pArr = framesArr.optJSONArray(i) ?: continue
                val pixels = MutableList(expected) { idx ->
                    if (idx < pArr.length()) pArr.optInt(idx, 0).coerceIn(-255, 255) else 0
                }
                frames.add(GlyphFrame(pixels))
            }
        }
        if (frames.isEmpty()) {
            frames.add(GlyphFrame(List(expected) { 0 }))
        }
        return GlyphDesign(
            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
            name = obj.optString("name", "Custom Glyph").ifBlank { "Custom Glyph" },
            width = w,
            height = h,
            maskCircular = obj.optBoolean("maskCircular", true),
            mode = mode,
            fps = obj.optInt("fps", 6).coerceIn(1, 15),
            frames = frames,
            accentRed = obj.optBoolean("accentRed", false)
        )
    }
}

object GlyphMatrixMath {
    fun isInsideMask(col: Int, row: Int, width: Int, height: Int, maskCircular: Boolean): Boolean {
        if (!maskCircular) return true
        val cx = (width - 1) / 2f
        val cy = (height - 1) / 2f
        val radius = minOf(cx, cy) + 0.35f
        return hypot(col - cx, row - cy) <= radius
    }

    fun resizeFrame(frame: GlyphFrame, oldW: Int, oldH: Int, newW: Int, newH: Int): GlyphFrame {
        if (oldW == newW && oldH == newH && frame.pixels.size == newW * newH) return frame
        val out = MutableList(newW * newH) { 0 }
        for (y in 0 until newH) {
            val srcY = ((y + 0.5f) / newH * oldH).toInt().coerceIn(0, (oldH - 1).coerceAtLeast(0))
            for (x in 0 until newW) {
                val srcX = ((x + 0.5f) / newW * oldW).toInt().coerceIn(0, (oldW - 1).coerceAtLeast(0))
                val idx = srcY * oldW + srcX
                out[y * newW + x] = frame.pixels.getOrElse(idx) { 0 }
            }
        }
        return GlyphFrame(out)
    }

    fun convertBitmapToGlyph(
        bitmap: Bitmap,
        width: Int,
        height: Int,
        maskCircular: Boolean,
        contrast: Float = 1.4f,
        invert: Boolean = false
    ): GlyphFrame {
        val scaled = Bitmap.createScaledBitmap(bitmap, width, height, true)
        val pixels = MutableList(width * height) { 0 }
        for (y in 0 until height) {
            for (x in 0 until width) {
                if (!isInsideMask(x, y, width, height, maskCircular)) {
                    pixels[y * width + x] = 0
                    continue
                }
                val c = scaled.getPixel(x, y)
                val a = Color.alpha(c)
                if (a < 40) {
                    pixels[y * width + x] = 0
                    continue
                }
                val lum = (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c))
                val adjusted = (((lum / 255f) - 0.5f) * contrast + 0.5f).coerceIn(0f, 1f)
                val finalVal = if (invert) 1f - adjusted else adjusted
                val bright = (finalVal * 255f).roundToInt().coerceIn(0, 255)
                pixels[y * width + x] = if (bright < 42) 0 else bright
            }
        }
        if (scaled !== bitmap) scaled.recycle()
        return GlyphFrame(pixels)
    }

    // 3x5 compact dot-matrix font for 17x17 & 25x25 live TIME_BASED and BATTERY_BASED rendering
    private val FONT_3X5: Map<Char, IntArray> = mapOf(
        '0' to intArrayOf(1,1,1, 1,0,1, 1,0,1, 1,0,1, 1,1,1),
        '1' to intArrayOf(0,1,0, 1,1,0, 0,1,0, 0,1,0, 1,1,1),
        '2' to intArrayOf(1,1,1, 0,0,1, 1,1,1, 1,0,0, 1,1,1),
        '3' to intArrayOf(1,1,1, 0,0,1, 1,1,1, 0,0,1, 1,1,1),
        '4' to intArrayOf(1,0,1, 1,0,1, 1,1,1, 0,0,1, 0,0,1),
        '5' to intArrayOf(1,1,1, 1,0,0, 1,1,1, 0,0,1, 1,1,1),
        '6' to intArrayOf(1,1,1, 1,0,0, 1,1,1, 1,0,1, 1,1,1),
        '7' to intArrayOf(1,1,1, 0,0,1, 0,0,1, 0,1,0, 0,1,0),
        '8' to intArrayOf(1,1,1, 1,0,1, 1,1,1, 1,0,1, 1,1,1),
        '9' to intArrayOf(1,1,1, 1,0,1, 1,1,1, 0,0,1, 1,1,1),
        '%' to intArrayOf(1,0,1, 0,0,1, 0,1,0, 1,0,0, 1,0,1),
        ':' to intArrayOf(0,0,0, 0,1,0, 0,0,0, 0,1,0, 0,0,0)
    )

    private fun drawChar3x5(
        out: MutableList<Int>,
        w: Int,
        h: Int,
        ch: Char,
        startX: Int,
        startY: Int,
        value: Int
    ) {
        val glyph = FONT_3X5[ch] ?: return
        for (gy in 0 until 5) {
            for (gx in 0 until 3) {
                if (glyph[gy * 3 + gx] == 1) {
                    val px = startX + gx
                    val py = startY + gy
                    if (px in 0 until w && py in 0 until h) {
                        out[py * w + px] = value
                    }
                }
            }
        }
    }

    fun renderTimeFrame(width: Int, height: Int, accentRed: Boolean, timeMillis: Long): GlyphFrame {
        val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
        val hh = "%02d".format(cal.get(Calendar.HOUR_OF_DAY))
        val mm = "%02d".format(cal.get(Calendar.MINUTE))
        val secEven = (cal.get(Calendar.SECOND) % 2) == 0
        val out = MutableList(width * height) { 0 }

        val topY = ((height - 11) / 2).coerceAtLeast(1)
        val botY = (topY + 6).coerceAtMost(height - 5)
        val leftX = ((width - 7) / 2).coerceAtLeast(1)

        val hrColor = if (accentRed) -255 else 255
        val minColor = if (accentRed) 235 else 220

        drawChar3x5(out, width, height, hh[0], leftX, topY, hrColor)
        drawChar3x5(out, width, height, hh[1], leftX + 4, topY, hrColor)
        drawChar3x5(out, width, height, mm[0], leftX, botY, minColor)
        drawChar3x5(out, width, height, mm[1], leftX + 4, botY, minColor)

        // Subtle red/white second dot at top-center
        val cx = width / 2
        if (secEven && cx in 0 until width && (topY - 2) >= 0) {
            out[(topY - 2) * width + cx] = -255
        }
        return GlyphFrame(out)
    }

    fun renderBatteryFrame(
        width: Int,
        height: Int,
        batteryPct: Int,
        isCharging: Boolean,
        accentRed: Boolean
    ): GlyphFrame {
        val out = MutableList(width * height) { 0 }
        val pct = batteryPct.coerceIn(0, 100)
        val cx = (width - 1) / 2f
        val cy = (height - 1) / 2f
        val outerR = minOf(cx, cy) - 0.2f
        val innerR = outerR - 1.35f

        val ringPts = mutableListOf<Pair<Int, Double>>()
        for (y in 0 until height) {
            for (x in 0 until width) {
                val dist = hypot(x - cx, y - cy)
                if (dist in innerR..outerR) {
                    var angle = Math.toDegrees(kotlin.math.atan2((y - cy).toDouble(), (x - cx).toDouble())) + 90.0
                    if (angle < 0) angle += 360.0
                    ringPts.add((y * width + x) to angle)
                }
            }
        }
        val fillDeg = (pct / 100.0) * 360.0
        val ringVal = if (pct <= 20 || accentRed) -255 else 255
        ringPts.forEach { (idx, deg) ->
            out[idx] = if (deg <= fillDeg) ringVal else 55
        }

        val text = if (pct >= 100) "100" else "$pct"
        val totalW = text.length * 4 - 1
        val startX = ((width - totalW) / 2).coerceAtLeast(1)
        val startY = ((height - 5) / 2).coerceAtLeast(1)
        val txtColor = if (isCharging) -255 else 255
        text.forEachIndexed { idx, ch ->
            drawChar3x5(out, width, height, ch, startX + idx * 4, startY, txtColor)
        }
        return GlyphFrame(out)
    }
}

object GlyphPresets {
    fun builtInDesigns(): List<GlyphDesign> = listOf(
        timeClockPreset(),
        spinBottlePreset(),
        batteryRingPreset(),
        stopwatchPreset(),
        ringPulsePreset(),
        heartPreset(),
        smilePreset()
    )

    fun heartPreset(): GlyphDesign {
        val w = 17
        val h = 17
        val pixels = MutableList(w * h) { 0 }
        val rows = listOf(
            ".................",
            ".................",
            ".................",
            "....###...###....",
            "...#####.#####...",
            "..#############..",
            "..#############..",
            "..#############..",
            "...###########...",
            "....#########....",
            ".....#######.....",
            "......#####......",
            ".......###.......",
            "........#........",
            ".................",
            ".................",
            "................."
        )
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (rows[y][x] == '#') pixels[y * w + x] = -255
            }
        }
        return GlyphDesign(
            id = "preset_heart",
            name = "Red Heart",
            width = w,
            height = h,
            maskCircular = true,
            mode = GlyphMode.CUSTOM_PREBUILT,
            fps = 6,
            frames = listOf(GlyphFrame(pixels)),
            accentRed = true
        )
    }

    fun ringPulsePreset(): GlyphDesign {
        val w = 17
        val h = 17
        val cx = 8f
        val cy = 8f
        val radii = listOf(2.2f, 4.2f, 6.2f, 7.6f)
        val frames = radii.mapIndexed { idx, r ->
            val pix = MutableList(w * h) { 0 }
            for (y in 0 until h) {
                for (x in 0 until w) {
                    val d = hypot(x - cx, y - cy)
                    if (kotlin.math.abs(d - r) <= 0.85f) {
                        pix[y * w + x] = if (idx == 3) -255 else 255
                    }
                }
            }
            GlyphFrame(pix)
        }
        return GlyphDesign(
            id = "preset_pulse",
            name = "Glyph Pulse",
            width = w,
            height = h,
            maskCircular = true,
            mode = GlyphMode.ANIMATION,
            fps = 5,
            frames = frames,
            accentRed = false
        )
    }

    fun timeClockPreset(): GlyphDesign = GlyphDesign(
        id = "preset_time",
        name = "Dot Clock",
        width = 17,
        height = 17,
        maskCircular = true,
        mode = GlyphMode.TIME_BASED,
        fps = 2,
        frames = listOf(GlyphMatrixMath.renderTimeFrame(17, 17, accentRed = false, System.currentTimeMillis())),
        accentRed = false
    )

    fun batteryRingPreset(): GlyphDesign = GlyphDesign(
        id = "preset_battery",
        name = "Battery Ring",
        width = 17,
        height = 17,
        maskCircular = true,
        mode = GlyphMode.BATTERY_BASED,
        fps = 1,
        frames = listOf(GlyphMatrixMath.renderBatteryFrame(17, 17, 85, isCharging = false, accentRed = false)),
        accentRed = false
    )

    fun smilePreset(): GlyphDesign {
        val w = 17
        val h = 17
        val pixels = MutableList(w * h) { 0 }
        val rows = listOf(
            ".................",
            ".................",
            ".................",
            ".................",
            ".....##...##.....",
            ".....##...##.....",
            ".....##...##.....",
            ".................",
            ".................",
            "....#.......#....",
            "....##.....##....",
            ".....#######.....",
            "......#####......",
            ".................",
            ".................",
            ".................",
            "................."
        )
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (rows[y][x] == '#') pixels[y * w + x] = 255
            }
        }
        return GlyphDesign(
            id = "preset_smile",
            name = "Nothing Smile",
            width = w,
            height = h,
            maskCircular = true,
            mode = GlyphMode.CUSTOM_PREBUILT,
            fps = 6,
            frames = listOf(GlyphFrame(pixels)),
            accentRed = false
        )
    }

    fun spinBottlePreset(): GlyphDesign {
        val w = 17
        val h = 17
        val pixels = MutableList(w * h) { 0 }
        val rows = listOf(
            ".................",
            ".......###.......",
            ".......###.......",
            ".......#.#.......",
            ".......###.......",
            "......#...#......",
            ".....#.....#.....",
            ".....#######.....",
            ".....#.#.#.#.....",
            ".....#######.....",
            ".....#.#.#.#.....",
            ".....#######.....",
            ".....#.....#.....",
            ".....#######.....",
            ".................",
            ".................",
            "................."
        )
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (rows[y][x] == '#') pixels[y * w + x] = 255
            }
        }
        return GlyphDesign(
            id = "preset_bottle",
            name = "Spin Bottle",
            width = w,
            height = h,
            maskCircular = true,
            mode = GlyphMode.CUSTOM_PREBUILT,
            fps = 6,
            frames = listOf(GlyphFrame(pixels)),
            accentRed = false
        )
    }

    fun stopwatchPreset(): GlyphDesign {
        val w = 17
        val h = 17
        val frames = listOf(0, 1, 2, 3, 4, 5).map { step ->
            val pix = MutableList(w * h) { 0 }
            val rows = listOf(
                ".....###.###.....",
                ".....#.#.#.#.....",
                ".....###.###.....",
                ".................",
                ".....###.###.....",
                ".....#.#.#.#.....",
                ".....###.###.....",
                ".................",
                ".....###.###.....",
                ".......#.#.#.....",
                ".....###.###....."
            )
            for (y in rows.indices) {
                for (x in 0 until w) {
                    if (rows[y][x] == '#') pix[(y + 3) * w + x] = 255
                }
            }
            // Animated second sweep dot around perimeter
            val angle = step * (Math.PI / 3.0) - Math.PI / 2.0
            val dx = (8 + kotlin.math.cos(angle) * 7.2).roundToInt().coerceIn(0, w - 1)
            val dy = (8 + kotlin.math.sin(angle) * 7.2).roundToInt().coerceIn(0, h - 1)
            pix[dy * w + dx] = -255
            GlyphFrame(pix)
        }
        return GlyphDesign(
            id = "preset_stopwatch",
            name = "Glyph Timer",
            width = w,
            height = h,
            maskCircular = true,
            mode = GlyphMode.ANIMATION,
            fps = 2,
            frames = frames,
            accentRed = false
        )
    }
}

enum class GlyphProgramOp(val label: String) {
    PULSE_OUT("Pulse Out"),
    SCAN_DOWN("Scan Down"),
    BLINK_CENTER("Blink Core"),
    PROGRESS_BAR("Fill Bar"),
    SPIN_DOT("Orbit Dot"),
    RED_HEART("Heart"),
    PAUSE_OFF("Pause Off")
}

data class GlyphProgramStep(
    val id: String = UUID.randomUUID().toString(),
    val op: GlyphProgramOp,
    val accentRed: Boolean = false
)

object GlyphProgrammer {
    fun compile(
        steps: List<GlyphProgramStep>,
        width: Int = 17,
        height: Int = 17,
        maskCircular: Boolean = true
    ): List<GlyphFrame> {
        val out = mutableListOf<GlyphFrame>()
        val cx = (width - 1) / 2f
        val cy = (height - 1) / 2f
        val maxR = minOf(cx, cy)

        steps.forEach { step ->
            val v = if (step.accentRed) -255 else 255
            when (step.op) {
                GlyphProgramOp.PULSE_OUT -> {
                    for (k in 1..4) {
                        val r = maxR * (k / 4f)
                        val pix = MutableList(width * height) { 0 }
                        for (y in 0 until height) {
                            for (x in 0 until width) {
                                if (!GlyphMatrixMath.isInsideMask(x, y, width, height, maskCircular)) continue
                                if (kotlin.math.abs(hypot(x - cx, y - cy) - r) <= 0.9f) pix[y * width + x] = v
                            }
                        }
                        out.add(GlyphFrame(pix))
                    }
                }
                GlyphProgramOp.SCAN_DOWN -> {
                    val stepY = (height / 5).coerceAtLeast(1)
                    var yLine = 1
                    while (yLine < height - 1) {
                        val pix = MutableList(width * height) { 0 }
                        for (x in 0 until width) {
                            if (GlyphMatrixMath.isInsideMask(x, yLine, width, height, maskCircular)) {
                                pix[yLine * width + x] = v
                            }
                        }
                        out.add(GlyphFrame(pix))
                        yLine += stepY
                    }
                }
                GlyphProgramOp.BLINK_CENTER -> {
                    val on = MutableList(width * height) { 0 }
                    for (dy in -2..2) {
                        for (dx in -2..2) {
                            val px = cx.roundToInt() + dx
                            val py = cy.roundToInt() + dy
                            if (px in 0 until width && py in 0 until height) on[py * width + px] = v
                        }
                    }
                    out.add(GlyphFrame(on))
                    out.add(GlyphFrame(List(width * height) { 0 }))
                }
                GlyphProgramOp.PROGRESS_BAR -> {
                    val midX = cx.roundToInt()
                    for (k in 1..4) {
                        val pix = MutableList(width * height) { 0 }
                        val fillTop = height - 2 - ((height - 4) * k / 4)
                        for (y in fillTop until height - 1) {
                            for (dx in -1..1) {
                                val px = (midX + dx).coerceIn(0, width - 1)
                                if (GlyphMatrixMath.isInsideMask(px, y, width, height, maskCircular)) {
                                    pix[y * width + px] = v
                                }
                            }
                        }
                        out.add(GlyphFrame(pix))
                    }
                }
                GlyphProgramOp.SPIN_DOT -> {
                    for (k in 0 until 8) {
                        val pix = MutableList(width * height) { 0 }
                        val a = k * (Math.PI / 4.0) - Math.PI / 2.0
                        val px = (cx + kotlin.math.cos(a) * (maxR - 0.8f)).roundToInt().coerceIn(0, width - 1)
                        val py = (cy + kotlin.math.sin(a) * (maxR - 0.8f)).roundToInt().coerceIn(0, height - 1)
                        pix[py * width + px] = v
                        out.add(GlyphFrame(pix))
                    }
                }
                GlyphProgramOp.RED_HEART -> {
                    val heart = GlyphPresets.heartPreset().frames.first()
                    out.add(GlyphMatrixMath.resizeFrame(heart, 17, 17, width, height))
                }
                GlyphProgramOp.PAUSE_OFF -> {
                    out.add(GlyphFrame(List(width * height) { 0 }))
                }
            }
        }
        return out.ifEmpty { listOf(GlyphFrame(List(width * height) { 0 })) }
    }
}
