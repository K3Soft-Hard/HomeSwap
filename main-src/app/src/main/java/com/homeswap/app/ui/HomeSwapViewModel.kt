package com.homeswap.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.homeswap.app.data.LauncherRegistryRepository
import com.homeswap.app.model.CopyAppEntry
import com.homeswap.app.model.InstallStatus
import com.homeswap.app.system.LauncherDetector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeSwapUiState(
    val entries: List<CopyAppEntry> = emptyList(),
    val activeDefaultLauncherLabel: String = "System Default",
    val statusByPackage: Map<String, InstallStatus> = emptyMap(),
    val selectedEntry: CopyAppEntry? = null,
    val switchTargetEntry: CopyAppEntry? = null,
    val showListView: Boolean = false,
    val downloadWarningTarget: CopyAppEntry? = null,
    val statusMessage: String? = null
)

class HomeSwapViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = LauncherRegistryRepository(application)
    private val detector = LauncherDetector(application)

    private val _uiState = MutableStateFlow(HomeSwapUiState())
    val uiState: StateFlow<HomeSwapUiState> = _uiState.asStateFlow()

    init {
        loadBuiltInList()
    }

    private fun loadBuiltInList() {
        viewModelScope.launch {
            val list = runCatching { repository.loadBuiltInList() }.getOrDefault(emptyList())
            _uiState.update { it.copy(entries = list) }
            refreshInstalledState()
        }
    }

    fun refreshInstalledState() {
        val installed = detector.getInstalledLaunchers()
        val activeDefault = installed.firstOrNull { it.isDefault }?.label ?: "Not Set"
        val entries = _uiState.value.entries
        val statusMap = buildMap {
            entries.forEach { entry ->
                if (entry.packageName.isNotBlank()) {
                    put(entry.packageName, detector.getInstallStatus(entry.packageName))
                }
            }
        }
        _uiState.update {
            it.copy(
                activeDefaultLauncherLabel = activeDefault,
                statusByPackage = statusMap
            )
        }
    }

    fun openEntryDetail(entry: CopyAppEntry) {
        if (entry.id == "system_launcher") return
        _uiState.update { it.copy(selectedEntry = entry) }
    }

    fun closeEntryDetail() {
        _uiState.update { it.copy(selectedEntry = null) }
    }

    fun requestSwitch(entry: CopyAppEntry) {
        if (entry.id == "system_launcher") {
            openSystemDefaultLauncherMenu()
        } else {
            _uiState.update { it.copy(switchTargetEntry = entry) }
        }
    }

    fun closeSwitchDialog() {
        _uiState.update { it.copy(switchTargetEntry = null) }
    }

    fun openTargetLauncher(entry: CopyAppEntry) {
        _uiState.update { it.copy(switchTargetEntry = null) }
        if (entry.packageName.isBlank()) {
            _uiState.update { it.copy(statusMessage = "${entry.name} is not installed.") }
            return
        }
        val ok = detector.launchLauncher(entry.packageName)
        if (!ok) {
            _uiState.update { it.copy(statusMessage = "${entry.name} is not installed on this device.") }
        }
    }

    fun openSystemDefaultLauncherMenu() {
        _uiState.update { it.copy(switchTargetEntry = null) }
        val ok = detector.openSystemLauncherSettings()
        if (!ok) {
            _uiState.update { it.copy(statusMessage = "Could not open system launcher settings.") }
        }
    }

    fun getStatusForEntry(entry: CopyAppEntry): InstallStatus {
        if (entry.id == "system_launcher") return InstallStatus.INSTALLED
        if (entry.packageName.isBlank()) return InstallStatus.NOT_INSTALLED
        return _uiState.value.statusByPackage[entry.packageName] ?: InstallStatus.NOT_INSTALLED
    }

    fun openDownloadInBrowser(url: String) {
        detector.openLinkInBrowser(url)
    }

    fun openListView() {
        refreshInstalledState()
        _uiState.update { it.copy(showListView = true) }
    }

    fun closeListView() {
        _uiState.update { it.copy(showListView = false) }
    }

    fun requestDownload(entry: CopyAppEntry) {
        _uiState.update { it.copy(downloadWarningTarget = entry) }
    }

    fun closeDownloadWarning() {
        _uiState.update { it.copy(downloadWarningTarget = null) }
    }

    fun confirmDownloadWarning() {
        val target = _uiState.value.downloadWarningTarget ?: return
        _uiState.update { it.copy(downloadWarningTarget = null) }
        detector.openLinkInBrowser(target.link)
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
