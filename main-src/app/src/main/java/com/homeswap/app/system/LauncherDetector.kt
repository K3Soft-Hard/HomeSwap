package com.homeswap.app.system

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.homeswap.app.model.InstallStatus
import com.homeswap.app.model.InstalledLauncherInfo

class LauncherDetector(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    fun getInstalledLaunchers(): List<InstalledLauncherInfo> {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfos: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }

        val defaultPackage = getDefaultLauncherPackage()

        return resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                val label = info.loadLabel(packageManager)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                InstalledLauncherInfo(
                    packageName = pkg,
                    label = label,
                    isDefault = pkg == defaultPackage
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(compareByDescending<InstalledLauncherInfo> { it.isDefault }.thenBy { it.label.lowercase() })
    }

    fun getDefaultLauncherPackage(): String? {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveActivity(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        val pkg = resolveInfo?.activityInfo?.packageName
        return if (pkg == null || pkg == "android" || pkg == "com.android.internal.app.ResolverActivity") {
            null
        } else {
            pkg
        }
    }

    fun getInstallStatus(packageName: String): InstallStatus {
        if (packageName.isBlank()) return InstallStatus.NOT_INSTALLED
        val defaultPkg = getDefaultLauncherPackage()
        if (packageName == defaultPkg) return InstallStatus.ACTIVE_DEFAULT

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            InstallStatus.INSTALLED
        } catch (_: PackageManager.NameNotFoundException) {
            InstallStatus.NOT_INSTALLED
        }
    }

    fun openSystemLauncherSettings(): Boolean {
        val candidates = buildList {
            add(Intent(Settings.ACTION_HOME_SETTINGS))
            add(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    add(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
                }
            }
        }

        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(packageManager) != null) {
                try {
                    context.startActivity(intent)
                    return true
                } catch (_: Exception) {
                    // Try next fallback
                }
            }
        }
        return false
    }

    fun launchLauncher(packageName: String): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            setPackage(packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            if (homeIntent.resolveActivity(packageManager) != null) {
                context.startActivity(homeIntent)
                return true
            }
        } catch (_: Exception) {
            // Fall through to launch intent
        }

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launchIntent != null) {
            try {
                context.startActivity(launchIntent)
                return true
            } catch (_: Exception) {
                return false
            }
        }
        return false
    }

    fun openLinkInBrowser(url: String) {
        if (url.isBlank()) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
