package com.pk3ju.nothinglauncher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.util.LruCache
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: Int = ApplicationInfo.CATEGORY_UNDEFINED
)

class AppRepository(private val context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val loadMutex = Mutex()

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private var packageReceiver: BroadcastReceiver? = null

    fun startObservingPackages() {
        if (packageReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                scope.launch { refreshApps() }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        try {
            ContextCompat.registerReceiver(
                appContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            packageReceiver = receiver
        } catch (_: Exception) {
        }
        scope.launch { refreshApps() }
    }

    fun stopObservingPackages() {
        packageReceiver?.let { receiver ->
            try {
                appContext.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            packageReceiver = null
        }
    }

    suspend fun refreshApps(): List<AppInfo> = loadMutex.withLock {
        withContext(Dispatchers.IO) {
            val loaded = queryViaLauncherApps().ifEmpty { queryViaPackageManager() }
            val builtIns = listOf(
                AppInfo(NOTHING_SETTINGS_PACKAGE, "NothingSettings", "Nothing Settings"),
                AppInfo(NOTHING_WEATHER_PACKAGE, "NothingWeather", "Weather"),
                AppInfo(ESSENTIAL_SPACE_PACKAGE, "EssentialSpace", "Essential Space"),
                AppInfo(NOTHING_GLYPH_PACKAGE, "NothingGlyph", "Glyph Matrix"),
                AppInfo(NOTHING_COMMUNITY_PACKAGE, "NothingCommunity", "Community"),
                AppInfo(NOTHING_PLAYGROUND_PACKAGE, "NothingPlayground", "Playground")
            )
            val unique = (loaded.filter { it.packageName != appContext.packageName } + builtIns)
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
            _apps.value = unique
            unique
        }
    }

    companion object {
        const val NOTHING_SETTINGS_PACKAGE = "com.pk3ju.nothinglauncher.settings"
        const val NOTHING_WEATHER_PACKAGE = "com.pk3ju.nothinglauncher.weather"
        const val ESSENTIAL_SPACE_PACKAGE = "com.pk3ju.nothinglauncher.essential"
        const val NOTHING_GLYPH_PACKAGE = "com.pk3ju.nothinglauncher.glyph"
        const val NOTHING_COMMUNITY_PACKAGE = "com.pk3ju.nothinglauncher.community"
        const val NOTHING_PLAYGROUND_PACKAGE = "com.pk3ju.nothinglauncher.playground"

        val BUILT_IN_PACKAGES = setOf(
            NOTHING_SETTINGS_PACKAGE,
            NOTHING_WEATHER_PACKAGE,
            ESSENTIAL_SPACE_PACKAGE,
            NOTHING_GLYPH_PACKAGE,
            NOTHING_COMMUNITY_PACKAGE,
            NOTHING_PLAYGROUND_PACKAGE
        )

        fun isBuiltIn(packageName: String): Boolean = packageName in BUILT_IN_PACKAGES
    }

    private fun queryViaLauncherApps(): List<AppInfo> {
        val result = mutableListOf<AppInfo>()
        try {
            val launcherApps = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                ?: return emptyList()
            val userManager = appContext.getSystemService(Context.USER_SERVICE) as? UserManager
            val profiles = try {
                userManager?.userProfiles ?: listOf(Process.myUserHandle())
            } catch (_: Exception) {
                listOf(Process.myUserHandle())
            }

            for (profile in profiles) {
                val activities = try {
                    launcherApps.getActivityList(null, profile)
                } catch (_: Exception) {
                    emptyList()
                }
                for (info in activities) {
                    try {
                        val pkg = info.componentName.packageName
                        val act = info.componentName.className
                        val label = info.label?.toString().orEmpty().ifBlank { pkg }
                        val cat = info.applicationInfo?.category ?: ApplicationInfo.CATEGORY_UNDEFINED
                        result.add(AppInfo(pkg, act, label, cat))
                    } catch (_: Exception) {
                    }
                }
            }
        } catch (_: Exception) {
        }
        return result
    }

    private fun queryViaPackageManager(): List<AppInfo> {
        val result = mutableListOf<AppInfo>()
        try {
            val pm = appContext.packageManager
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = pm.queryIntentActivities(intent, 0)
            for (ri in resolveInfos) {
                try {
                    val pkg = ri.activityInfo.packageName
                    val act = ri.activityInfo.name
                    val label = ri.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                    val cat = ri.activityInfo?.applicationInfo?.category ?: ApplicationInfo.CATEGORY_UNDEFINED
                    result.add(AppInfo(pkg, act, label, cat))
                } catch (_: Exception) {
                }
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun pickDefaultFavorites(allApps: List<AppInfo>, count: Int = 12): List<String> {
        if (allApps.isEmpty()) return emptyList()
        val keywords = listOf(
            "dialer", "phone", "messaging", "messages", "sms",
            "chrome", "browser", "camera", "gallery", "photos",
            "settings", "vending", "play", "clock", "calendar",
            "calculator", "music", "spotify", "youtube", "gmail"
        )
        val picked = mutableListOf<String>()
        for (kw in keywords) {
            val match = allApps.firstOrNull { app ->
                app.packageName !in picked &&
                    (app.packageName.contains(kw, ignoreCase = true) || app.label.contains(kw, ignoreCase = true))
            }
            if (match != null) picked.add(match.packageName)
            if (picked.size >= count) break
        }
        if (picked.size < count) {
            for (app in allApps) {
                if (app.packageName !in picked) {
                    picked.add(app.packageName)
                    if (picked.size >= count) break
                }
            }
        }
        return picked.take(count)
    }
}

object IconCache {
    private const val ICON_SIZE_PX = 128

    private val cache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun get(packageName: String, preferNativeMono: Boolean, isLightTheme: Boolean = false): Bitmap? =
        cache.get("$packageName|$preferNativeMono|$isLightTheme")

    suspend fun load(
        context: Context,
        packageName: String,
        preferNativeMono: Boolean,
        isLightTheme: Boolean = false
    ): Bitmap? {
        val key = "$packageName|$preferNativeMono|$isLightTheme"
        cache.get(key)?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val bmp = if (preferNativeMono && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
                    val mono = drawable.monochrome
                    if (mono != null) {
                        val out = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(out)
                        val inset = (ICON_SIZE_PX * 0.16f).toInt()
                        val copy = mono.constantState?.newDrawable()?.mutate() ?: mono.mutate()
                        val tintColor = if (isLightTheme) Color.parseColor("#18181B") else Color.parseColor("#F5F5F5")
                        copy.colorFilter = PorterDuffColorFilter(tintColor, PorterDuff.Mode.SRC_IN)
                        copy.setBounds(inset, inset, ICON_SIZE_PX - inset, ICON_SIZE_PX - inset)
                        copy.draw(canvas)
                        out
                    } else {
                        drawable.toBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
                    }
                } else {
                    drawable.toBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
                }
                cache.put(key, bmp)
                bmp
            } catch (_: Exception) {
                null
            }
        }
    }
}

object SafeIntents {
    fun launchApp(context: Context, packageName: String) {
        try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            if (intent != null) context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun openAppInfo(context: Context, packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun uninstallApp(context: Context, packageName: String) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun openClock(context: Context) {
        try {
            val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            openCalendar(context)
        }
    }

    fun openCalendar(context: Context) {
        try {
            val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun openWifiSettings(context: Context) {
        openActionSafely(context, Settings.ACTION_WIFI_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openBluetoothSettings(context: Context) {
        openActionSafely(context, Settings.ACTION_BLUETOOTH_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openSoundSettings(context: Context) {
        openActionSafely(context, Settings.ACTION_SOUND_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openPhoneSettings(context: Context) {
        openActionSafely(context, Settings.ACTION_SETTINGS, Settings.ACTION_SETTINGS)
    }

    fun openGoogleSearch(context: Context) {
        val candidates = listOf(
            Intent("android.search.action.GLOBAL_SEARCH").apply {
                setPackage("com.google.android.googlequicksearchbox")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            },
            Intent(Intent.ACTION_WEB_SEARCH).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            },
            context.packageManager.getLaunchIntentForPackage("com.google.android.googlequicksearchbox")?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            },
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
        for (intent in candidates) {
            if (intent == null) continue
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
    }

    fun openVoiceSearch(context: Context) {
        val candidates = listOf(
            Intent("android.speech.action.WEB_SEARCH").apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            },
            Intent(Intent.ACTION_VOICE_COMMAND).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
        for (intent in candidates) {
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        openGoogleSearch(context)
    }

    fun openGoogleLens(context: Context) {
        val candidates = listOf(
            context.packageManager.getLaunchIntentForPackage("com.google.ar.lens")?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            },
            Intent(Intent.ACTION_VIEW, Uri.parse("googleapp://lens")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
        for (intent in candidates) {
            if (intent == null) continue
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        openGoogleSearch(context)
    }

    private fun openActionSafely(context: Context, action: String, fallbackAction: String) {
        try {
            context.startActivity(Intent(action).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(fallbackAction).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
            } catch (_: Exception) {
            }
        }
    }

    fun toggleTorch(context: Context, enable: Boolean): Boolean {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cm.setTorchMode(cameraId, enable)
            true
        } catch (_: Exception) {
            false
        }
    }
}
