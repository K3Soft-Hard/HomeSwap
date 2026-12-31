package com.homeswap.app.ui

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.homeswap.app.R
import com.homeswap.app.model.CopyAppEntry
import com.homeswap.app.model.InstallStatus
import com.homeswap.app.ui.components.MarkdownText
import com.homeswap.app.ui.theme.OledColors

@Composable
fun HomeSwapAppScreen(
    uiState: HomeSwapUiState,
    onOpenEntry: (CopyAppEntry) -> Unit,
    onCloseEntry: () -> Unit,
    onRequestSwitch: (CopyAppEntry) -> Unit,
    onCloseSwitchDialog: () -> Unit,
    onOpenTargetLauncher: (CopyAppEntry) -> Unit,
    onOpenSystemDefaultMenu: () -> Unit,
    onOpenListView: () -> Unit,
    onCloseListView: () -> Unit,
    onRequestDownload: (CopyAppEntry) -> Unit,
    onCloseDownloadWarning: () -> Unit,
    onConfirmDownloadWarning: () -> Unit,
    onClearStatusMessage: () -> Unit,
    getEntryStatus: (CopyAppEntry) -> InstallStatus
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearStatusMessage()
        }
    }

    Scaffold(
        containerColor = OledColors.PitchBlack,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { _ ->
        val warningTarget = uiState.downloadWarningTarget
        val selectedEntry = uiState.selectedEntry
        when {
            warningTarget != null -> {
                BackHandler { onCloseDownloadWarning() }
                DownloadDisclaimerFlowScreen(
                    entry = warningTarget,
                    onCancel = onCloseDownloadWarning,
                    onContinue = onConfirmDownloadWarning
                )
            }
            selectedEntry != null -> {
                BackHandler { onCloseEntry() }
                FullscreenLauncherInfoScreen(
                    entry = selectedEntry,
                    status = getEntryStatus(selectedEntry),
                    onBack = onCloseEntry,
                    onDownloadClick = { onRequestDownload(selectedEntry) },
                    onSwitchClick = { onRequestSwitch(selectedEntry) }
                )
            }
            uiState.showListView -> {
                BackHandler { onCloseListView() }
                AllLaunchersListScreen(
                    entries = uiState.entries,
                    activeLauncher = uiState.activeDefaultLauncherLabel,
                    getEntryStatus = getEntryStatus,
                    onBack = onCloseListView,
                    onSelectEntry = { entry ->
                        if (entry.id == "system_launcher") {
                            onRequestSwitch(entry)
                        } else {
                            onOpenEntry(entry)
                        }
                    }
                )
            }
            else -> {
                FullscreenPagerHomeScreen(
                    entries = uiState.entries,
                    activeLauncher = uiState.activeDefaultLauncherLabel,
                    getEntryStatus = getEntryStatus,
                    onMoreClick = onOpenEntry,
                    onSwitchClick = onRequestSwitch,
                    onIndicatorClick = onOpenListView
                )
            }
        }
    }

    val switchTarget = uiState.switchTargetEntry
    if (switchTarget != null) {
        SwitchLauncherDialog(
            targetEntry = switchTarget,
            onDismiss = onCloseSwitchDialog,
            onOpenTarget = { onOpenTargetLauncher(switchTarget) },
            onSetAsDefault = onOpenSystemDefaultMenu
        )
    }
}

@Composable
private fun FullscreenPagerHomeScreen(
    entries: List<CopyAppEntry>,
    activeLauncher: String,
    getEntryStatus: (CopyAppEntry) -> InstallStatus,
    onMoreClick: (CopyAppEntry) -> Unit,
    onSwitchClick: (CopyAppEntry) -> Unit,
    onIndicatorClick: () -> Unit
) {
    if (entries.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OledColors.PitchBlack),
            contentAlignment = Alignment.Center
        ) {
            Text("Loading...", color = OledColors.TextSecondary)
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { entries.size })

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledColors.PitchBlack)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val entry = entries[page]
            val isSystem = entry.id == "system_launcher"
            val status = getEntryStatus(entry)

            Box(modifier = Modifier.fillMaxSize()) {
                // Full-screen OS background image/artwork
                OsBackgroundArtwork(
                    entryId = entry.id,
                    modifier = Modifier.fillMaxSize()
                )

                // Top & bottom scrim for clean readability without hiding status bar
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.55f),
                                0.25f to Color.Transparent,
                                0.55f to Color.Black.copy(alpha = 0.35f),
                                1.0f to OledColors.PitchBlack
                            )
                        )
                )

                // Bottom bold OS name + More / Switch button
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = entry.type,
                            style = MaterialTheme.typography.labelLarge,
                            color = OledColors.TextSecondary
                        )
                        StatusBadge(status = status)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = OledColors.TextPrimary
                    )

                    if (isSystem) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Active: $activeLauncher",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OledColors.TextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    if (isSystem) {
                        Button(
                            onClick = { onSwitchClick(entry) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OledColors.TextPrimary,
                                contentColor = OledColors.PitchBlack
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Switch", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Button(
                            onClick = { onMoreClick(entry) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OledColors.TextPrimary,
                                contentColor = OledColors.PitchBlack
                            )
                        ) {
                            Text("More", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Top overlay moved cleanly below the status bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HomeSwap",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = OledColors.TextPrimary
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onIndicatorClick)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(entries.size) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (selected) 20.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (selected) OledColors.TextPrimary else OledColors.TextMuted)
                    )
                }
            }
        }
    }
}

