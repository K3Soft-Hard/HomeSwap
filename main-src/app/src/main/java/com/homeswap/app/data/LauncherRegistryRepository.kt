package com.homeswap.app.data

import android.content.Context
import com.homeswap.app.model.CopyAppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

class LauncherRegistryRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun loadBuiltInList(): List<CopyAppEntry> = withContext(Dispatchers.IO) {
        val raw = context.assets.open("launchers.json").bufferedReader().use { it.readText() }
        json.decodeFromString<List<CopyAppEntry>>(raw)
    }
}
