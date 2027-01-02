package com.pk3ju.nothinglauncher.ui.screens

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.pk3ju.nothinglauncher.data.LauncherPrefs
import com.pk3ju.nothinglauncher.data.LauncherSettings
import com.pk3ju.nothinglauncher.ui.theme.NothingDotFont
import com.pk3ju.nothinglauncher.ui.theme.NothingPalette
import com.pk3ju.nothinglauncher.ui.theme.NothingSansFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class DevicePhotoThumb(
    val uri: Uri,
    val bitmap: Bitmap
)

private fun mediaPermissionName(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

private fun hasMediaPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, mediaPermissionName()) == PackageManager.PERMISSION_GRANTED

object DeviceMediaCache {
    @Volatile
    var cachedPhotos: List<DevicePhotoThumb>? = null

    suspend fun getOrLoad(context: Context, limit: Int = 32, forceRefresh: Boolean = false): List<DevicePhotoThumb> {
        if (!hasMediaPermission(context)) return emptyList()
        val existing = cachedPhotos
        if (!forceRefresh && existing != null) return existing
        val loaded = loadDeviceMediaPhotos(context, limit = limit)
        cachedPhotos = loaded
        return loaded
    }
}

private suspend fun loadDeviceMediaPhotos(context: Context, limit: Int = 32): List<DevicePhotoThumb> =
    withContext(Dispatchers.IO) {
        if (!hasMediaPermission(context)) return@withContext emptyList()
        val out = mutableListOf<DevicePhotoThumb>()
        val proj = arrayOf(MediaStore.Images.Media._ID)
        val sort = "${MediaStore.Images.Media.DATE_ADDED} DESC"
        try {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                proj,
                null,
                null,
                sort
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                while (cursor.moveToNext() && out.size < limit) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    val bmp = try {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                            BitmapFactory.decodeStream(stream, null, opts)
                        }
                    } catch (_: Exception) {
                        null
                    }
                    if (bmp != null) out.add(DevicePhotoThumb(uri, bmp))
                }
            }
        } catch (_: Exception) {
        }
        out
    }

private suspend fun applyDeviceUriWallpaper(context: Context, uri: Uri, prefs: LauncherPrefs) {
    val savedPath = withContext(Dispatchers.IO) {
        try {
            context.filesDir.listFiles()?.forEach { file ->
                if (file.name.startsWith("launcher_bg_")) file.delete()
            }
            val outFile = File(context.filesDir, "launcher_bg_${System.currentTimeMillis()}.img")
            context.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            if (outFile.exists() && outFile.length() > 0L) outFile.absolutePath else null
        } catch (_: Exception) {
            null
        }
    }
    if (savedPath != null) {
        prefs.setCustomWallpaperPath(savedPath)
        prefs.setWallpaperPreset(LauncherPrefs.WALLPAPER_CUSTOM)
        prefs.setWallpaperTransform(1f, 0f, 0f)
    }
}

/**
 * Nothing OS Customisation Hub ("Home screen" screen):
 * - Pure #000000 background.
 * - Top bar: Back arrow (left), "Home screen" (center). (No Dark/Light switcher icon.)
 * - Live Preview Carousel: Centered 9:19.5 phone frame with realistic widgets/icons + subtle edge peeks.
 * - 3 Circular Action Buttons: Colours, Icon Pack, Layout + 2-dot indicator.
 * - Bottom Wallpaper Picker Card: System wallpaper (live preview) + Library/Pick tile (+ device photos if allowed) + "More wallpapers".
 */
