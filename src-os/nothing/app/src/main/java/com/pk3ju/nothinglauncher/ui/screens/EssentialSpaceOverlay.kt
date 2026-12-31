package com.pk3ju.nothinglauncher.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pk3ju.nothinglauncher.data.EssentialEntry
import com.pk3ju.nothinglauncher.data.EssentialItemKind
import com.pk3ju.nothinglauncher.data.EssentialSpaceRepository
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import com.pk3ju.nothinglauncher.ui.theme.NothingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class LibraryFilter { ALL, EVENT, TASK }

/**
 * 1-to-1 Nothing Essential Space UI with full interactivity:
 * - Tab 0 ("For you"): Events & Tasks with clickable ">" arrows that open the full filtered Library view.
 * - Tab 1 ("Library"): Clickable Collection cards (All / Events / Tasks) & 2-col Captures grid.
 * - Tab 2 ("Search"): Live search across Tasks, Events, and Captures.
 * - Clicking ANY picture, Event card, or Capture tile opens a full-resolution Entry Detail viewer
 *   with clickable URLs, mark-done toggle, and delete.
 */
@Composable
fun EssentialSpaceOverlay(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = NothingTheme.colors
    val scope = rememberCoroutineScope()

    val entries by EssentialSpaceRepository.entries.collectAsStateWithLifecycle()
    val isScanning by EssentialSpaceRepository.isScanning.collectAsStateWithLifecycle()

    var activeTab by remember { mutableIntStateOf(0) } // 0 = For you, 1 = Library, 2 = Search
    var libraryFilter by remember { mutableStateOf(LibraryFilter.ALL) }
    var fullCollectionFilter by remember { mutableStateOf<LibraryFilter?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedEntry by remember { mutableStateOf<EssentialEntry?>(null) }

    val mediaPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasMediaPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, mediaPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMediaPermission = granted
        if (granted) {
            scope.launch { EssentialSpaceRepository.scanDeviceScreenshots(context) }
        }
    }

    val singleImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch { EssentialSpaceRepository.analyzeSingleUri(context, uri) }
        }
    }

    LaunchedEffect(Unit) {
        EssentialSpaceRepository.ensureLoaded(context)
        if (hasMediaPermission) {
            EssentialSpaceRepository.scanDeviceScreenshots(context)
        }
    }

    BackHandler {
        when {
            selectedEntry != null -> selectedEntry = null
            fullCollectionFilter != null -> fullCollectionFilter = null
            activeTab == 2 -> activeTab = 0
            activeTab == 1 && libraryFilter != LibraryFilter.ALL -> libraryFilter = LibraryFilter.ALL
            else -> onBack()
        }
    }

    val events = remember(entries) { entries.filter { it.kind == EssentialItemKind.EVENT } }
    val tasks = remember(entries) { entries.filter { it.kind == EssentialItemKind.TASK } }
    val captures = remember(entries, libraryFilter) {
        when (libraryFilter) {
            LibraryFilter.ALL -> entries
            LibraryFilter.EVENT -> events
            LibraryFilter.TASK -> tasks
        }
    }

    val isTablet = LocalConfiguration.current.screenWidthDp >= 680
    val captureCols = if (isTablet) 3 else 2

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .padding(horizontal = if (isTablet) 44.dp else 20.dp)
        ) {
            if (activeTab == 2) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.onSurface,
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { activeTab = 0 }
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = "Search",
                        color = colors.onSurface,
                        fontSize = 20.sp,
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 2.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.surface)
                            .clickable {
                                if (hasMediaPermission) {
                                    scope.launch { EssentialSpaceRepository.scanDeviceScreenshots(context) }
                                } else {
                                    permLauncher.launch(mediaPermission)
                                }
                            }
                    ) {
                        Icon(
                            if (hasMediaPermission) Icons.Default.Refresh else Icons.Default.ImageSearch,
                            "Scan screenshots",
                            tint = colors.muted,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.surface)
                            .clickable { showAddDialog = true }
                    ) {
                        Icon(Icons.Default.Add, "Add capture", tint = colors.onSurface, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (!hasMediaPermission && activeTab != 2) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.surface)
                        .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(22.dp)) else Modifier)
                        .padding(12.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, null, tint = colors.red, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "On-device Screenshot AI",
                            color = colors.onSurface,
                            fontSize = 13.sp,
                            fontFamily = NothingSansFont,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Optionally scan screenshots locally for events & tasks",
                            color = colors.muted,
                            fontSize = 11.sp,
                            fontFamily = NothingSansFont
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.red)
                            .clickable { permLauncher.launch(mediaPermission) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("ALLOW", color = colors.onRed, fontSize = 10.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isScanning) {
                Text(
                    text = "ANALYZING SCREENSHOTS ON-DEVICE...",
                    color = colors.red,
                    fontSize = 10.sp,
                    fontFamily = NothingDotFont,
                    letterSpacing = 1.4.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            AnimatedContent(
                targetState = fullCollectionFilter to activeTab,
                transitionSpec = {
                    val forward = (targetState.first != null && initialState.first == null) ||
                        (targetState.second > initialState.second)
                    (slideInHorizontally(animationSpec = tween(260)) { if (forward) it / 5 else -it / 5 } +
                        fadeIn(animationSpec = tween(220)))
                        .togetherWith(
                            slideOutHorizontally(animationSpec = tween(220)) { if (forward) -it / 6 else it / 6 } +
                                fadeOut(animationSpec = tween(180))
                        )
                },
                label = "essential_tab_transition",
                modifier = Modifier.weight(1f)
            ) { (fullFilter, tab) ->
                if (fullFilter != null) {
                    val fullItems = remember(entries, events, tasks, fullFilter) {
                        when (fullFilter) {
                            LibraryFilter.EVENT -> events
                            LibraryFilter.TASK -> tasks
                            LibraryFilter.ALL -> entries
                        }
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.onSurface,
                                modifier = Modifier
                                    .size(24.dp)
                                    .clickable { fullCollectionFilter = null }
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = when (fullFilter) {
                                    LibraryFilter.EVENT -> "ALL EVENTS (${events.size})"
                                    LibraryFilter.TASK -> "ALL TASKS (${tasks.size})"
                                    LibraryFilter.ALL -> "ALL CAPTURES (${entries.size})"
                                },
                                color = colors.onSurface,
                                fontSize = 16.sp,
                                fontFamily = NothingDotFont,
                                letterSpacing = 1.4.sp
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            listOf(
                                LibraryFilter.ALL to "ALL",
                                LibraryFilter.EVENT to "EVENTS",
                                LibraryFilter.TASK to "TASKS"
                            ).forEach { (filter, label) ->
                                val selected = fullFilter == filter
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) colors.red else colors.surface)
                                        .then(if (!selected && colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(16.dp)) else Modifier)
                                        .clickable { fullCollectionFilter = filter }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) colors.onRed else colors.muted,
                                        fontSize = 11.sp,
                                        fontFamily = NothingDotFont,
                                        letterSpacing = 1.sp
                                    )
                                }
                            }
                        }
                        if (fullItems.isEmpty()) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Text("Nothing in this collection yet.", color = colors.muted, fontSize = 14.sp, fontFamily = NothingSansFont)
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                when (fullFilter) {
                                    LibraryFilter.EVENT -> {
                                        items(fullItems, key = { it.id }) { ev ->
                                            EssentialEventCard(
                                                entry = ev,
                                                onClick = { selectedEntry = ev },
                                                onDelete = { EssentialSpaceRepository.deleteEntry(context, ev.id) }
                                            )
                                        }
                                    }
                                    LibraryFilter.TASK -> {
                                        items(fullItems, key = { it.id }) { task ->
                                            EssentialFlatTaskRow(
                                                entry = task,
                                                onToggle = { EssentialSpaceRepository.toggleTaskDone(context, task.id) },
                                                onOpen = { selectedEntry = task },
                                                onDelete = { EssentialSpaceRepository.deleteEntry(context, task.id) }
                                            )
                                        }
                                    }
                                    LibraryFilter.ALL -> {
                                        items(fullItems.chunked(captureCols)) { pair ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                                pair.forEach { entry ->
                                                    EssentialCaptureTile(
                                                        entry = entry,
                                                        modifier = Modifier.weight(1f),
                                                        onClick = { selectedEntry = entry },
                                                        onDelete = { EssentialSpaceRepository.deleteEntry(context, entry.id) }
                                                    )
                                                }
                                                repeat(captureCols - pair.size) { Spacer(Modifier.weight(1f)) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    when (tab) {
                        // TAB 0: FOR YOU
                        0 -> {
                            LazyColumn(
                                contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                        item {
                            val openTasks = tasks.count { !it.completed }
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = colors.onSurface.copy(alpha = 0.78f), fontWeight = FontWeight.Normal)) {
                                        append("You have ")
                                    }
                                    withStyle(SpanStyle(color = colors.onSurface, fontWeight = FontWeight.Bold)) {
                                        append("${events.size} events")
                                    }
                                    withStyle(SpanStyle(color = colors.onSurface.copy(alpha = 0.78f), fontWeight = FontWeight.Normal)) {
                                        append(" and\n")
                                    }
                                    withStyle(SpanStyle(color = colors.onSurface, fontWeight = FontWeight.Bold)) {
                                        append("$openTasks tasks")
                                    }
                                    withStyle(SpanStyle(color = colors.onSurface.copy(alpha = 0.78f), fontWeight = FontWeight.Normal)) {
                                        append(" today.")
                                    }
                                },
                                fontSize = 27.sp,
                                fontFamily = NothingSansFont,
                                lineHeight = 33.sp,
                                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                            )
                        }

                        if (events.isNotEmpty()) {
                            item {
                                EssentialSectionHeader("EVENTS") {
                                    fullCollectionFilter = LibraryFilter.EVENT
                                }
                            }
                            items(events.take(3), key = { it.id }) { ev ->
                                EssentialEventCard(
                                    entry = ev,
                                    onClick = { selectedEntry = ev },
                                    onDelete = { EssentialSpaceRepository.deleteEntry(context, ev.id) }
                                )
                            }
                        }

                        item {
                            EssentialSectionHeader("TASKS", modifier = Modifier.padding(top = 6.dp)) {
                                fullCollectionFilter = LibraryFilter.TASK
                            }
                        }

                        if (tasks.isEmpty()) {
                            item {
                                Text(
                                    text = "No tasks detected yet. Tap + or scan screenshots.",
                                    color = colors.muted,
                                    fontSize = 14.sp,
                                    fontFamily = NothingSansFont,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        } else {
                            items(tasks.take(6), key = { it.id }) { task ->
                                EssentialFlatTaskRow(
                                    entry = task,
                                    onToggle = { EssentialSpaceRepository.toggleTaskDone(context, task.id) },
                                    onOpen = { selectedEntry = task },
                                    onDelete = { EssentialSpaceRepository.deleteEntry(context, task.id) }
                                )
                            }
                        }
                    }
                }

                // TAB 1: LIBRARY (Filterable Collections + 2-col Captures)
                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = colors.onSurface.copy(alpha = 0.78f), fontWeight = FontWeight.Normal)) {
                                        append("You've captured ")
                                    }
                                    withStyle(SpanStyle(color = colors.onSurface, fontWeight = FontWeight.Bold)) {
                                        append("${events.size} events")
                                    }
                                    withStyle(SpanStyle(color = colors.onSurface.copy(alpha = 0.78f), fontWeight = FontWeight.Normal)) {
                                        append(" and ")
                                    }
                                    withStyle(SpanStyle(color = colors.onSurface, fontWeight = FontWeight.Bold)) {
                                        append("${entries.size} items")
                                    }
                                    withStyle(SpanStyle(color = colors.onSurface.copy(alpha = 0.78f), fontWeight = FontWeight.Normal)) {
                                        append(" this month!")
                                    }
                                },
                                fontSize = 27.sp,
                                fontFamily = NothingSansFont,
                                lineHeight = 33.sp,
                                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                            )
                        }

                        item {
                            EssentialSectionHeader("COLLECTIONS") {
                                fullCollectionFilter = LibraryFilter.ALL
                            }
                            Spacer(Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                item {
                                    EssentialCollectionCard(
                                        title = "Events",
                                        count = events.size,
                                        selected = libraryFilter == LibraryFilter.EVENT,
                                        thumbUri = events.firstOrNull { it.imageUri != null }?.imageUri,
                                        onClick = { libraryFilter = LibraryFilter.EVENT }
                                    )
                                }
                                item {
                                    EssentialCollectionCard(
                                        title = "Tasks",
                                        count = tasks.size,
                                        selected = libraryFilter == LibraryFilter.TASK,
                                        thumbUri = tasks.firstOrNull { it.imageUri != null }?.imageUri,
                                        onClick = { libraryFilter = LibraryFilter.TASK }
                                    )
                                }
                                item {
                                    EssentialCollectionCard(
                                        title = "All captures",
                                        count = entries.size,
                                        selected = libraryFilter == LibraryFilter.ALL,
                                        thumbUri = entries.firstOrNull { it.imageUri != null }?.imageUri,
                                        onClick = { libraryFilter = LibraryFilter.ALL }
                                    )
                                }
                            }
                        }

                        item {
                            val headerLabel = when (libraryFilter) {
                                LibraryFilter.EVENT -> "ALL EVENTS"
                                LibraryFilter.TASK -> "ALL TASKS"
                                LibraryFilter.ALL -> "CAPTURES"
                            }
                            EssentialSectionHeader(headerLabel, modifier = Modifier.padding(top = 8.dp)) {
                                fullCollectionFilter = libraryFilter
                            }
                        }

                        if (captures.isEmpty()) {
                            item {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp)
                                ) {
                                    Text("No captures in this collection yet", color = colors.muted, fontSize = 14.sp, fontFamily = NothingSansFont)
                                    Spacer(Modifier.height(10.dp))
                                    TextButton(onClick = {
                                        try {
                                            singleImagePicker.launch(arrayOf("image/*"))
                                        } catch (_: Exception) {
                                        }
                                    }) {
                                        Text("PICK A SCREENSHOT TO ANALYZE", color = colors.red, fontFamily = NothingDotFont, fontSize = 11.sp)
                                    }
                                }
                            }
                        } else {
                            items(captures.chunked(captureCols)) { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { entry ->
                                        EssentialCaptureTile(
                                            entry = entry,
                                            modifier = Modifier.weight(1f),
                                            onClick = { selectedEntry = entry },
                                            onDelete = { EssentialSpaceRepository.deleteEntry(context, entry.id) }
                                        )
                                    }
                                    repeat(captureCols - pair.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }

                // TAB 2: SEARCH
                2 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                    val q = searchQuery.trim()
                    val matchedTasks = remember(tasks, q) {
                        if (q.isEmpty()) tasks.take(5)
                        else tasks.filter {
                            it.title.contains(q, ignoreCase = true) ||
                                (it.dateLabel?.contains(q, ignoreCase = true) == true)
                        }
                    }
                    val matchedCaptures = remember(entries, q) {
                        val base = if (q.isEmpty()) entries else entries.filter {
                            it.title.contains(q, ignoreCase = true) ||
                                it.body.contains(q, ignoreCase = true) ||
                                (it.locationLabel?.contains(q, ignoreCase = true) == true)
                        }
                        base.take(12)
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(top = 6.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (matchedTasks.isNotEmpty()) {
                            item {
                                Text("TASKS", color = colors.muted, fontSize = 11.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
                                Spacer(Modifier.height(8.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(colors.surface)
                                        .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(22.dp)) else Modifier)
                                ) {
                                    matchedTasks.forEachIndexed { idx, task ->
                                        if (idx > 0) {
                                            HorizontalDivider(color = colors.hairline, modifier = Modifier.padding(horizontal = 16.dp))
                                        }
                                        EssentialFlatTaskRow(
                                            entry = task,
                                            onToggle = { EssentialSpaceRepository.toggleTaskDone(context, task.id) },
                                            onOpen = { selectedEntry = task },
                                            onDelete = { EssentialSpaceRepository.deleteEntry(context, task.id) },
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (matchedCaptures.isNotEmpty()) {
                            item {
                                Text("CAPTURES", color = colors.muted, fontSize = 11.sp, fontFamily = NothingDotFont, letterSpacing = 1.4.sp)
                            }
                            items(matchedCaptures.chunked(captureCols)) { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { entry ->
                                        EssentialCaptureTile(
                                            entry = entry,
                                            modifier = Modifier.weight(1f),
                                            onClick = { selectedEntry = entry },
                                            onDelete = { EssentialSpaceRepository.deleteEntry(context, entry.id) }
                                        )
                                    }
                                    repeat(captureCols - pair.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }

                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        cursorBrush = SolidColor(colors.red),
                        textStyle = TextStyle(color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .height(50.dp)
                            .clip(RoundedCornerShape(25.dp))
                            .background(colors.surfaceElevated)
                            .padding(horizontal = 16.dp),
                        decorationBox = { inner ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize()) {
                                Icon(Icons.Default.Search, null, tint = colors.muted, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(10.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) Text("Search", color = colors.muted, fontSize = 15.sp, fontFamily = NothingSansFont)
                                    inner()
                                }
                            }
                        }
                    )
                    }
                    }
                }
            }
        }
        }

        // Bottom Floating Essential Bar
        if (activeTab != 2 && fullCollectionFilter == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .systemBarsPadding()
                    .padding(bottom = 16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, CircleShape) else Modifier)
                        .clickable { onBack() }
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Exit Essential Space", tint = colors.onSurface, modifier = Modifier.size(20.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(28.dp))
                        .background(colors.surface)
                        .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(28.dp)) else Modifier)
                        .padding(5.dp)
                ) {
                    EssentialTabPill(
                        label = "For you",
                        selected = activeTab == 0,
                        isForYouIcon = true,
                        onClick = { activeTab = 0 }
                    )
                    Spacer(Modifier.width(4.dp))
                    EssentialTabPill(
                        label = "Library",
                        selected = activeTab == 1,
                        isForYouIcon = false,
                        onClick = { activeTab = 1 }
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, CircleShape) else Modifier)
                        .clickable { activeTab = 2 }
                ) {
                    Icon(Icons.Default.Search, "Search", tint = colors.onSurface, modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    // Full-Resolution Entry / Screenshot Viewer Dialog
    selectedEntry?.let { entry ->
        EssentialEntryDetailDialog(
            entry = entry,
            onToggleDone = {
                EssentialSpaceRepository.toggleTaskDone(context, entry.id)
                selectedEntry = entry.copy(completed = !entry.completed)
            },
            onDelete = {
                EssentialSpaceRepository.deleteEntry(context, entry.id)
                selectedEntry = null
            },
            onDismiss = { selectedEntry = null }
        )
    }

    if (showAddDialog) {
        var noteText by remember { mutableStateOf("") }
        var isEventKind by remember { mutableStateOf(false) }
        Dialog(onDismissRequest = { showAddDialog = false }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colors.surface,
                modifier = Modifier.fillMaxWidth().border(1.dp, colors.hairline, RoundedCornerShape(26.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("NEW CAPTURE", color = colors.onSurface, fontSize = 16.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(false to "Task", true to "Event").forEach { (ev, label) ->
                            val active = isEventKind == ev
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) colors.red else colors.surfaceElevated)
                                    .clickable { isEventKind = ev }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(label, color = if (active) colors.onRed else colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    BasicTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        cursorBrush = SolidColor(colors.red),
                        textStyle = TextStyle(color = colors.onSurface, fontSize = 14.sp, fontFamily = NothingSansFont),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceElevated)
                            .padding(12.dp),
                        decorationBox = { inner ->
                            if (noteText.isEmpty()) Text("Type task or event (e.g. Meeting 14:30 Friday)...", color = colors.muted, fontSize = 13.sp)
                            inner()
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceElevated)
                            .clickable {
                                showAddDialog = false
                                try {
                                    singleImagePicker.launch(arrayOf("image/*"))
                                } catch (_: Exception) {
                                }
                            }
                            .padding(vertical = 10.dp)
                    ) {
                        Text("Or pick a screenshot to analyze with AI OCR", color = colors.onSurface, fontSize = 12.sp, fontFamily = NothingSansFont)
                    }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { showAddDialog = false }) { Text("Cancel", color = colors.muted) }
                        TextButton(onClick = {
                            EssentialSpaceRepository.addManualEntry(
                                context,
                                noteText,
                                if (isEventKind) EssentialItemKind.EVENT else EssentialItemKind.TASK
                            )
                            showAddDialog = false
                        }) { Text("Save", color = colors.red, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EssentialEntryDetailDialog(
    entry: EssentialEntry,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = NothingTheme.colors
    val context = LocalContext.current
    var fullBitmap by remember(entry.imageUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(entry.imageUri) {
        val uriStr = entry.imageUri ?: return@LaunchedEffect
        fullBitmap = withContext(Dispatchers.IO) {
            EssentialSpaceRepository.decodeScaledBitmap(context, Uri.parse(uriStr), 1280)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.hairline, RoundedCornerShape(26.dp))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = entry.kind.name,
                        color = colors.red,
                        fontSize = 11.sp,
                        fontFamily = NothingDotFont,
                        letterSpacing = 1.4.sp
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = colors.muted,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable(onClick = onDismiss)
                    )
                }

                if (fullBitmap != null) {
                    Spacer(Modifier.height(12.dp))
                    Image(
                        bitmap = fullBitmap!!.asImageBitmap(),
                        contentDescription = entry.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.background)
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = entry.title,
                    color = colors.onSurface,
                    fontSize = 19.sp,
                    fontFamily = NothingSansFont,
                    fontWeight = FontWeight.SemiBold
                )
                if (entry.body.isNotBlank() && entry.body != entry.title) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = entry.body,
                        color = colors.muted,
                        fontSize = 14.sp,
                        fontFamily = NothingSansFont
                    )
                }

                entry.dateLabel?.let { d ->
                    Spacer(Modifier.height(10.dp))
                    EssentialMetaChip(Icons.Default.CalendarToday, d)
                }
                entry.locationLabel?.let { loc ->
                    Spacer(Modifier.height(6.dp))
                    EssentialMetaChip(Icons.Default.LocationOn, loc)
                }
                entry.urlLabel?.let { u ->
                    Spacer(Modifier.height(6.dp))
                    Box(modifier = Modifier.clickable {
                        val fullUrl = if (u.startsWith("http")) u else "https://$u"
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fullUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }) {
                        EssentialMetaChip(Icons.Default.Language, u)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(onClick = onToggleDone) {
                        Text(
                            text = if (entry.completed) "Mark open" else "Mark done",
                            color = colors.onSurface,
                            fontFamily = NothingSansFont
                        )
                    }
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = colors.red, fontFamily = NothingSansFont)
                    }
                }
            }
        }
    }
}

