package com.pk3ju.nothinglauncher

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pk3ju.nothinglauncher.data.AppRepository
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.ui.components.APPWIDGET_HOST_ID
import com.pk3ju.nothinglauncher.ui.components.WidgetHostController
import com.pk3ju.nothinglauncher.ui.screens.LauncherHomeScreen
import com.pk3ju.nothinglauncher.ui.theme.NothingOsTheme

class MainActivity : ComponentActivity(), WidgetHostController {

    private lateinit var prefs: LauncherPrefs
    private lateinit var appRepository: AppRepository
    override lateinit var appWidgetHost: AppWidgetHost
        private set
    private lateinit var appWidgetManager: AppWidgetManager

    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingProvider: AppWidgetProviderInfo? = null
    private var pendingOnCommitted: ((Int, AppWidgetProviderInfo) -> Unit)? = null
    private var isReconfiguringExisting: Boolean = false

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = pendingWidgetId
        val provider = pendingProvider
        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && provider != null) {
            proceedToConfigureOrCommit(widgetId, provider)
        } else {
            cleanupPendingWidget()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        prefs = LauncherPrefs(applicationContext)
        appRepository = AppRepository(applicationContext)
        appRepository.startObservingPackages()

        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = AppWidgetHost(this, APPWIDGET_HOST_ID)

        // Pressing Back on the home screen does nothing instead of closing the launcher.
        // Compose BackHandler callbacks (drawer, settings, dialogs) take priority when active.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Intentionally no-op on home screen
            }
        })

        setContent {
            val settings by prefs.settings.collectAsStateWithLifecycle()
            androidx.compose.runtime.LaunchedEffect(settings.allowLandscape) {
                requestedOrientation = if (settings.allowLandscape) {
                    ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
            androidx.compose.runtime.LaunchedEffect(settings.isLightTheme) {
                val style = if (settings.isLightTheme) {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            NothingOsTheme(
                isLightTheme = settings.isLightTheme,
                isBwColorScheme = settings.isBwColorScheme,
                themeSurfaceStyle = settings.themeSurfaceStyle,
                themeAccentColor = settings.themeAccentColor
            ) {
                LauncherHomeScreen(
                    prefs = prefs,
                    appRepository = appRepository,
                    widgetController = this@MainActivity
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        try {
            appWidgetHost.startListening()
        } catch (_: Exception) {
        }
    }

    override fun onStop() {
        super.onStop()
        try {
            appWidgetHost.stopListening()
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::appRepository.isInitialized) {
            appRepository.stopObservingPackages()
        }
    }

    override fun requestBindWidget(
        provider: AppWidgetProviderInfo,
        onCommitted: (appWidgetId: Int, provider: AppWidgetProviderInfo) -> Unit
    ) {
        cleanupPendingWidget()
        try {
            val newId = appWidgetHost.allocateAppWidgetId()
            pendingWidgetId = newId
            pendingProvider = provider
            pendingOnCommitted = onCommitted
            isReconfiguringExisting = false

            val allowed = try {
                appWidgetManager.bindAppWidgetIdIfAllowed(
                    newId,
                    provider.profile,
                    provider.provider,
                    null
                )
            } catch (_: Exception) {
                appWidgetManager.bindAppWidgetIdIfAllowed(newId, provider.provider)
            }

            if (allowed) {
                proceedToConfigureOrCommit(newId, provider)
            } else {
                val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, newId)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, provider.profile)
                }
                bindWidgetLauncher.launch(bindIntent)
            }
        } catch (_: Exception) {
            cleanupPendingWidget()
        }
    }

    override fun reconfigureWidget(appWidgetId: Int) {
        try {
            val info = appWidgetManager.getAppWidgetInfo(appWidgetId) ?: return
            if (info.configure == null) return
            pendingWidgetId = appWidgetId
            pendingProvider = info
            pendingOnCommitted = null
            isReconfiguringExisting = true
            appWidgetHost.startAppWidgetConfigureActivityForResult(
                this,
                appWidgetId,
                0,
                REQUEST_CONFIGURE_WIDGET,
                null
            )
        } catch (_: Exception) {
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingProvider = null
            isReconfiguringExisting = false
        }
    }

    override fun deleteWidgetId(appWidgetId: Int) {
        try {
            appWidgetHost.deleteAppWidgetId(appWidgetId)
        } catch (_: Exception) {
        }
    }

    private fun proceedToConfigureOrCommit(widgetId: Int, provider: AppWidgetProviderInfo) {
        val isConfigOptional = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            (provider.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) != 0

        if (provider.configure != null && !isConfigOptional) {
            try {
                appWidgetHost.startAppWidgetConfigureActivityForResult(
                    this,
                    widgetId,
                    0,
                    REQUEST_CONFIGURE_WIDGET,
                    null
                )
                return
            } catch (_: Exception) {
                // Fallback: commit widget directly if config activity refuses launch
            }
        }
        commitPendingWidget()
    }

    @Deprecated("Required for AppWidgetHost.startAppWidgetConfigureActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CONFIGURE_WIDGET) {
            if (isReconfiguringExisting) {
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                pendingProvider = null
                pendingOnCommitted = null
                isReconfiguringExisting = false
            } else if (resultCode == Activity.RESULT_OK) {
                commitPendingWidget()
            } else {
                cleanupPendingWidget()
            }
        }
    }

    private fun commitPendingWidget() {
        val id = pendingWidgetId
        val provider = pendingProvider
        val callback = pendingOnCommitted
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingProvider = null
        pendingOnCommitted = null
        isReconfiguringExisting = false
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID && provider != null) {
            callback?.invoke(id, provider)
        }
    }

    private fun cleanupPendingWidget() {
        val id = pendingWidgetId
        if (!isReconfiguringExisting && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            try {
                appWidgetHost.deleteAppWidgetId(id)
            } catch (_: Exception) {
            }
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingProvider = null
        pendingOnCommitted = null
        isReconfiguringExisting = false
    }

    companion object {
        private const val REQUEST_CONFIGURE_WIDGET = 4109
    }
}
