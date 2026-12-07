package com.xnotes.backup

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import com.xnotes.R
import com.xnotes.settings.SettingsBackup
import com.xnotes.settings.SettingsRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class NoNotesFolder : Exception()

/** One installation's backup in Drive. */
data class RemoteBackup(val id: String, val name: String, val modified: String)

/**
 * One-way backup of the notes folder to Drive, and its restore. Nothing is ever deleted on either
 * side, and each installation writes to a folder of its own, so a new device never overwrites the
 * backup of an old one.
 */
object BackupEngine {

    class Report(val total: Int, val skipped: Int)

    private const val ROOT_NAME = "Br Notes Backup"
    private const val SETTINGS_NAME = "br-notes-config.zip"
    private const val ROLE = "role"
    private const val ROLE_ROOT = "root"
    private const val ROLE_INSTALL = "install"
    private const val ROLE_SETTINGS = "settings"

    private val lock = Mutex()

    private fun drive(context: Context) = DriveClient { DriveAuth.silentToken(context) }

    private fun notesFolder(context: Context): NotesFolder {
        val root = SettingsRepository(context).load().browseRoot ?: throw NoNotesFolder()
        return NotesFolder(context.contentResolver, Uri.parse(root))
    }

    private fun tempFile(context: Context): File =
        File.createTempFile("drive", ".tmp", File(context.cacheDir, "drive_backup").apply { mkdirs() })

    private fun hasNotes(docs: List<LocalDoc>) = docs.any { NotesFolder.SIDECAR !in it.path }

    suspend fun backup(context: Context, progress: suspend (Int, Int) -> Unit): Report = lock.withLock {
        val folder = notesFolder(context)
        val docs = folder.documents()
        // A fresh install has nothing to say yet; don't leave an empty backup behind.
        if (!hasNotes(docs)) return@withLock Report(0, 0)

        val drive = drive(context)
        val all = drive.list()
        val state = BackupState(context)
        val install = installFolder(drive, all, state)
        val files = all.filter { !it.isFolder }.associateBy { it.parent to it.name }
        val folders = all.filter { it.isFolder }.associateTo(HashMap()) { (it.parent to it.name) to it.id }

        var skipped = 0
        docs.forEachIndexed { index, doc ->
            currentCoroutineContext().ensureActive()
            progress(index, docs.size)
            var parent = install
            for (name in doc.path.dropLast(1)) {
                parent = folders.getOrPut(parent to name) { drive.createFolder(name, parent) }
            }
            val name = doc.path.last()
            val old = files[parent to name]
            val properties = mapOf("size" to doc.size.toString(), "mtime" to doc.modified.toString())
            if (old != null && properties.all { old.properties[it.key] == it.value }) return@forEachIndexed

            val copy = tempFile(context)
            try {
                if (readSteadily(context, folder, doc, copy)) {
                    drive.upload(copy, name, parent, old?.id, properties)
                } else {
                    skipped++
                }
            } finally {
                copy.delete()
            }
        }
        uploadSettings(context, drive, install, files[install to SETTINGS_NAME])
        Report(docs.size, skipped)
    }

    /**
     * Copies [doc] into [into], or returns false when what was read can't be trusted: unreadable,
     * empty, written to meanwhile, or a half-written note. The next run tries it again, and the
     * copy already in Drive stays as it was.
     */
    private fun readSteadily(context: Context, folder: NotesFolder, doc: LocalDoc, into: File): Boolean = runCatching {
        context.contentResolver.openInputStream(doc.uri)?.use { input ->
            into.outputStream().use { input.copyTo(it) }
        } ?: return@runCatching false
        val length = into.length()
        if (length == 0L || (doc.size >= 0 && length != doc.size)) return@runCatching false
        if (folder.stamp(doc.uri) != (doc.size to doc.modified)) return@runCatching false
        val name = doc.path.last().lowercase()
        val zipped = (name.endsWith(".xnote") || name.endsWith(".xcanvas")) &&
            into.inputStream().use { it.read() == 'P'.code && it.read() == 'K'.code }
        if (zipped) ZipFile(into).close() // throws when the end of the zip is missing
        true
    }.getOrDefault(false)

    private fun installFolder(drive: DriveClient, all: List<DriveFile>, state: BackupState): String {
        state.folderId?.let { id -> if (all.any { it.id == id }) return id }
        val root = all.firstOrNull { it.properties[ROLE] == ROLE_ROOT }?.id
            ?: drive.createFolder(ROOT_NAME, null, mapOf(ROLE to ROLE_ROOT))
        val name = "${Build.MODEL} (${LocalDate.now()})"
        return drive.createFolder(name, root, mapOf(ROLE to ROLE_INSTALL)).also { state.folderId = it }
    }

