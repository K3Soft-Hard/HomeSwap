package org.homeswap.pixel.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BuiltInWallpaperPreset(
    val key: String,
    val label: String,
    val colors: List<Color>,
)

object WallpaperHelper {
    const val PRESET_PREFIX = "preset://"
    private const val OLD_WALLPAPER_FILENAME = "launcher_custom_wallpaper.jpg"
    private const val WALLPAPER_FILE_PREFIX = "launcher_wallpaper_"

    val BUILTIN_PRESETS: List<BuiltInWallpaperPreset> = listOf(
        BuiltInWallpaperPreset(
            key = "${PRESET_PREFIX}blue",
            label = "Blue",
            colors = listOf(Color(0xFF0D2B5C), Color(0xFF1557B0), Color(0xFF1E88E5), Color(0xFF0A2247)),
        ),
        BuiltInWallpaperPreset(
            key = "${PRESET_PREFIX}red",
            label = "Red",
            colors = listOf(Color(0xFF4A1014), Color(0xFF8E1F24), Color(0xFFC62828), Color(0xFF3A0D10)),
        ),
        BuiltInWallpaperPreset(
            key = "${PRESET_PREFIX}green",
            label = "Green",
            colors = listOf(Color(0xFF0E3320), Color(0xFF1B5E3A), Color(0xFF2E7D52), Color(0xFF0B2819)),
        ),
        BuiltInWallpaperPreset(
            key = "${PRESET_PREFIX}purple",
            label = "Purple",
            colors = listOf(Color(0xFF251547), Color(0xFF4A2C8A), Color(0xFF6A48B8), Color(0xFF1E1138)),
        ),
    )

    fun presetFor(path: String?): BuiltInWallpaperPreset? {
        if (path == null || !path.startsWith(PRESET_PREFIX)) return null
        return BUILTIN_PRESETS.firstOrNull { it.key == path }
    }

    suspend fun saveCustomWallpaperAsync(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        saveCustomWallpaper(context, uri)
    }

    fun saveCustomWallpaper(context: Context, uri: Uri): String? {
        return try {
            val cr = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val maxDim = 2048
            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > maxDim * 2 || (bounds.outHeight / sampleSize) > maxDim * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val raw = cr.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val rotationDeg = runCatching {
                cr.openInputStream(uri)?.use { stream ->
                    when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            }.getOrDefault(0f)

            val oriented = if (rotationDeg != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDeg) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                    if (it != raw) raw.recycle()
                }
            } else {
                raw
            }

            val scaled = if (oriented.width > maxDim || oriented.height > maxDim) {
                val scale = maxDim.toFloat() / maxOf(oriented.width, oriented.height).toFloat()
                Bitmap.createScaledBitmap(
                    oriented,
                    (oriented.width * scale).toInt().coerceAtLeast(1),
                    (oriented.height * scale).toInt().coerceAtLeast(1),
                    true,
                ).also {
                    if (it != oriented) oriented.recycle()
                }
            } else {
                oriented
            }

            // Delete old launcher-only wallpaper files so disk stays clean and path key is unique
            clearCustomWallpaper(context)

            val outFile = File(context.filesDir, "${WALLPAPER_FILE_PREFIX}${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            if (!scaled.isRecycled) scaled.recycle()
            outFile.absolutePath
        } catch (_: Throwable) {
            null
        }
    }

    fun loadCustomWallpaper(path: String?): ImageBitmap? {
        if (path.isNullOrBlank() || path.startsWith(PRESET_PREFIX)) return null
        return try {
            val file = File(path)
            if (!file.exists()) return null
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    fun clearCustomWallpaper(context: Context) {
        try {
            File(context.filesDir, OLD_WALLPAPER_FILENAME).delete()
            context.filesDir.listFiles()?.forEach { f ->
                if (f.name.startsWith(WALLPAPER_FILE_PREFIX)) f.delete()
            }
        } catch (_: Throwable) {
        }
    }
}
