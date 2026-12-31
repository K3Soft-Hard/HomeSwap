package com.pk3ju.nothinglauncher.ui.components

import android.app.SearchManager
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.pk3ju.nothinglauncher.data.SafeIntents
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Finds the system's real Google Search AppWidgetProviderInfo using the same
 * SearchManager + WIDGET_CATEGORY_SEARCHBOX lookup pattern used by Launcher3 / Lawnchair.
 */
fun findSystemGoogleSearchWidgetProvider(context: Context): AppWidgetProviderInfo? {
    return try {
        val manager = AppWidgetManager.getInstance(context)
        val candidatePackages = buildList {
            try {
                val sm = context.getSystemService(SearchManager::class.java)
                val globalPkg = sm?.globalSearchActivity?.packageName
                if (!globalPkg.isNullOrBlank()) add(globalPkg)
            } catch (_: Exception) {
            }
            if (!contains("com.google.android.googlequicksearchbox")) {
                add("com.google.android.googlequicksearchbox")
            }
        }

        for (pkg in candidatePackages) {
            val providers = try {
                manager.getInstalledProvidersForPackage(pkg, null)
            } catch (_: Exception) {
                manager.installedProviders.filter { it.provider.packageName == pkg }
            }
            if (providers.isEmpty()) continue

            // 1. Prefer official SEARCHBOX category widget with no config activity (Launcher3 exact rule)
            val searchbox = providers.firstOrNull { info ->
                info.configure == null &&
                    (info.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_SEARCHBOX) != 0
            }
            if (searchbox != null) return searchbox

            // 2. Fallback to Google's SearchWidgetProvider class name
            val byClass = providers.firstOrNull { info ->
                info.provider.className.contains("SearchWidgetProvider", ignoreCase = true)
            }
            if (byClass != null) return byClass

            // 3. Fallback to first unconfigured widget in search package
            val firstUnconfigured = providers.firstOrNull { it.configure == null }
            if (firstUnconfigured != null) return firstUnconfigured
        }
        null
    } catch (_: Exception) {
        null
    }
}

/**
 * Hosts the real System Google Search widget in the dock if Google Search is installed on the device.
 * Attempts silent AppWidget binding automatically (works when launcher has bind permission / default home);
 * otherwise shows a clean Nothing-styled fallback bar where tapping either launches Google Search or
 * lets the user tap the subtle "BIND" badge to enable the live system Google widget in one tap.
 */
@Composable
fun SystemGoogleDockWidget(
    savedWidgetId: Int,
    widgetController: WidgetHostController,
    onWidgetIdBound: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var qsbProvider by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }
    var isBound by remember { mutableStateOf(false) }

    // Look up system Google Search widget and auto-bind silently if permitted
    LaunchedEffect(savedWidgetId) {
        val result = withContext(Dispatchers.IO) {
            val provider = findSystemGoogleSearchWidgetProvider(context)
            if (provider == null) return@withContext Pair<AppWidgetProviderInfo?, Int>(null, -1)

            val manager = AppWidgetManager.getInstance(context)
            val existingInfo = if (savedWidgetId > -1) {
                try {
                    manager.getAppWidgetInfo(savedWidgetId)
                } catch (_: Exception) {
                    null
                }
            } else null

            if (existingInfo != null && existingInfo.provider == provider.provider) {
                return@withContext provider to savedWidgetId
            }

            // Try silent bind (succeeds automatically when set as default launcher or bind granted)
            try {
                val newId = widgetController.appWidgetHost.allocateAppWidgetId()
                val opts = Bundle().apply {
                    putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY, AppWidgetProviderInfo.WIDGET_CATEGORY_SEARCHBOX)
                }
                val ok = try {
                    manager.bindAppWidgetIdIfAllowed(newId, provider.profile, provider.provider, opts)
                } catch (_: Exception) {
                    manager.bindAppWidgetIdIfAllowed(newId, provider.provider)
                }
                if (ok) {
                    provider to newId
                } else {
                    widgetController.deleteWidgetId(newId)
                    provider to -1
                }
            } catch (_: Exception) {
                provider to -1
            }
        }

        qsbProvider = result.first
        val boundId = result.second
        if (boundId > -1 && boundId != savedWidgetId) {
            onWidgetIdBound(boundId)
        }
        isBound = boundId > -1 && result.first != null
    }

    val activeProvider = qsbProvider
    if (isBound && savedWidgetId > -1 && activeProvider != null) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            val wDp = maxWidth.value.roundToInt().coerceAtLeast(180)
            val hDp = 52
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        try {
                            val hostView: AppWidgetHostView =
                                widgetController.appWidgetHost.createView(ctx, savedWidgetId, activeProvider)
                            hostView.setAppWidget(savedWidgetId, activeProvider)
                            hostView.setPadding(0, 0, 0, 0)
                            hostView.layoutParams = FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT
                            )
                            updateQsbSize(hostView, wDp, hDp)
                            addView(hostView)
                        } catch (_: Exception) {
                        }
                    }
                },
                update = { container ->
                    val hostView = container.getChildAt(0) as? AppWidgetHostView
                    if (hostView != null) {
                        updateQsbSize(hostView, wDp, hDp)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        val colors = com.pk3ju.nothinglauncher.ui.theme.NothingTheme.colors
        // Fallback Nothing Search bar (with one-tap bind if system Google widget exists and awaits permission)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surface.copy(alpha = 0.92f))
                .border(1.dp, colors.hairline, RoundedCornerShape(24.dp))
                .clickable {
                    if (activeProvider != null) {
                        widgetController.requestBindWidget(activeProvider) { newId, _ ->
                            onWidgetIdBound(newId)
                        }
                    } else {
                        SafeIntents.openGoogleSearch(context)
                    }
                }
                .padding(horizontal = 16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
            ) {
                Text(
                    text = "G",
                    color = colors.onSurface,
                    fontSize = 13.sp,
                    fontFamily = com.pk3ju.nothinglauncher.ui.theme.NothingDotFont,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (activeProvider != null) "Tap to link Google widget" else "Search",
                color = colors.muted,
                fontSize = 13.sp,
                fontFamily = com.pk3ju.nothinglauncher.ui.theme.NothingSansFont,
                modifier = Modifier.weight(1f)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { SafeIntents.openVoiceSearch(context) }
            ) {
                Icon(Icons.Default.Mic, "Voice search", tint = colors.onSurface.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(4.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable { SafeIntents.openGoogleLens(context) }
            ) {
                Icon(Icons.Default.CenterFocusWeak, "Visual search", tint = colors.onSurface.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun updateQsbSize(hostView: AppWidgetHostView, widthDp: Int, heightDp: Int) {
    try {
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY, AppWidgetProviderInfo.WIDGET_CATEGORY_SEARCHBOX)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hostView.updateAppWidgetSize(opts, listOf(SizeF(widthDp.toFloat(), heightDp.toFloat())))
        } else {
            @Suppress("DEPRECATION")
            hostView.updateAppWidgetSize(opts, widthDp, heightDp, widthDp, heightDp)
        }
    } catch (_: Exception) {
    }
}
