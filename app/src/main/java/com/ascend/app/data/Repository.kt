package com.ascend.app.data

import android.content.Context
import kotlinx.serialization.json.Json
import java.io.File

/** Stores everything in one private JSON file on the phone. */
class Repository(context: Context) {
    private val file = File(context.filesDir, "ascend_data.json")
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val prettyJson = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    fun load(): AppData {
        if (!file.exists()) return AppData()
        return try {
            json.decodeFromString(AppData.serializer(), file.readText())
        } catch (e: Exception) {
            // Keep a copy of the unreadable file instead of losing it.
            runCatching { file.copyTo(File(file.parentFile, "ascend_data_broken_${System.currentTimeMillis()}.json"), overwrite = true) }
            AppData()
        }
    }

    @Synchronized
    fun save(data: AppData) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(json.encodeToString(AppData.serializer(), data))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }

    fun export(data: AppData): String = prettyJson.encodeToString(AppData.serializer(), data)
}
