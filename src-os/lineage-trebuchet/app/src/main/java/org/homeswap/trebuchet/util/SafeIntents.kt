package org.homeswap.trebuchet.util

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.provider.Settings
import android.widget.Toast

object SafeIntents {

    fun safeStartActivity(context: Context, intent: Intent, fallbackMessage: String = "App unavailable") {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Throwable) {
            try {
                Toast.makeText(context, fallbackMessage, Toast.LENGTH_SHORT).show()
            } catch (_: Throwable) {
            }
        }
    }

    fun launchApp(context: Context, packageName: String, activityName: String) {
        try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(packageName, activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            val fallback = try {
                context.packageManager.getLaunchIntentForPackage(packageName)
            } catch (_: Throwable) {
                null
            }
            if (fallback != null) {
                safeStartActivity(context, fallback, "Unable to open app")
            } else {
                try {
                    Toast.makeText(context, "Unable to open app", Toast.LENGTH_SHORT).show()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun openCalendar(context: Context) {
        try {
            val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
            val timeIntent = Intent(Intent.ACTION_VIEW, builder.build())
            timeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(timeIntent)
        } catch (_: Throwable) {
            val fallback = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
            safeStartActivity(context, fallback, "No Calendar app found")
        }
    }

    fun openAppInfo(context: Context, packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        safeStartActivity(context, intent, "Unable to open App Info")
    }

    fun uninstallApp(context: Context, packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        safeStartActivity(context, intent, "Unable to uninstall app")
    }

    fun openSystemSettings(context: Context, action: String, label: String) {
        safeStartActivity(context, Intent(action), "Unable to open $label")
    }

    fun openUrl(context: Context, url: String) {
        safeStartActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)), "No browser available")
    }

    fun findHomeSwapPackage(context: Context): String? {
        val candidates = listOf(
            "org.homeswap",
            "org.homeswap.app",
            "com.homeswap",
            "com.homeswap.app",
            "com.pk3ju.homeswap",
        )
        val pm = context.packageManager
        for (pkg in candidates) {
            try {
                if (pm.getLaunchIntentForPackage(pkg) != null) return pkg
            } catch (_: Throwable) {
            }
        }
        try {
            val queryIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(queryIntent, 0)
            for (info in resolved) {
                val pkg = info.activityInfo?.packageName ?: continue
                if (pkg != context.packageName && pkg.contains("homeswap", ignoreCase = true)) {
                    return pkg
                }
            }
        } catch (_: Throwable) {
        }
        return null
    }
}
