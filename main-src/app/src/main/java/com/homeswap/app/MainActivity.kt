package com.homeswap.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.homeswap.app.ui.HomeSwapAppScreen
import com.homeswap.app.ui.HomeSwapViewModel
import com.homeswap.app.ui.theme.HomeSwapTheme

class MainActivity : ComponentActivity() {

    private val viewModel: HomeSwapViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            HomeSwapTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                HomeSwapAppScreen(
                    uiState = uiState,
                    onOpenEntry = viewModel::openEntryDetail,
                    onCloseEntry = viewModel::closeEntryDetail,
                    onRequestSwitch = viewModel::requestSwitch,
                    onCloseSwitchDialog = viewModel::closeSwitchDialog,
                    onOpenTargetLauncher = viewModel::openTargetLauncher,
                    onOpenSystemDefaultMenu = viewModel::openSystemDefaultLauncherMenu,
                    onOpenListView = viewModel::openListView,
                    onCloseListView = viewModel::closeListView,
                    onRequestDownload = viewModel::requestDownload,
                    onCloseDownloadWarning = viewModel::closeDownloadWarning,
                    onConfirmDownloadWarning = viewModel::confirmDownloadWarning,
                    onClearStatusMessage = viewModel::clearStatusMessage,
                    getEntryStatus = viewModel::getStatusForEntry
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshInstalledState()
    }
}
