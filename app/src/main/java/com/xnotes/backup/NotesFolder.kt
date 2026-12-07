package com.xnotes.backup

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.webkit.MimeTypeMap
import com.xnotes.core.util.DocumentKind
import java.io.IOException

/** A file to back up: [path] is its folders and name, below the notes folder. */
class LocalDoc(val path: List<String>, val uri: Uri, val size: Long, val modified: Long)

/**
 * The notes folder as the explorer sees it, a SAF tree: the same calls serve the app's own storage
 * and a folder the user picked.
 */
class NotesFolder(private val resolver: ContentResolver, private val tree: Uri) {

    class Child(val id: String, val name: String, val isDir: Boolean, val size: Long, val modified: Long)

    val rootId: String = DocumentsContract.getTreeDocumentId(tree)

    private fun uriOf(id: String): Uri = DocumentsContract.buildDocumentUriUsingTree(tree, id)

    /** Throws rather than returning an empty list when the folder cannot be read. */
    fun children(id: String): List<Child> {
        val cursor = resolver.query(
            DocumentsContract.buildChildDocumentsUriUsingTree(tree, id),
            arrayOf(
                Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
                Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED,
            ),
            null, null, null,
        ) ?: throw IOException("cannot read the notes folder")
        return cursor.use { c ->
            val out = ArrayList<Child>(c.count)
            while (c.moveToNext()) {
                out += Child(
                    c.getString(0), c.getString(1), c.getString(2) == Document.MIME_TYPE_DIR,
                    if (c.isNull(3)) -1L else c.getLong(3), if (c.isNull(4)) 0L else c.getLong(4),
                )
            }
            out
        }
    }

    /**
     * Every document below the folder, and what the app keeps beside them in its `.xnote` folders.
     * Other files, hidden folders and the trash stay behind.
     */
    fun documents(): List<LocalDoc> = ArrayList<LocalDoc>().also { walk(rootId, emptyList(), false, it) }

    private fun walk(id: String, path: List<String>, inSidecar: Boolean, out: MutableList<LocalDoc>) {
        if (path.size > MAX_DEPTH) return
        for (child in children(id)) {
            val here = path + child.name
            if (child.isDir) {
                val sidecar = inSidecar || child.name == SIDECAR
                val trash = child.name == TRASH && path.lastOrNull() == SIDECAR
                if (!trash && (sidecar || !child.name.startsWith("."))) walk(child.id, here, sidecar, out)
            } else if (inSidecar || DocumentKind.isDocument(child.name)) {
                out += LocalDoc(here, uriOf(child.id), child.size, child.modified)
            }
        }
    }

    /** The size and time of [uri] now, to tell whether it was written to while being read. */
    fun stamp(uri: Uri): Pair<Long, Long>? =
        resolver.query(uri, arrayOf(Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED), null, null, null)?.use { c ->
            if (!c.moveToFirst()) null
            else (if (c.isNull(0)) -1L else c.getLong(0)) to (if (c.isNull(1)) 0L else c.getLong(1))
        }

    fun create(parentId: String, name: String, isDir: Boolean): Uri {
        val mime = if (isDir) {
            Document.MIME_TYPE_DIR
        } else {
            // A type that disagrees with the extension can make a provider append another one.
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase())
                ?: "application/octet-stream"
        }
        return DocumentsContract.createDocument(resolver, uriOf(parentId), mime, name)
            ?: throw IOException("cannot create $name")
    }

    companion object {
        const val SIDECAR = ".xnote"
        private const val TRASH = "trash"
        private const val MAX_DEPTH = 32
    }
}
