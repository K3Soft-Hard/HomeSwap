package com.pk3ju.nothinglauncher.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.coroutines.resume

enum class EssentialItemKind { EVENT, TASK, CAPTURE }

data class EssentialEntry(
    val id: String = UUID.randomUUID().toString(),
    val kind: EssentialItemKind,
    val title: String,
    val body: String,
    val dateLabel: String? = null,
    val locationLabel: String? = null,
    val urlLabel: String? = null,
    val imageUri: String? = null,
    val completed: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

/**
 * 100% Local On-Device AI OCR & Screenshot Intelligence engine for Essential Space:
 * - Optionally scans device Screenshots via MediaStore when the user grants media permission.
 * - Uses on-device OCR + smart local NLP heuristics to filter UI noise and extract
 *   Events (date/time/location/link), Tasks (action items & deadlines), and Captures.
 */
object EssentialSpaceRepository {
    private const val PREFS_NAME = "nothing_essential_space_prefs"
    private const val KEY_ENTRIES = "entries_json"
    private const val KEY_SCANNED_URIS = "scanned_uris"

    private val _entries = MutableStateFlow<List<EssentialEntry>>(emptyList())
    val entries: StateFlow<List<EssentialEntry>> = _entries.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ENTRIES, null)
        if (!raw.isNullOrBlank()) {
            _entries.value = decodeEntries(raw)
        }
    }

    private fun save(context: Context, list: List<EssentialEntry>) {
        _entries.value = list
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ENTRIES, encodeEntries(list)).apply()
    }

    fun toggleTaskDone(context: Context, id: String) {
        ensureLoaded(context)
        val updated = _entries.value.map {
            if (it.id == id) it.copy(completed = !it.completed) else it
        }
        save(context, updated)
    }

    fun deleteEntry(context: Context, id: String) {
        ensureLoaded(context)
        save(context, _entries.value.filter { it.id != id })
    }

    fun addManualEntry(context: Context, text: String, kind: EssentialItemKind = EssentialItemKind.TASK) {
        ensureLoaded(context)
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val analyzed = classifyExtractedText(trimmed, null, forceKind = kind)
        save(context, listOf(analyzed) + _entries.value)
    }

    suspend fun analyzeSingleUri(context: Context, uri: Uri): EssentialEntry? {
        ensureLoaded(context)
        _isScanning.value = true
        val entry = withContext(Dispatchers.IO) {
            val text = runLocalOcr(context, uri)
            val fallbackTitle = "Captured screenshot"
            val effectiveText = text.ifBlank { fallbackTitle }
            classifyExtractedText(effectiveText, uri.toString())
        }
        save(context, listOf(entry) + _entries.value.filter { it.imageUri != entry.imageUri })
        _isScanning.value = false
        return entry
    }

    suspend fun scanDeviceScreenshots(context: Context, maxCount: Int = 18): Int {
        ensureLoaded(context)
        if (_isScanning.value) return 0
        _isScanning.value = true
        var addedCount = 0

        try {
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val alreadyScanned = prefs.getStringSet(KEY_SCANNED_URIS, emptySet())?.toMutableSet() ?: mutableSetOf()

            val newEntries = withContext(Dispatchers.IO) {
                val uris = queryRecentScreenshots(appCtx, maxCount)
                val created = mutableListOf<EssentialEntry>()
                for (uri in uris) {
                    val uriStr = uri.toString()
                    if (uriStr in alreadyScanned) continue
                    val ocrText = runLocalOcr(appCtx, uri)
                    alreadyScanned.add(uriStr)
                    val analyzed = classifyExtractedText(
                        rawText = ocrText.ifBlank { "Screenshot capture" },
                        imageUri = uriStr
                    )
                    created.add(analyzed)
                }
                created
            }

            if (newEntries.isNotEmpty()) {
                addedCount = newEntries.size
                prefs.edit().putStringSet(KEY_SCANNED_URIS, alreadyScanned).apply()
                val existingUris = _entries.value.mapNotNull { it.imageUri }.toSet()
                val merged = newEntries.filter { it.imageUri !in existingUris } + _entries.value
                save(appCtx, merged.take(80))
            }
        } catch (_: Exception) {
        } finally {
            _isScanning.value = false
        }
        return addedCount
    }

    private fun queryRecentScreenshots(context: Context, limit: Int): List<Uri> {
        val result = mutableListOf<Uri>()
        try {
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED
            )
            val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                val bucketCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)

                val fallback = mutableListOf<Uri>()
                while (cursor.moveToNext() && result.size < limit) {
                    val id = cursor.getLong(idCol)
                    val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                    val bucket = if (bucketCol >= 0) cursor.getString(bucketCol).orEmpty() else ""
                    val contentUri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)

                    val isScreenshot = bucket.contains("screenshot", ignoreCase = true) ||
                        name.contains("screenshot", ignoreCase = true) ||
                        name.startsWith("screen", ignoreCase = true)
                    if (isScreenshot) {
                        result.add(contentUri)
                    } else if (fallback.size < 6) {
                        fallback.add(contentUri)
                    }
                }
                if (result.isEmpty()) result.addAll(fallback)
            }
        } catch (_: Exception) {
        }
        return result
    }

    private suspend fun runLocalOcr(context: Context, uri: Uri): String {
        return try {
            val bmp = decodeScaledBitmap(context, uri, 1280) ?: return ""
            val image = InputImage.fromBitmap(bmp, 0)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            suspendCancellableCoroutine { cont ->
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        if (cont.isActive) cont.resume(visionText.text.orEmpty().trim())
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume("")
                    }
            }
        } catch (_: Exception) {
            ""
        }
    }

    fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int = 512): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
            var sample = 1
            while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) sample *= 2
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Improved 100% Local AI / NLP Classifier:
     * - Strips Android status-bar / UI noise (battery %, signal, standalone clock times, nav buttons).
     * - Extracts date ranges ("14 - 25 Jan"), times ("19:00 13 June"), venues/locations, and URLs.
     * - Classifies into EVENT, TASK, or CAPTURE with clean, readable titles & summaries.
     */
    private fun classifyExtractedText(
        rawText: String,
        imageUri: String?,
        forceKind: EssentialItemKind? = null
    ): EssentialEntry {
        val statusNoiseRegex = Regex("""^(?:\d{1,2}:\d{2}(?:\s?[AP]M)?|\d{1,3}%|5G|4G|LTE|Wi-Fi|VOLTE|AM|PM|Back|Close|Done|Cancel|Skip|OK)$""", RegexOption.IGNORE_CASE)
        val lines = rawText.lines()
            .map { it.trim() }
            .filter { it.length >= 3 && !statusNoiseRegex.matches(it) }

        val cleanedText = if (lines.isNotEmpty()) lines.joinToString("\n") else rawText
        val lower = cleanedText.lowercase()

        val dateRegex = Regex(
            """(\b\d{1,2}\s?[-–]\s?\d{1,2}\s?(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\b|\b\d{1,2}:\d{2}\s+\d{1,2}\s?(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\b|\b\d{1,2}\s?(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*(?:\s?\d{2,4})?\b|\b(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\s?\d{1,2}(?:,\s?\d{4})?\b|\b\d{1,2}[./-]\d{1,2}[./-]\d{2,4}\b|\b\d{1,2}:\d{2}\s?(?:AM|PM|am|pm)?\b|\b(?:today|tomorrow|tonight|monday|tuesday|wednesday|thursday|friday|saturday|sunday)\b)""",
            RegexOption.IGNORE_CASE
        )
        val urlRegex = Regex("""\b(?:https?://)?(?:www\.)?[a-z0-9-]+\.(?:com|org|net|io|tech|sk|eu|uk|co\.uk|org\.uk|app|dev)(?:/[^\s]*)?""", RegexOption.IGNORE_CASE)
        val locRegex = Regex("""(?:at|@|venue|location|cinema|gallery|hall|street|st\.|ave|theatre|theater|center|centre|park|cafe|café|hotel|station|airport|abuelo)\s*[:\-]?\s*([A-Za-z0-9 .,'-]{3,36})""", RegexOption.IGNORE_CASE)
        val venueLine = lines.firstOrNull { l ->
            val ll = l.lowercase()
            l.length in 4..42 && (
                "cinema" in ll || "gallery" in ll || "theatre" in ll || "theater" in ll ||
                    "hall" in ll || "gardens" in ll || "park" in ll || "street" in ll ||
                    "airport" in ll || "station" in ll || "museum" in ll || "stadium" in ll
                )
        }

        val dateMatches = dateRegex.findAll(cleanedText).map { it.value.trim() }.distinct().take(2).toList()
        val dateLabel = dateMatches.joinToString(" • ").ifBlank { null }
        val urlLabel = urlRegex.find(cleanedText)?.value?.removePrefix("https://")?.removePrefix("http://")?.trimEnd('/', '.', ',')?.take(36)
        val locLabel = (locRegex.find(cleanedText)?.groupValues?.getOrNull(1)?.trim() ?: venueLine)?.take(36)

        val eventKeywords = listOf(
            "ticket", "cinema", "concert", "meeting", "event", "exhibition", "flight", "boarding",
            "booking", "reservation", "conference", "festival", "show", "party", "appointment",
            "calendar", "gallery", "live", "tour", "stage", "doors", "gate", "seat"
        )
        val taskKeywords = listOf(
            "todo", "to-do", "task", "remind", "buy", "pick up", "prepare", "send", "call",
            "finish", "submit", "deadline", "pay", "check", "order", "list", "watch", "listen",
            "leave for", "reply", "bring", "book", "renew", "visit"
        )

        val eventScore = eventKeywords.count { it in lower } +
            (if (dateLabel != null) 1 else 0) +
            (if (locLabel != null) 1 else 0) +
            (if (urlLabel != null) 1 else 0)
        val taskScore = taskKeywords.count { it in lower } +
            (if (dateLabel != null && cleanedText.length < 160) 1 else 0)

        val kind = forceKind ?: when {
            eventScore >= 2 && eventScore >= taskScore -> EssentialItemKind.EVENT
            taskScore >= 1 -> EssentialItemKind.TASK
            else -> EssentialItemKind.CAPTURE
        }

        val titleCandidate = lines.firstOrNull { line ->
            line.length in 4..72 &&
                !line.startsWith("http", ignoreCase = true) &&
                line != urlLabel &&
                line != dateLabel &&
                line != locLabel
        } ?: lines.firstOrNull { it.length >= 3 }

        val title = (titleCandidate ?: when (kind) {
            EssentialItemKind.EVENT -> "Detected Event"
            EssentialItemKind.TASK -> "Detected Task"
            EssentialItemKind.CAPTURE -> "Screenshot Capture"
        }).take(72)

        val bodyLines = lines.filter { it != title && it != urlLabel && it != locLabel }
        val body = bodyLines.joinToString(" ").take(240).ifBlank { cleanedText.take(240) }

        return EssentialEntry(
            kind = kind,
            title = title,
            body = body,
            dateLabel = dateLabel,
            locationLabel = locLabel,
            urlLabel = urlLabel,
            imageUri = imageUri
        )
    }

    private fun encodeEntries(list: List<EssentialEntry>): String {
        val arr = JSONArray()
        list.forEach { e ->
            val o = JSONObject()
            o.put("id", e.id)
            o.put("kind", e.kind.name)
            o.put("title", e.title)
            o.put("body", e.body)
            o.put("dateLabel", e.dateLabel ?: "")
            o.put("locationLabel", e.locationLabel ?: "")
            o.put("urlLabel", e.urlLabel ?: "")
            o.put("imageUri", e.imageUri ?: "")
            o.put("completed", e.completed)
            o.put("createdAtMs", e.createdAtMs)
            arr.put(o)
        }
        return arr.toString()
    }

    private fun decodeEntries(raw: String): List<EssentialEntry> {
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<EssentialEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val kind = EssentialItemKind.entries.firstOrNull { it.name == o.optString("kind") }
                    ?: EssentialItemKind.CAPTURE
                list.add(
                    EssentialEntry(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        kind = kind,
                        title = o.optString("title", "Capture"),
                        body = o.optString("body", ""),
                        dateLabel = o.optString("dateLabel").ifBlank { null },
                        locationLabel = o.optString("locationLabel").ifBlank { null },
                        urlLabel = o.optString("urlLabel").ifBlank { null },
                        imageUri = o.optString("imageUri").ifBlank { null },
                        completed = o.optBoolean("completed", false),
                        createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}
