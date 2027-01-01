package org.homeswap.pixel.util

import android.content.ActivityNotFoundException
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

    fun openSongSearch(context: Context) {
        try {
            val musicIntent = Intent("com.google.android.googlequicksearchbox.MUSIC_SEARCH").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(musicIntent)
            return
        } catch (_: Throwable) {
        }
        try {
            val voiceIntent = Intent(android.speech.RecognizerIntent.ACTION_VOICE_SEARCH_HANDS_FREE).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(voiceIntent)
            return
        } catch (_: Throwable) {
        }
        try {
            val googleLaunch = context.packageManager.getLaunchIntentForPackage("com.google.android.googlequicksearchbox")
            if (googleLaunch != null) {
                safeStartActivity(context, googleLaunch, "Google Song Search unavailable")
                return
            }
        } catch (_: Throwable) {
        }
        try {
            Toast.makeText(context, "Google Song Search unavailable", Toast.LENGTH_SHORT).show()
        } catch (_: Throwable) {
        }
    }

    fun openSongSearchHistory(context: Context) {
        val candidates = listOf(
            Intent().apply {
                setClassName(
                    "com.google.android.as",
                    "com.google.intelligence.sense.ambientmusic.history.HistoryActivity",
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent("com.google.android.as.MUSIC_HISTORY").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent().apply {
                setClassName(
                    "com.google.android.googlequicksearchbox",
                    "com.google.android.apps.search.soundsearch.history.SoundSearchHistoryActivity",
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        for (intent in candidates) {
            try {
                context.startActivity(intent)
                return
            } catch (_: Throwable) {
            }
        }
        openSongSearch(context)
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

    fun openGoogleWeather(context: Context, onFallback: () -> Unit = {}) {
        val candidates = mutableListOf<Intent>()
        candidates.add(
            Intent(Intent.ACTION_VIEW, Uri.parse("dynact://velour/weather/ProxyActivity")).apply {
                setPackage("com.google.android.googlequicksearchbox")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        candidates.add(
            Intent().apply {
                setClassName(
                    "com.google.android.googlequicksearchbox",
                    "com.google.android.apps.search.weather.WeatherExportedActivity",
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        candidates.add(
            Intent().apply {
                setClassName(
                    "com.google.android.googlequicksearchbox",
                    "com.google.android.libraries.search.weather.WeatherExportedActivity",
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        runCatching {
            context.packageManager.getLaunchIntentForPackage("com.google.android.apps.weather")?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                candidates.add(it)
            }
        }

        for (intent in candidates) {
            try {
                context.startActivity(intent)
                return
            } catch (_: SecurityException) {
            } catch (_: ActivityNotFoundException) {
            } catch (_: Throwable) {
            }
        }
        onFallback()
    }

    fun openGoogleSearchQuery(context: Context, query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            openGoogleSearch(context)
            return
        }
        val candidates = listOf(
            Intent(Intent.ACTION_WEB_SEARCH).apply {
                setPackage("com.google.android.googlequicksearchbox")
                putExtra(android.app.SearchManager.QUERY, trimmed)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(android.app.SearchManager.QUERY, trimmed)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(trimmed)}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        for (intent in candidates) {
            try {
                context.startActivity(intent)
                return
            } catch (_: Throwable) {
            }
        }
    }

    fun openGoogleSearch(context: Context, onFallback: () -> Unit = {}) {
        val candidates = listOf(
            Intent(android.app.SearchManager.INTENT_ACTION_GLOBAL_SEARCH).apply {
                setPackage("com.google.android.googlequicksearchbox")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Intent.ACTION_WEB_SEARCH).apply {
                setPackage("com.google.android.googlequicksearchbox")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(android.app.SearchManager.INTENT_ACTION_GLOBAL_SEARCH).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        for (intent in candidates) {
            try {
                context.startActivity(intent)
                return
            } catch (_: Throwable) {
            }
        }
        try {
            val googleLaunch = context.packageManager.getLaunchIntentForPackage("com.google.android.googlequicksearchbox")
            if (googleLaunch != null) {
                safeStartActivity(context, googleLaunch, "Google Search unavailable")
                return
            }
        } catch (_: Throwable) {
        }
        onFallback()
    }

    fun openGoogleVoiceSearch(context: Context) {
        val candidates = listOf(
            Intent(android.speech.RecognizerIntent.ACTION_WEB_SEARCH).apply {
                setPackage("com.google.android.googlequicksearchbox")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(android.speech.RecognizerIntent.ACTION_VOICE_SEARCH_HANDS_FREE).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(android.speech.RecognizerIntent.ACTION_WEB_SEARCH).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
        for (intent in candidates) {
            try {
                context.startActivity(intent)
                return
            } catch (_: Throwable) {
            }
        }
        openGoogleSearch(context)
    }
}
