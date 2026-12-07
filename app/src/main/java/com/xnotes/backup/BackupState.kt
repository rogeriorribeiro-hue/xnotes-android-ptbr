package com.xnotes.backup

import android.content.Context
import com.xnotes.platform.JsonStore
import org.json.JSONObject
import java.io.File

/**
 * What the backup remembers on this installation. In `noBackupFilesDir`, so Android's own backup
 * never hands another device this one's Drive folder to write into.
 */
class BackupState(context: Context) {
    private val store = JsonStore(File(context.applicationContext.noBackupFilesDir, "drive_backup.json"))

    var connected: Boolean
        get() = read().optBoolean("connected")
        set(value) = edit { put("connected", value) }

    var folderId: String?
        get() = read().optString("folder").ifEmpty { null }
        set(value) = edit { put("folder", value.orEmpty()) }

    var lastSuccess: Long
        get() = read().optLong("last_success")
        set(value) = edit { put("last_success", value) }

    var message: String
        get() = read().optString("message")
        set(value) = edit { put("message", value) }

    /** Where an unfinished restore of [backup] was going ("" for the notes folder itself), or null. */
    fun restoreTarget(backup: String): String? =
        read().let { if (it.has("restore:$backup")) it.getString("restore:$backup") else null }

    fun setRestoreTarget(backup: String, target: String?) = edit {
        if (target == null) remove("restore:$backup") else put("restore:$backup", target)
    }

    private fun read(): JSONObject = synchronized(LOCK) { store.read() }

    private fun edit(change: JSONObject.() -> Unit) = synchronized(LOCK) { store.write(store.read().apply(change)) }

    private companion object {
        val LOCK = Any()
    }
}
