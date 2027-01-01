package org.homeswap.pixel.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import android.content.pm.ShortcutInfo
import android.graphics.PorterDuff
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build

data class AppEntry(
    val key: String,
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: ImageBitmap?,
    val monochromeIcon: ImageBitmap? = null,
    val isBuiltInSettings: Boolean = false,
    val isBuiltInWeather: Boolean = false,
    val isBuiltInSongSearch: Boolean = false,
) {
    val isBuiltIn: Boolean get() = isBuiltInSettings || isBuiltInWeather || isBuiltInSongSearch
}

class AppRepository(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private var receiverRegistered = false

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshApps()
        }
    }

    fun start() {
        if (!receiverRegistered) {
            try {
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_PACKAGE_ADDED)
                    addAction(Intent.ACTION_PACKAGE_REMOVED)
                    addAction(Intent.ACTION_PACKAGE_CHANGED)
                    addAction(Intent.ACTION_PACKAGE_REPLACED)
                    addDataScheme("package")
                }
                ContextCompat.registerReceiver(
                    appContext,
                    packageReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED,
                )
                receiverRegistered = true
            } catch (_: Throwable) {
            }
        }
        refreshApps()
    }

    fun stop() {
        if (receiverRegistered) {
            try {
                appContext.unregisterReceiver(packageReceiver)
            } catch (_: Throwable) {
            }
            receiverRegistered = false
        }
    }

    fun refreshApps() {
        scope.launch {
            val loaded = loadInstalledApps()
            _apps.value = loaded
            _isLoaded.value = true
        }
    }

    private suspend fun loadInstalledApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val result = mutableListOf<AppEntry>()
        val seen = mutableSetOf<String>()
        val selfPkg = appContext.packageName

        try {
            val launcherApps = appContext.getSystemService(LauncherApps::class.java)
            val activities = launcherApps?.getActivityList(null, Process.myUserHandle()).orEmpty()
            for (info in activities) {
                val cn = info.componentName ?: continue
                if (cn.packageName == selfPkg) continue
                val key = "${cn.packageName}/${cn.className}"
                if (!seen.add(key)) continue
                val label = try {
                    info.label?.toString()?.trim().orEmpty().ifBlank { cn.packageName }
                } catch (_: Throwable) {
                    cn.packageName
                }
                val drawable = try {
                    info.getBadgedIcon(0)
                } catch (_: Throwable) {
                    null
                }
                val icon = drawable?.let(::decodeIconSafely)
                val mono = drawable?.let(::decodeMonochromeSafely) ?: icon
                result.add(
                    AppEntry(
                        key = key,
                        label = label,
                        packageName = cn.packageName,
                        activityName = cn.className,
                        icon = icon,
                        monochromeIcon = mono,
                    ),
                )
            }
        } catch (_: Throwable) {
            // Fallback to PackageManager if LauncherApps fails on any OEM device
            try {
                val pm = appContext.packageManager
                val queryIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                val resolved = pm.queryIntentActivities(queryIntent, 0)
                for (ri in resolved) {
                    val ai = ri.activityInfo ?: continue
                    if (ai.packageName == selfPkg) continue
                    val key = "${ai.packageName}/${ai.name}"
                    if (!seen.add(key)) continue
                    val label = try {
                        ri.loadLabel(pm).toString().trim().ifBlank { ai.packageName }
                    } catch (_: Throwable) {
                        ai.packageName
                    }
                    val drawable = try {
                        ri.loadIcon(pm)
                    } catch (_: Throwable) {
                        null
                    }
                    val icon = drawable?.let(::decodeIconSafely)
                    val mono = drawable?.let(::decodeMonochromeSafely) ?: icon
                    result.add(
                        AppEntry(
                            key = key,
                            label = label,
                            packageName = ai.packageName,
                            activityName = ai.name,
                            icon = icon,
                            monochromeIcon = mono,
                        ),
                    )
                }
            } catch (_: Throwable) {
            }
        }

        // Built-in Pixel Home internal screens (never separate Android apps)
        result.add(
            AppEntry(
                key = BUILTIN_SETTINGS_KEY,
                label = "Pixel Home Settings",
                packageName = selfPkg,
                activityName = "PixelSettingsHub",
                icon = null,
                isBuiltInSettings = true,
            ),
        )
        result.add(
            AppEntry(
                key = BUILTIN_WEATHER_KEY,
                label = "Weather",
                packageName = selfPkg,
                activityName = "PixelWeatherScreen",
                icon = null,
                isBuiltInWeather = true,
            ),
        )
        result.add(
            AppEntry(
                key = BUILTIN_SONG_SEARCH_KEY,
                label = "Song Search",
                packageName = selfPkg,
                activityName = "GoogleSongSearch",
                icon = null,
                isBuiltInSongSearch = true,
            ),
        )

        result.sortedBy { it.label.lowercase() }
    }

    private fun decodeMonochromeSafely(drawable: Drawable): ImageBitmap? {
        return try {
            val sizePx = 128
            val extra = (sizePx * 0.25f).toInt() // exact 1.5x AOSP AdaptiveIconDrawable viewport scale (108/72)

            if (drawable is AdaptiveIconDrawable) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val mono = drawable.monochrome
                    if (mono != null) {
                        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        val copy = mono.mutate()
                        copy.setTint(0xFFFFFFFF.toInt())
                        copy.setTintMode(PorterDuff.Mode.SRC_IN)
                        copy.setBounds(-extra, -extra, sizePx + extra, sizePx + extra)
                        copy.draw(canvas)
                        return bitmap.asImageBitmap()
                    }
                }
                val fg = drawable.foreground
                val bg = drawable.background
                val temp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(temp)
                if (fg != null) {
                    val copy = fg.mutate()
                    copy.setBounds(-extra, -extra, sizePx + extra, sizePx + extra)
                    copy.draw(canvas)
                    val fgRatio = measureTransparentRatio(temp)
                    if (fgRatio >= 0.15f) {
                        return toCleanWhiteSilhouette(temp, isTransparentCutout = true).asImageBitmap()
                    }
                }
                // Full-bleed foreground (or missing): composite full adaptive icon and extract foreground shape vs background
                temp.eraseColor(0)
                bg?.mutate()?.let {
                    it.setBounds(-extra, -extra, sizePx + extra, sizePx + extra)
                    it.draw(canvas)
                }
                fg?.mutate()?.let {
                    it.setBounds(-extra, -extra, sizePx + extra, sizePx + extra)
                    it.draw(canvas)
                }
                return toCleanWhiteSilhouette(temp, isTransparentCutout = false).asImageBitmap()
            }

            // Legacy non-adaptive icon fallback
            val inset = (sizePx * 0.12f).toInt()
            val temp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(temp)
            drawable.setBounds(inset, inset, sizePx - inset, sizePx - inset)
            drawable.draw(canvas)
            val ratio = measureTransparentRatio(temp)
            toCleanWhiteSilhouette(temp, isTransparentCutout = ratio >= 0.25f).asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    private fun measureTransparentRatio(src: Bitmap): Float {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        var transparentCount = 0
        for (p in pixels) {
            if (((p ushr 24) and 0xFF) <= 40) transparentCount++
        }
        return transparentCount.toFloat() / pixels.size.toFloat()
    }

    private fun toCleanWhiteSilhouette(src: Bitmap, isTransparentCutout: Boolean): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        val cx = w / 2f
        val cy = h / 2f
        val maxR = (minOf(w, h) / 2f) * 0.88f

        // Sample edge background color inside the circle border for full-bleed icons
        val sampleCoords = listOf(
            (w * 0.18f).toInt() to (h * 0.50f).toInt(),
            (w * 0.82f).toInt() to (h * 0.50f).toInt(),
            (w * 0.50f).toInt() to (h * 0.18f).toInt(),
            (w * 0.50f).toInt() to (h * 0.82f).toInt(),
        )
        var sumR = 0
        var sumG = 0
        var sumB = 0
        var bgSamples = 0
        for ((sx, sy) in sampleCoords) {
            val sp = pixels[sy.coerceIn(0, h - 1) * w + sx.coerceIn(0, w - 1)]
            if (((sp ushr 24) and 0xFF) > 120) {
                sumR += (sp ushr 16) and 0xFF
                sumG += (sp ushr 8) and 0xFF
                sumB += sp and 0xFF
                bgSamples++
            }
        }
        val bgR = if (bgSamples > 0) sumR / bgSamples else 255
        val bgG = if (bgSamples > 0) sumG / bgSamples else 255
        val bgB = if (bgSamples > 0) sumB / bgSamples else 255
        val bgLum = 0.299f * bgR + 0.587f * bgG + 0.114f * bgB
        val lightBgCard = bgLum >= 195f

        for (i in pixels.indices) {
            val px = i % w
            val py = i / w
            val dx = px - cx
            val dy = py - cy
            if (dx * dx + dy * dy > maxR * maxR) {
                pixels[i] = 0
                continue
            }
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            if (a <= 20) {
                pixels[i] = 0
            } else if (isTransparentCutout) {
                pixels[i] = (a shl 24) or 0x00FFFFFF
            } else {
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val colorDist = kotlin.math.abs(r - bgR) + kotlin.math.abs(g - bgG) + kotlin.math.abs(b - bgB)
                val lum = 0.299f * r + 0.587f * g + 0.114f * b
                val outA = if (lightBgCard) {
                    // White card background (e.g., Gmail, Photos, Play Store): logo is colored/darker
                    val delta = (colorDist / 3f).coerceAtLeast((bgLum - lum).coerceAtLeast(0f))
                    (((delta - 18f) / 60f) * 255f).toInt().coerceIn(0, a)
                } else {
                    // Colored/dark background (e.g., YouTube, Spotify, Chrome): foreground is bright/distinct
                    val lumBoost = (lum - bgLum).coerceAtLeast(0f)
                    val score = maxOf(lumBoost, (colorDist - 60) * 0.65f)
                    (((score - 16f) / 70f) * 255f).toInt().coerceIn(0, a)
                }
                pixels[i] = (outA shl 24) or 0x00FFFFFF
            }
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        return out
    }

    private fun decodeIconSafely(drawable: Drawable): ImageBitmap? {
        return try {
            val sizePx = 128
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val circleClip = Path().apply {
                addOval(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(circleClip)

            if (drawable is AdaptiveIconDrawable) {
                val extra = (sizePx * 0.25f).toInt() // exact 1.5x viewport scale
                drawable.background?.mutate()?.let { bg ->
                    bg.setBounds(-extra, -extra, sizePx + extra, sizePx + extra)
                    bg.draw(canvas)
                }
                drawable.foreground?.mutate()?.let { fg ->
                    fg.setBounds(-extra, -extra, sizePx + extra, sizePx + extra)
                    fg.draw(canvas)
                }
                canvas.restore()
                return bitmap.asImageBitmap()
            }

            if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                val src = drawable.bitmap
                val cornerAlpha = src.getPixel(0, 0) ushr 24
                if (cornerAlpha < 30) {
                    canvas.drawColor(0xFFFFFFFF.toInt())
                    val inset = (sizePx * 0.12f).toInt()
                    drawable.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                } else {
                    drawable.setBounds(0, 0, sizePx, sizePx)
                }
                drawable.draw(canvas)
                canvas.restore()
                return bitmap.asImageBitmap()
            }

            canvas.drawColor(0xFFFFFFFF.toInt())
            val inset = (sizePx * 0.10f).toInt()
            drawable.setBounds(inset, inset, sizePx - inset, sizePx - inset)
            drawable.draw(canvas)
            canvas.restore()
            bitmap.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    companion object {
        const val BUILTIN_SETTINGS_KEY = "builtin://pixel-home-settings"
        const val BUILTIN_WEATHER_KEY = "builtin://pixel-weather"
        const val BUILTIN_SONG_SEARCH_KEY = "builtin://song-search"

        fun getAppShortcuts(context: Context, packageName: String): List<ShortcutInfo> {
            return try {
                val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return emptyList()
                val query = LauncherApps.ShortcutQuery().apply {
                    setPackage(packageName)
                    setQueryFlags(
                        LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                            LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST,
                    )
                }
                launcherApps.getShortcuts(query, Process.myUserHandle()).orEmpty().take(4)
            } catch (_: Throwable) {
                emptyList()
            }
        }

        fun startShortcut(context: Context, shortcut: ShortcutInfo) {
            try {
                val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return
                launcherApps.startShortcut(shortcut, null, null)
            } catch (_: Throwable) {
            }
        }
    }
}