@Composable
private fun EssentialSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = NothingTheme.colors
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
    ) {
        Text(
            text = title,
            color = colors.muted,
            fontSize = 11.sp,
            fontFamily = NothingDotFont,
            letterSpacing = 1.4.sp
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Show all $title",
            tint = colors.muted,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun EssentialTabPill(
    label: String,
    selected: Boolean,
    isForYouIcon: Boolean,
    onClick: () -> Unit
) {
    val colors = NothingTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(if (selected) colors.surfaceElevated else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = if (selected) 16.dp else 14.dp, vertical = 10.dp)
    ) {
        Canvas(modifier = Modifier.size(14.dp)) {
            val dotColor = if (selected) colors.onSurface else colors.muted
            val r = 1.6.dp.toPx()
            if (isForYouIcon) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawCircle(dotColor, r, Offset(cx, cy - 4.dp.toPx()))
                drawCircle(dotColor, r, Offset(cx - 4.dp.toPx(), cy))
                drawCircle(dotColor, r, Offset(cx + 4.dp.toPx(), cy))
                drawCircle(dotColor, r, Offset(cx, cy + 4.dp.toPx()))
            } else {
                drawCircle(dotColor, r, Offset(3.dp.toPx(), 4.dp.toPx()))
                drawCircle(dotColor, r, Offset(9.dp.toPx(), 4.dp.toPx()))
                drawCircle(dotColor, r, Offset(6.dp.toPx(), 10.dp.toPx()))
                drawCircle(dotColor, r, Offset(11.dp.toPx(), 10.dp.toPx()))
            }
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                color = colors.onSurface,
                fontSize = 13.sp,
                fontFamily = NothingSansFont,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun EssentialCollectionCard(
    title: String,
    count: Int,
    selected: Boolean,
    thumbUri: String?,
    onClick: () -> Unit
) {
    val colors = NothingTheme.colors
    val context = LocalContext.current
    var thumb by remember(thumbUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(thumbUri) {
        if (thumbUri == null) return@LaunchedEffect
        thumb = withContext(Dispatchers.IO) {
            EssentialSpaceRepository.decodeScaledBitmap(context, Uri.parse(thumbUri), 240)
        }
    }

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .width(172.dp)
            .height(92.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .then(
                when {
                    selected -> Modifier.border(1.5.dp, colors.red, RoundedCornerShape(20.dp))
                    colors.isLight -> Modifier.border(1.dp, colors.hairline, RoundedCornerShape(20.dp))
                    else -> Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.weight(1f).fillMaxSize()
        ) {
            Text(count.toString(), color = if (selected) colors.red else colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
            Text(title, color = colors.onSurface, fontSize = 15.sp, fontFamily = NothingSansFont, fontWeight = FontWeight.Medium, maxLines = 1)
        }
        if (thumb != null) {
            Spacer(Modifier.width(8.dp))
            Image(
                bitmap = thumb!!.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 56.dp, height = 68.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        }
    }
}

@Composable
private fun EssentialEventCard(
    entry: EssentialEntry,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = NothingTheme.colors
    val context = LocalContext.current
    var thumb by remember(entry.imageUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(entry.imageUri) {
        val uriStr = entry.imageUri ?: return@LaunchedEffect
        thumb = withContext(Dispatchers.IO) {
            EssentialSpaceRepository.decodeScaledBitmap(context, Uri.parse(uriStr), 360)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(24.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                color = colors.onSurface,
                fontSize = 16.sp,
                fontFamily = NothingSansFont,
                fontWeight = FontWeight.Medium,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            entry.dateLabel?.let { d ->
                EssentialMetaChip(Icons.Default.CalendarToday, d)
                Spacer(Modifier.height(6.dp))
            }
            entry.locationLabel?.let { loc ->
                EssentialMetaChip(Icons.Default.LocationOn, loc)
                Spacer(Modifier.height(6.dp))
            }
            entry.urlLabel?.let { u ->
                EssentialMetaChip(Icons.Default.Language, u)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.SpaceBetween) {
            if (thumb != null) {
                Image(
                    bitmap = thumb!!.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 104.dp, height = 142.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }
            Spacer(Modifier.height(6.dp))
            Icon(
                Icons.Default.DeleteOutline,
                "Delete",
                tint = colors.muted,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onDelete() }
            )
        }
    }
}

@Composable
private fun EssentialMetaChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val colors = NothingTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Icon(icon, null, tint = colors.muted, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(7.dp))
        Text(text, color = colors.onSurface, fontSize = 11.sp, fontFamily = NothingSansFont, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun EssentialFlatTaskRow(
    entry: EssentialEntry,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NothingTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpen)
            .padding(vertical = 9.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (entry.completed) colors.red else Color.Transparent)
                .border(1.5.dp, if (entry.completed) colors.red else colors.muted, CircleShape)
                .clickable(onClick = onToggle)
        ) {
            if (entry.completed) {
                Icon(Icons.Default.Check, null, tint = colors.onRed, modifier = Modifier.size(13.dp))
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                color = if (entry.completed) colors.muted else colors.onSurface,
                fontSize = 15.sp,
                fontFamily = NothingSansFont,
                textDecoration = if (entry.completed) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            entry.dateLabel?.let { d ->
                Spacer(Modifier.height(2.dp))
                Text(d, color = colors.muted, fontSize = 12.sp, fontFamily = NothingSansFont)
            }
        }
        Icon(
            Icons.Default.DeleteOutline,
            "Delete",
            tint = colors.muted.copy(alpha = 0.55f),
            modifier = Modifier
                .size(17.dp)
                .clickable { onDelete() }
        )
    }
}

@Composable
private fun EssentialCaptureTile(
    entry: EssentialEntry,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = NothingTheme.colors
    val context = LocalContext.current
    var thumb by remember(entry.imageUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(entry.imageUri) {
        val uriStr = entry.imageUri ?: return@LaunchedEffect
        thumb = withContext(Dispatchers.IO) {
            EssentialSpaceRepository.decodeScaledBitmap(context, Uri.parse(uriStr), 360)
        }
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .then(if (colors.isLight) Modifier.border(1.dp, colors.hairline, RoundedCornerShape(20.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = entry.title,
            color = colors.onSurface,
            fontSize = 13.sp,
            fontFamily = NothingSansFont,
            fontWeight = FontWeight.Medium,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        if (entry.body.isNotBlank() && entry.body != entry.title && thumb == null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = entry.body,
                color = colors.muted,
                fontSize = 12.sp,
                fontFamily = NothingSansFont,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }
        entry.urlLabel?.let { url ->
            Spacer(Modifier.height(6.dp))
            EssentialMetaChip(Icons.Default.Language, url)
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(entry.kind.name, color = colors.red, fontSize = 9.sp, fontFamily = NothingDotFont)
            Icon(Icons.Default.DeleteOutline, "Delete", tint = colors.muted, modifier = Modifier.size(16.dp).clickable { onDelete() })
        }
    }
}