@Composable
fun CustomisationHubOverlay(
    settings: LauncherSettings,
    prefs: LauncherPrefs,
    customBitmap: Bitmap?,
    onOpenWallpaperStudio: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenLayoutSettings: () -> Unit = {},
    onPickCustomPhoto: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mediaGranted by remember { mutableStateOf(hasMediaPermission(context)) }
    val sysBitmap = rememberSystemWallpaperBitmap(mediaGranted)

    var showMoreWallpapers by remember { mutableStateOf(false) }
    var showIconPackSelector by remember { mutableStateOf(false) }
    var mediaReloadNonce by remember { mutableIntStateOf(0) }
    var devicePhotos by remember { mutableStateOf(DeviceMediaCache.cachedPhotos.orEmpty()) }

    LaunchedEffect(mediaGranted, mediaReloadNonce) {
        if (mediaGranted) {
            devicePhotos = DeviceMediaCache.getOrLoad(context, limit = 32, forceRefresh = mediaReloadNonce > 0)
        }
    }

    val mediaPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        mediaGranted = granted || hasMediaPermission(context)
        if (mediaGranted) mediaReloadNonce++
    }

    BackHandler {
        when {
            showIconPackSelector -> showIconPackSelector = false
            showMoreWallpapers -> showMoreWallpapers = false
            else -> onBack()
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            // 1. Top Bar (56dp height, 16dp horizontal padding — no theme switcher icon on top-right)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(24.dp)
                        .clickable(onClick = onBack)
                )
                Text(
                    text = "Home screen",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontFamily = NothingSansFont,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // 2. Live Preview Carousel
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp)
            ) {
                // Left adjacent page peek (~35% opacity)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = (-72).dp)
                        .height(256.dp)
                        .aspectRatio(9f / 19.5f)
                        .alpha(0.35f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, Color(0xFF333333), RoundedCornerShape(24.dp))
                ) {
                    BuiltInPresetThumbnail(LauncherPrefs.WALLPAPER_DOTS, customBitmap, sysBitmap)
                }

                // Right adjacent page peek (~35% opacity)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = 72.dp)
                        .height(256.dp)
                        .aspectRatio(9f / 19.5f)
                        .alpha(0.35f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, Color(0xFF333333), RoundedCornerShape(24.dp))
                ) {
                    BuiltInPresetThumbnail(LauncherPrefs.WALLPAPER_GLASS, customBitmap, sysBitmap)
                }

                // Center Active Home Screen Preview (9:19.5 phone frame)
                Box(
                    modifier = Modifier
                        .height(296.dp)
                        .aspectRatio(9f / 19.5f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, Color(0xFF333333), RoundedCornerShape(24.dp))
                ) {
                    HomeWallpaperPreviewBackdrop(
                        preset = settings.wallpaperPreset,
                        isLight = settings.isLightTheme,
                        customBitmap = customBitmap,
                        systemBitmap = sysBitmap,
                        atmosphere = settings.wallpaperAtmosphere,
                        glass = settings.wallpaperGlass,
                        wallpaperScale = settings.wallpaperScale,
                        wallpaperOffsetX = settings.wallpaperOffsetX,
                        wallpaperOffsetY = settings.wallpaperOffsetY
                    )
                    RealisticHomePreviewContent(settings = settings)
                }
            }

            // 3. 3 Circular Action Buttons Row (56dp circles, 26dp spacing) + 2-dot indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                HubCircleAction(
                    icon = Icons.Default.Contrast,
                    label = "Colours",
                    onClick = onOpenThemes
                )
                HubCircleAction(
                    icon = Icons.Default.Category,
                    label = "Icon Pack",
                    onClick = { showIconPackSelector = true }
                )
                HubCircleAction(
                    icon = Icons.Default.Tag,
                    label = "Layout",
                    onClick = onOpenLayoutSettings
                )
            }

            Spacer(Modifier.height(14.dp))

            // Small 2-dot page indicator centered below the 3 buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF555555))
                )
            }

            Spacer(Modifier.height(16.dp))

            // 4. Bottom Wallpaper Picker Card: System wallpaper + Library/Pick (+ device photos when allowed) + "More wallpapers"
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF161616))
                    .padding(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    // System wallpaper tile (live WallpaperManager preview)
                    val sysSelected = settings.wallpaperPreset == LauncherPrefs.WALLPAPER_SYSTEM
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .aspectRatio(0.55f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (sysSelected) 2.dp else 1.dp,
                                color = if (sysSelected) Color.White else Color(0xFF2C2C2C),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                prefs.setWallpaperPreset(LauncherPrefs.WALLPAPER_SYSTEM)
                                onOpenWallpaperStudio()
                            }
                    ) {
                        BuiltInPresetThumbnail(LauncherPrefs.WALLPAPER_SYSTEM, customBitmap, sysBitmap)
                        Text(
                            text = "System",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontFamily = NothingSansFont,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 6.dp)
                        )
                    }

                    // Library / Pick icon tile
                    val customSelected = settings.wallpaperPreset == LauncherPrefs.WALLPAPER_CUSTOM
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(74.dp)
                            .aspectRatio(0.55f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF242428))
                            .border(
                                width = if (customSelected) 2.dp else 1.dp,
                                color = if (customSelected) Color.White else Color(0xFF333338),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                onPickCustomPhoto()
                                onOpenWallpaperStudio()
                            }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.PhotoLibrary, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("Library", color = Color.White, fontSize = 10.sp, fontFamily = NothingSansFont)
                        }
                    }

                    // User's actual device pictures (shown when media permission granted)
                    devicePhotos.take(6).forEach { thumb ->
                        Box(
                            modifier = Modifier
                                .width(74.dp)
                                .aspectRatio(0.55f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, Color(0xFF2C2C2C), RoundedCornerShape(14.dp))
                                .clickable {
                                    scope.launch {
                                        applyDeviceUriWallpaper(context, thumb.uri, prefs)
                                        onOpenWallpaperStudio()
                                    }
                                }
                        ) {
                            Image(
                                bitmap = thumb.bitmap.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Bottom centered "More wallpapers" button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { showMoreWallpapers = true }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "More wallpapers",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontFamily = NothingSansFont,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Dedicated "More wallpapers" Picker Overlay
        AnimatedVisibility(
            visible = showMoreWallpapers,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f)) + slideInVertically(tween(220)) { it / 14 },
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.96f, animationSpec = tween(160)) + slideOutVertically(tween(160)) { it / 14 }
        ) {
            MoreWallpapersOverlay(
                settings = settings,
                customBitmap = customBitmap,
                sysBitmap = sysBitmap,
                mediaGranted = mediaGranted,
                devicePhotos = devicePhotos,
                onSelectPreset = { preset ->
                    prefs.setWallpaperPreset(preset)
                    showMoreWallpapers = false
                    onOpenWallpaperStudio()
                },
                onPickLibrary = {
                    showMoreWallpapers = false
                    onPickCustomPhoto()
                    onOpenWallpaperStudio()
                },
                onSelectDevicePhoto = { thumb ->
                    scope.launch {
                        applyDeviceUriWallpaper(context, thumb.uri, prefs)
                        showMoreWallpapers = false
                        onOpenWallpaperStudio()
                    }
                },
                onAllowMedia = {
                    mediaPermLauncher.launch(mediaPermissionName())
                },
                onBack = { showMoreWallpapers = false }
            )
        }

        // Dedicated Icon Pack Selector Screen
        AnimatedVisibility(
            visible = showIconPackSelector,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.85f)) + slideInVertically(tween(220)) { it / 14 },
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.96f, animationSpec = tween(160)) + slideOutVertically(tween(160)) { it / 14 }
        ) {
            IconPackSelectorOverlay(
                settings = settings,
                prefs = prefs,
                customBitmap = customBitmap,
                sysBitmap = sysBitmap,
                onBack = { showIconPackSelector = false }
            )
        }
    }
}

