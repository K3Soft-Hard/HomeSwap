package org.homeswap.pixel.util

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class InstalledWidgetOption(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appName: String,
    val packageName: String,
    val description: String,
    val defaultColSpan: Int,
    val defaultRowSpan: Int,
    val appIcon: ImageBitmap?,
    val previewBitmap: ImageBitmap?,
)

class LauncherWidgetHost(context: Context) {
    private val appContext = context.applicationContext
    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(appContext, HOST_ID)

    fun startListening() {
        try {
            appWidgetHost.startListening()
        } catch (_: Throwable) {
        }
    }

    fun stopListening() {
        try {
            appWidgetHost.stopListening()
        } catch (_: Throwable) {
        }
    }

    fun allocateId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteId(appWidgetId: Int) {
        try {
            appWidgetHost.deleteAppWidgetId(appWidgetId)
        } catch (_: Throwable) {
        }
    }

    fun tryBind(appWidgetId: Int, info: AppWidgetProviderInfo): Boolean {
        return try {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, info.profile, info.provider, null)
        } catch (_: Throwable) {
            false
        }
    }

    fun createBindIntent(appWidgetId: Int, info: AppWidgetProviderInfo): Intent {
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
        }
    }

    fun getProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return try {
            appWidgetManager.getAppWidgetInfo(appWidgetId)
        } catch (_: Throwable) {
            null
        }
    }

    fun createHostView(context: Context, appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView? {
        return try {
            appWidgetHost.createView(context, appWidgetId, info)?.apply {
                setAppWidget(appWidgetId, info)
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun updateWidgetSize(view: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        try {
            val opts = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.updateAppWidgetSize(opts, listOf(android.util.SizeF(widthDp.toFloat(), heightDp.toFloat())))
            } else {
                @Suppress("DEPRECATION")
                view.updateAppWidgetSize(opts, widthDp, heightDp, widthDp, heightDp)
            }
        } catch (_: Throwable) {
        }
    }

    fun launchConfigure(activity: Activity, appWidgetId: Int, requestCode: Int): Boolean {
        return try {
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                activity,
                appWidgetId,
                0,
                requestCode,
                null,
            )
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun findGoogleAtAGlanceProvider(): AppWidgetProviderInfo? {
        val pm = appContext.packageManager
        return try {
            appWidgetManager.installedProviders.firstOrNull { info ->
                info.provider.packageName == "com.google.android.googlequicksearchbox" &&
                    info.loadLabel(pm).contains("At a Glance", ignoreCase = true)
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun findGoogleSearchWidgetProvider(): AppWidgetProviderInfo? {
        val pm = appContext.packageManager
        return try {
            val googleProviders = appWidgetManager.installedProviders.filter {
                it.provider.packageName == "com.google.android.googlequicksearchbox"
            }
            googleProviders.firstOrNull { info ->
                val cls = info.provider.className
                cls.contains("SearchWidgetProvider", ignoreCase = true)
            } ?: googleProviders.firstOrNull { info ->
                val lbl = info.loadLabel(pm)
                lbl.contains("Search", ignoreCase = true) &&
                    !lbl.contains("Sound", ignoreCase = true) &&
                    !lbl.contains("Song", ignoreCase = true) &&
                    !lbl.contains("At a Glance", ignoreCase = true) &&
                    !lbl.contains("Weather", ignoreCase = true)
            } ?: googleProviders.firstOrNull { info ->
                info.minHeight <= 120
            } ?: googleProviders.firstOrNull()
        } catch (_: Throwable) {
            null
        }
    }

    fun loadInstalledWidgets(gridColumns: Int, gridRows: Int = 5): List<InstalledWidgetOption> {
        val pm = appContext.packageManager
        val providers = try {
            appWidgetManager.installedProviders
        } catch (_: Throwable) {
            emptyList()
        }
        return providers.mapNotNull { info ->
            try {
                val pkg = info.provider.packageName
                val appInfo = try {
                    pm.getApplicationInfo(pkg, PackageManager.GET_META_DATA)
                } catch (_: Throwable) {
                    null
                }
                val appLabel = if (appInfo != null) pm.getApplicationLabel(appInfo).toString() else pkg
                val appIconDrawable = if (appInfo != null) pm.getApplicationIcon(appInfo) else null
                val widgetLabel = info.loadLabel(pm).ifBlank { appLabel }
                val desc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    try {
                        info.loadDescription(appContext)?.toString().orEmpty()
                    } catch (_: Throwable) {
                        ""
                    }
                } else {
                    ""
                }
                val colSpan = ((info.minWidth + 30) / 76).coerceIn(1, gridColumns)
                val rowSpan = ((info.minHeight + 30) / 76).coerceIn(1, gridRows)
                val previewDrawable = try {
                    info.loadPreviewImage(appContext, 0) ?: info.loadIcon(appContext, 0)
                } catch (_: Throwable) {
                    null
                }
                InstalledWidgetOption(
                    info = info,
                    label = widgetLabel,
                    appName = appLabel,
                    packageName = pkg,
                    description = desc,
                    defaultColSpan = colSpan,
                    defaultRowSpan = rowSpan,
                    appIcon = appIconDrawable?.let { drawableToBitmap(it, 96) },
                    previewBitmap = previewDrawable?.let { drawableToBitmap(it, 240) },
                )
            } catch (_: Throwable) {
                null
            }
        }.sortedWith(compareBy({ it.appName.lowercase() }, { it.label.lowercase() }))
    }

    private fun drawableToBitmap(drawable: Drawable, maxDim: Int): ImageBitmap? {
        return try {
            if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                val src = drawable.bitmap
                if (src.width <= maxDim && src.height <= maxDim) return src.asImageBitmap()
                val scale = maxDim.toFloat() / maxOf(src.width, src.height)
                return Bitmap.createScaledBitmap(
                    src,
                    (src.width * scale).toInt().coerceAtLeast(1),
                    (src.height * scale).toInt().coerceAtLeast(1),
                    true,
                ).asImageBitmap()
            }
            val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxDim) ?: maxDim
            val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxDim) ?: maxDim
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, w, h)
            drawable.draw(canvas)
            bmp.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    companion object {
        private const val HOST_ID = 1024
    }
}

class WidgetHostLongPressContainer(
    context: Context,
) : android.widget.FrameLayout(context) {
    var onWidgetLongPress: (() -> Unit)? = null
    var blockChildTouches: Boolean = false

    private val touchSlop = android.view.ViewConfiguration.get(context).scaledTouchSlop
    private val longPressTimeout = android.view.ViewConfiguration.getLongPressTimeout().toLong()
    private var downX = 0f
    private var downY = 0f
    private var longPressTriggered = false
    private val longPressRunnable = Runnable {
        longPressTriggered = true
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        onWidgetLongPress?.invoke()
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (blockChildTouches) return false
        return super.dispatchTouchEvent(ev)
    }

    override fun onInterceptTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (blockChildTouches) return false
        when (ev.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                longPressTriggered = false
                downX = ev.x
                downY = ev.y
                removeCallbacks(longPressRunnable)
                postDelayed(longPressRunnable, longPressTimeout)
            }
            android.view.MotionEvent.ACTION_MOVE -> {
                if (kotlin.math.hypot((ev.x - downX).toDouble(), (ev.y - downY).toDouble()) > touchSlop) {
                    removeCallbacks(longPressRunnable)
                }
            }
            android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                if (longPressTriggered) {
                    longPressTriggered = false
                    return true
                }
            }
        }
        return longPressTriggered
    }

    override fun onTouchEvent(event: android.view.MotionEvent): Boolean {
        if (blockChildTouches) return false
        if (event.actionMasked == android.view.MotionEvent.ACTION_UP ||
            event.actionMasked == android.view.MotionEvent.ACTION_CANCEL
        ) {
            removeCallbacks(longPressRunnable)
            longPressTriggered = false
        }
        return true
    }
}