    /** The same zip "Export settings" writes, so the app's own import reads it. Sent when it changes. */
    private fun uploadSettings(context: Context, drive: DriveClient, install: String, old: DriveFile?) {
        val settings = SettingsRepository(context).load()
        val theme = settings.prefs.codeThemePath?.let { File(it) }?.takeIf { it.isFile }
        val manifest = JSONObject()
            .put("format", SettingsBackup.FORMAT)
            .put("version", SettingsBackup.VERSION)
            .put("settings", SettingsBackup.portable(settings.toJson()))
            .put("code_theme", theme != null)
            .apply { if (theme != null) settings.prefs.codeThemeName?.let { put("code_theme_name", it) } }
        val entries = ArrayList<Pair<String, ByteArray>>()
        entries += "settings.json" to manifest.toString(2).toByteArray(Charsets.UTF_8)
        File(context.filesDir, "fonts").listFiles()?.filter { it.isFile }?.sortedBy { it.name }
            ?.forEach { entries += "fonts/${it.name}" to it.readBytes() }
        if (theme != null) entries += "code-theme.toml" to theme.readBytes()

        val digest = MessageDigest.getInstance("SHA-256")
        for ((name, bytes) in entries) {
            digest.update(name.toByteArray(Charsets.UTF_8))
            digest.update(bytes)
        }
        val hash = digest.digest().joinToString("") { "%02x".format(it) }
        if (old?.properties?.get("hash") == hash) return

        val copy = tempFile(context)
        try {
            ZipOutputStream(copy.outputStream()).use { zip ->
                for ((name, bytes) in entries) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(bytes)
                    zip.closeEntry()
                }
            }
            drive.upload(copy, SETTINGS_NAME, install, old?.id, mapOf(ROLE to ROLE_SETTINGS, "hash" to hash))
        } finally {
            copy.delete()
        }
    }

    /** The backups in Drive, the most recently written first. Blocks. */
    fun backups(context: Context): List<RemoteBackup> {
        val all = drive(context).list()
        val children = all.groupBy { it.parent }
        fun newest(file: DriveFile): String =
            (children[file.id].orEmpty().map { newest(it) } + file.modified).maxOf { it }
        return all.filter { it.properties[ROLE] == ROLE_INSTALL }
            .map { RemoteBackup(it.id, it.name, newest(it)) }
            .sortedByDescending { it.modified }
    }

    /** The settings zip of [backup], or null when it has none. Blocks. */
    fun settingsZip(context: Context, backup: String): ByteArray? {
        val drive = drive(context)
        val file = drive.list().firstOrNull { it.parent == backup && it.properties[ROLE] == ROLE_SETTINGS } ?: return null
        return ByteArrayOutputStream().also { drive.download(file.id, it) }.toByteArray()
    }

    /**
     * Brings the documents of [backup] into the notes folder: straight into it when it holds no
     * notes, otherwise into a new "Restaurado" folder. A file already there is left alone.
     */
    suspend fun restore(context: Context, backup: String, progress: suspend (Int, Int) -> Unit): Report = lock.withLock {
        val folder = notesFolder(context)
        val drive = drive(context)
        val children = drive.list().groupBy { it.parent }
        val wanted = ArrayList<Pair<List<String>, DriveFile>>()
        fun collect(id: String, path: List<String>) {
            for (file in children[id].orEmpty()) {
                // Names come from Drive, where they can be edited by hand.
                if (file.name == "." || file.name == ".." || '/' in file.name) continue
                if (file.isFolder) collect(file.id, path + file.name)
                else if (file.properties[ROLE] != ROLE_SETTINGS) wanted += (path + file.name) to file
            }
        }
        collect(backup, emptyList())
        if (wanted.isEmpty()) return@withLock Report(0, 0)

        val state = BackupState(context)
        val target = state.restoreTarget(backup) ?: if (!hasNotes(folder.documents())) {
            ""
        } else {
            val now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HHmm"))
            context.getString(R.string.drive_restore_folder, now)
        }
        state.setRestoreTarget(backup, target)

        val listings = HashMap<String, MutableMap<String, String>>()
        fun listing(dir: String) = listings.getOrPut(dir) {
            folder.children(dir).associateTo(HashMap()) { it.name to it.id }
        }
        fun directory(parent: String, name: String): String = listing(parent).getOrPut(name) {
            DocumentsContract.getDocumentId(folder.create(parent, name, isDir = true))
        }
        val base = if (target.isEmpty()) folder.rootId else directory(folder.rootId, target)

        var skipped = 0
        wanted.forEachIndexed { index, (path, file) ->
            currentCoroutineContext().ensureActive()
            progress(index, wanted.size)
            val dir = path.dropLast(1).fold(base) { parent, name -> directory(parent, name) }
            val name = path.last()
            if (name in listing(dir)) {
                skipped++
                return@forEachIndexed
            }
            val copy = tempFile(context)
            try {
                copy.outputStream().use { drive.download(file.id, it) }
                val made = folder.create(dir, name, isDir = false)
                var written = false
                try {
                    context.contentResolver.openOutputStream(made, "wt")?.use { out ->
                        copy.inputStream().use { it.copyTo(out) }
                    } ?: throw IOException("cannot write $name")
                    written = true
                } finally {
                    // A half-written note must not pass for the restored one.
                    if (!written) runCatching { DocumentsContract.deleteDocument(context.contentResolver, made) }
                }
                listing(dir)[name] = DocumentsContract.getDocumentId(made)
            } finally {
                copy.delete()
            }
        }
        state.setRestoreTarget(backup, null)
        Report(wanted.size, skipped)
    }
}