@Composable
private fun MoreWallpapersOverlay(
    settings: LauncherSettings,
    customBitmap: Bitmap?,
    sysBitmap: Bitmap?,
    mediaGranted: Boolean,
    devicePhotos: List<DevicePhotoThumb>,
    onSelectPreset: (String) -> Unit,
    onPickLibrary: () -> Unit,
    onSelectDevicePhoto: (DevicePhotoThumb) -> Unit,
    onAllowMedia: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(24.dp)
                        .clickable(onClick = onBack)
                )
                Text(
                    text = "More wallpapers",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontFamily = NothingSansFont,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(Modifier.height(12.dp))

            val builtIns = listOf(
                LauncherPrefs.WALLPAPER_SYSTEM to "System",
                LauncherPrefs.WALLPAPER_GLASS to "Nothing Glass",
                LauncherPrefs.WALLPAPER_DOTS to "Dot Matrix",
                LauncherPrefs.WALLPAPER_OLED to "Pure OLED"
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Library / Pick tile
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.58f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF1A1A1E))
                                .border(1.dp, Color(0xFF333338), RoundedCornerShape(16.dp))
                                .clickable(onClick = onPickLibrary)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, null, tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Pick photo", color = Color.White, fontSize = 11.sp, fontFamily = NothingSansFont)
                    }
                }

                // System + 3 Built-in wallpapers
                items(builtIns) { (key, title) ->
                    val selected = settings.wallpaperPreset == key
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.58f)
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color.White else Color(0xFF2C2C2C),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { onSelectPreset(key) }
                        ) {
                            BuiltInPresetThumbnail(key, customBitmap, sysBitmap)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = NothingSansFont,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Device pictures (when media permission is granted)
                items(devicePhotos) { thumb ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.58f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, Color(0xFF2C2C2C), RoundedCornerShape(16.dp))
                            .clickable { onSelectDevicePhoto(thumb) }
                    ) {
                        Image(
                            bitmap = thumb.bitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Bottom "Allow media" button/toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(if (mediaGranted) Color(0xFF1A1A1E) else Color.White)
                    .border(1.dp, Color(0xFF333338), CircleShape)
                    .clickable { if (!mediaGranted) onAllowMedia() }
                    .padding(vertical = 14.dp)
            ) {
                Icon(
                    imageVector = if (mediaGranted) Icons.Default.Check else Icons.Default.PermMedia,
                    contentDescription = null,
                    tint = if (mediaGranted) Color.White else Color.Black,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (mediaGranted) "Media access allowed (${devicePhotos.size} photos)" else "Allow media",
                    color = if (mediaGranted) Color.White else Color.Black,
                    fontSize = 14.sp,
                    fontFamily = NothingSansFont,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

/**
 * Dedicated Icon Pack Selector Screen:
 * - Top: Live preview of how icons look on the home screen.
 * - Bottom: 3 built-in icon pack options arranged side-by-side in a horizontal row,
 *   each as a rounded bubble/pill with an icon preview inside and label underneath (active gets crisp white outline).
 */
@Composable
fun IconPackSelectorOverlay(
    settings: LauncherSettings,
    prefs: LauncherPrefs,
    customBitmap: Bitmap?,
    sysBitmap: Bitmap?,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(24.dp)
                        .clickable(onClick = onBack)
                )
                Text(
                    text = "Icon pack",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontFamily = NothingSansFont,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(Modifier.weight(0.4f))

            // Top: Live preview of how icons look on the home screen
            Box(
                modifier = Modifier
                    .height(310.dp)
                    .aspectRatio(9f / 19.5f)
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.5.dp, Color(0xFF3A3A3E), RoundedCornerShape(26.dp))
            ) {
                HomeWallpaperPreviewBackdrop(
                    preset = settings.wallpaperPreset,
                    isLight = settings.isLightTheme,
                    customBitmap = customBitmap,
                    systemBitmap = sysBitmap,
                    atmosphere = settings.wallpaperAtmosphere,
                    glass = settings.wallpaperGlass,
                    wallpaperScale = settings.wallpaperScale,
                    wallpaperOffsetX = settings.wallpaperOffsetX,
                    wallpaperOffsetY = settings.wallpaperOffsetY
                )
                RealisticHomePreviewContent(settings = settings)
            }

            Spacer(Modifier.weight(0.6f))

            // Bottom: 3 built-in icon pack options side-by-side in a horizontal row
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp)
            ) {
                listOf(
                    Triple(LauncherPrefs.ICON_STYLE_SYSTEM, "Original", Color(0xFF4285F4)),
                    Triple(LauncherPrefs.ICON_STYLE_NOTHING_BW, "Nothing B&W", Color.White),
                    Triple(LauncherPrefs.ICON_STYLE_NOTHING_RED, "Nothing Red", NothingPalette.Red)
                ).forEach { (modeKey, label, dotColor) ->
                    val selected = settings.iconStyleMode == modeKey
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.94f else 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
                        label = "packScale"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) { prefs.setIconStyleMode(modeKey) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color(0xFF161618))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color.White else Color(0xFF2C2C2E),
                                    shape = RoundedCornerShape(24.dp)
                                )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (modeKey == LauncherPrefs.ICON_STYLE_SYSTEM) dotColor else Color(0xFF242428))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(if (modeKey == LauncherPrefs.ICON_STYLE_SYSTEM) Color.White else dotColor)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = label,
                            color = if (selected) Color.White else Color(0xFF8E8E93),
                            fontSize = 12.sp,
                            fontFamily = NothingSansFont,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubCircleAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "hubCircle"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color(0xFF1E1E1E))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontFamily = NothingSansFont
        )
    }
}