@Composable
private fun AllLaunchersListScreen(
    entries: List<CopyAppEntry>,
    activeLauncher: String,
    getEntryStatus: (CopyAppEntry) -> InstallStatus,
    onBack: () -> Unit,
    onSelectEntry: (CopyAppEntry) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledColors.PitchBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = OledColors.TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "All Launchers",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = OledColors.TextPrimary
                )
                Text(
                    text = "Active: $activeLauncher",
                    style = MaterialTheme.typography.labelSmall,
                    color = OledColors.TextSecondary
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(entries, key = { it.id }) { entry ->
                val status = getEntryStatus(entry)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectEntry(entry) },
                    shape = RoundedCornerShape(16.dp),
                    color = OledColors.SurfaceCard,
                    border = BorderStroke(1.dp, OledColors.HairlineBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OsBackgroundArtwork(
                            entryId = entry.id,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, OledColors.HairlineBorder, RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.type,
                                style = MaterialTheme.typography.labelSmall,
                                color = OledColors.TextSecondary
                            )
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = OledColors.TextPrimary
                            )
                            if (entry.packageName.isNotBlank()) {
                                Text(
                                    text = entry.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OledColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusBadge(status = status)
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadDisclaimerFlowScreen(
    entry: CopyAppEntry,
    onCancel: () -> Unit,
    onContinue: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }

    val titles = listOf(
        "Simple Clone Launcher",
        "Experimental Software",
        "Extra Apps & Widgets"
    )
    val bodies = listOf(
        "${entry.name} is a simple clone built to mimic the look and feel of the original OS. It is not the actual official launcher.",
        "This app is still experimental. You are responsible for any damage or issues on your device, even though there shouldn't be any.",
        "For a better experience, this is just the launcher. You can download official APKs from the internet for OS-exclusive apps, widgets (such as Now Playing), and other features — again at your own risk."
    )
    val icons = listOf(
        Icons.Filled.Info,
        Icons.Filled.Warning,
        Icons.Filled.Menu
    )

    BackHandler {
        if (step > 0) step -= 1 else onCancel()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledColors.PitchBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { if (step > 0) step -= 1 else onCancel() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = OledColors.TextPrimary
                )
            }
            Text(
                text = "${step + 1} / 3",
                style = MaterialTheme.typography.labelLarge,
                color = OledColors.TextSecondary
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = OledColors.SurfaceCard,
            border = BorderStroke(1.dp, OledColors.HairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(OledColors.SurfaceElevated)
                        .border(1.dp, OledColors.HairlineBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icons[step],
                        contentDescription = null,
                        tint = if (step == 1) OledColors.WarningAmber else OledColors.TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = titles[step],
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = OledColors.TextPrimary
                )

                Text(
                    text = bodies[step],
                    style = MaterialTheme.typography.bodyLarge,
                    color = OledColors.TextSecondary
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                repeat(3) { index ->
                    val selected = step == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(6.dp)
                            .width(if (selected) 24.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (selected) OledColors.TextPrimary else OledColors.TextMuted)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, OledColors.HairlineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OledColors.TextPrimary)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        if (step < 2) step += 1 else onContinue()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OledColors.TextPrimary,
                        contentColor = OledColors.PitchBlack
                    )
                ) {
                    Text(
                        text = if (step < 2) "Next" else "Download",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun FullscreenLauncherInfoScreen(
    entry: CopyAppEntry,
    status: InstallStatus,
    onBack: () -> Unit,
    onDownloadClick: () -> Unit,
    onSwitchClick: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(OledColors.PitchBlack)
    ) {
        val headerHeight = maxHeight * 0.34f

        Column(modifier = Modifier.fillMaxSize()) {
            // Top ~1/3 screen: blurred OS background image fading down into black + Back + Bold Name
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerHeight)
            ) {
                val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Modifier.blur(8.dp)
                } else {
                    Modifier
                }

                OsBackgroundArtwork(
                    entryId = entry.id,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(blurModifier)
                )

                // Pretty fade down into OLED pitch black
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.45f),
                                0.5f to Color.Black.copy(alpha = 0.65f),
                                1.0f to OledColors.PitchBlack
                            )
                        )
                )

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = OledColors.TextPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = entry.type,
                            style = MaterialTheme.typography.labelMedium,
                            color = OledColors.TextSecondary
                        )
                        StatusBadge(status = status)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = OledColors.TextPrimary
                    )
                }
            }

            // Middle scrollable info text
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = OledColors.SurfaceCard,
                    border = BorderStroke(1.dp, OledColors.HairlineBorder)
                ) {
                    MarkdownText(
                        markdown = entry.description,
                        modifier = Modifier.padding(16.dp)
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = OledColors.SurfaceCard,
                    border = BorderStroke(1.dp, OledColors.HairlineBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Browser Link",
                            style = MaterialTheme.typography.labelSmall,
                            color = OledColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = entry.link,
                            style = MaterialTheme.typography.bodySmall,
                            color = OledColors.TextMuted
                        )
                    }
                }
            }

            // Bottom bar: Download + Switch always visible without scrolling
            Surface(
                color = OledColors.PitchBlack,
                border = BorderStroke(1.dp, OledColors.HairlineBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDownloadClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, OledColors.HairlineBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = OledColors.TextPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download", fontWeight = FontWeight.Medium)
                    }

                    Button(
                        onClick = onSwitchClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OledColors.TextPrimary,
                            contentColor = OledColors.PitchBlack
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Switch", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchLauncherDialog(
    targetEntry: CopyAppEntry,
    onDismiss: () -> Unit,
    onOpenTarget: () -> Unit,
    onSetAsDefault: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OledColors.SurfaceCard,
        titleContentColor = OledColors.TextPrimary,
        textContentColor = OledColors.TextSecondary,
        title = {
            Text(targetEntry.name, fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenTarget,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, OledColors.HairlineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = OledColors.TextPrimary)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open", fontWeight = FontWeight.Medium)
                }

                Button(
                    onClick = onSetAsDefault,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OledColors.TextPrimary,
                        contentColor = OledColors.PitchBlack
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Set as Default", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = OledColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun OsBackgroundArtwork(
    entryId: String,
    modifier: Modifier = Modifier
) {
    // Placeholder full-bleed OS artwork until custom images are provided
    Box(
        modifier = modifier.background(
            when (entryId) {
                "nothing_os" -> Color(0xFF101012)
                "pixel_os" -> Color(0xFF0E141B)
                else -> Color(0xFF121214)
            }
        ),
        contentAlignment = Alignment.Center
    ) {
        when (entryId) {
            "nothing_os" -> {
                Image(
                    painter = painterResource(id = R.drawable.bg_nothing_os),
                    contentDescription = "Nothing OS Preview",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )
            }
            "pixel_os" -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(Color(0xFF283548))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        repeat(4) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (idx == 0) Color(0xFF4285F4).copy(alpha = 0.8f)
                                        else Color(0xFF2A3644)
                                    )
                            )
                        }
                    }
                }
            }
            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        repeat(2) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(OledColors.SurfaceElevated)
                                    .border(1.dp, OledColors.HairlineBorder, RoundedCornerShape(16.dp))
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        repeat(2) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(OledColors.SurfaceCard)
                                    .border(1.dp, OledColors.HairlineBorder, RoundedCornerShape(16.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: InstallStatus) {
    val (label, textColor) = when (status) {
        InstallStatus.ACTIVE_DEFAULT -> "Active Default" to OledColors.StatusActive
        InstallStatus.INSTALLED -> "Installed" to OledColors.StatusInstalled
        InstallStatus.NOT_INSTALLED -> "Not Installed" to OledColors.StatusNotInstalled
    }
    Box(
        modifier = Modifier
            .border(1.dp, OledColors.HairlineBorder, RoundedCornerShape(6.dp))
            .background(OledColors.SurfaceElevated, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Medium
        )
    }
}
