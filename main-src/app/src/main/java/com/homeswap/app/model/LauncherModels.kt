package com.homeswap.app.model

import kotlinx.serialization.Serializable

@Serializable
data class CopyAppEntry(
    val id: String,
    val name: String,
    val type: String,
    val description: String = "",
    val link: String = "https://example.com",
    val packageName: String = ""
)

enum class InstallStatus {
    NOT_INSTALLED,
    INSTALLED,
    ACTIVE_DEFAULT
}

data class InstalledLauncherInfo(
    val packageName: String,
    val label: String,
    val isDefault: Boolean
)
