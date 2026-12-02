package com.nmamit.attendance.data.local

import android.content.Context
import com.google.gson.Gson
import com.nmamit.attendance.data.model.OfflineSnapshot
import java.io.File

class OfflineCacheManager(private val context: Context) {

    private val gson = Gson()
    private val ioLock = Any()

    private fun snapshotFile(regno: String): File {
        val safe = regno.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
        return File(context.filesDir, "offline_snapshot_$safe.json")
    }

    fun loadSnapshot(regno: String): OfflineSnapshot? {
        if (regno.isBlank()) return null
        return synchronized(ioLock) {
            runCatching {
                val file = snapshotFile(regno)
                if (!file.exists() || !file.isFile) return@runCatching null
                val json = file.readText(Charsets.UTF_8)
                val parsed = gson.fromJson(json, OfflineSnapshot::class.java) ?: return@runCatching null
                if (parsed.regno == regno) parsed else null
            }.getOrNull()
        }
    }

    fun saveSnapshot(snapshot: OfflineSnapshot) {
        if (snapshot.regno.isBlank()) return
        synchronized(ioLock) {
            runCatching {
                val target = snapshotFile(snapshot.regno)
                val tmp = File(context.filesDir, "${target.name}.tmp")
                tmp.writeText(gson.toJson(snapshot), Charsets.UTF_8)
                if (!tmp.renameTo(target)) {
                    target.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                    tmp.delete()
                }
            }
        }
    }
}