@Composable
private fun RealisticHomePreviewContent(settings: LauncherSettings) {
    val accent = when (settings.themeAccentColor) {
        LauncherPrefs.ACCENT_AMBER -> Color(0xFFF59E0B)
        LauncherPrefs.ACCENT_BLUE -> Color(0xFF3B82F6)
        else -> NothingPalette.Red
    }
    val widgetFill = when (settings.themeSurfaceStyle) {
        LauncherPrefs.THEME_STYLE_LUCENT -> if (settings.isLightTheme) Color(0xCCFFFFFF) else Color(0xC218181C)
        LauncherPrefs.THEME_STYLE_DYNAMIC -> if (settings.isLightTheme) Color(0xFFEAF0F6) else Color(0xFF1C232D)
        else -> if (settings.isLightTheme) Color(0xFFFFFFFF) else Color(0xFF1A1A1E)
    }
    val textMain = if (settings.isLightTheme) Color(0xFF111114) else Color.White
    val textMuted = if (settings.isLightTheme) Color(0xFF63636A) else Color(0xFF9E9EA6)
    val borderCol = if (settings.isLightTheme) Color(0x26000000) else Color(0x33FFFFFF)

    Column(
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
    ) {
        // Top mini widgets
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(widgetFill)
                        .border(0.75.dp, borderCol, RoundedCornerShape(14.dp))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("10:08", color = textMain, fontSize = 11.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
                        Text("SAT 2", color = textMuted, fontSize = 6.sp, fontFamily = NothingDotFont)
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(widgetFill)
                        .border(0.75.dp, borderCol, RoundedCornerShape(14.dp))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text("86%", color = textMain, fontSize = 9.sp, fontFamily = NothingDotFont)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(widgetFill)
                    .border(0.75.dp, borderCol, RoundedCornerShape(14.dp))
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("CLEAR", color = textMain, fontSize = 7.sp, fontFamily = NothingDotFont)
                    Text("12°", color = accent, fontSize = 9.sp, fontFamily = NothingDotFont, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Bottom dock icons + search pill
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                val sampleCols = listOf(Color(0xFF4285F4), Color(0xFF34A853), Color(0xFFFBBC05), Color(0xFFEA4335))
                repeat(4) { i ->
                    val isSys = settings.iconStyleMode == LauncherPrefs.ICON_STYLE_SYSTEM
                    val iconBg = if (isSys) sampleCols[i] else widgetFill
                    val dotCol = if (isSys) Color.White else if (i == 1 && settings.iconStyleMode == LauncherPrefs.ICON_STYLE_NOTHING_RED) accent else textMain
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(iconBg)
                            .border(0.5.dp, borderCol, CircleShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotCol)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(CircleShape)
                    .background(widgetFill)
                    .border(0.75.dp, borderCol, CircleShape)
                    .padding(horizontal = 7.dp)
            ) {
                Icon(Icons.Default.Search, null, tint = textMain, modifier = Modifier.size(10.dp))
                Spacer(Modifier.width(4.dp))
                Text("Search", color = textMuted, fontSize = 7.sp, fontFamily = NothingSansFont)
            }
        }
    }
}

@Composable
private fun BuiltInPresetThumbnail(
    presetKey: String,
    customBitmap: Bitmap?,
    systemBitmap: Bitmap? = null
) {
    when {
        presetKey == LauncherPrefs.WALLPAPER_CUSTOM && customBitmap != null -> {
            Image(
                bitmap = customBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        presetKey == LauncherPrefs.WALLPAPER_SYSTEM && systemBitmap != null -> {
            Image(
                bitmap = systemBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        presetKey == LauncherPrefs.WALLPAPER_GLASS -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF101824), Color(0xFF28466B), Color(0xFF0A0F17))))
            )
        }
        presetKey == LauncherPrefs.WALLPAPER_DOTS -> {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(Color(0xFF0D0D10))
                val step = 12.dp.toPx()
                var y = step
                while (y < size.height) {
                    var x = step
                    while (x < size.width) {
                        drawCircle(Color.White.copy(alpha = 0.22f), 1.2.dp.toPx(), Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
        }
        presetKey == LauncherPrefs.WALLPAPER_SYSTEM -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF1F242D), Color(0xFF14171D))))
            )
        }
        else -> {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF050507)))
        }
    }
}
