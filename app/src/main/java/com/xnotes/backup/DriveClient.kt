package com.xnotes.backup

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.concurrent.TimeUnit

class DriveHttpException(val code: Int) : IOException("HTTP $code")

/** A file or folder in Drive. [modified] is RFC 3339, so it sorts as text. */
data class DriveFile(
    val id: String,
    val name: String,
    val parent: String?,
    val isFolder: Boolean,
    val properties: Map<String, String>,
    val modified: String,
)

/** The few Drive REST v3 calls the backup needs. Every call blocks. */
class DriveClient(private val token: () -> String) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.MINUTES)
        .writeTimeout(5, TimeUnit.MINUTES)
        .build()

    private fun <T> call(request: Request.Builder, use: (Response) -> T): T =
        http.newCall(request.header("Authorization", "Bearer ${token()}").build()).execute().use { response ->
            if (!response.isSuccessful) throw DriveHttpException(response.code)
            use(response)
        }

    private fun json(request: Request.Builder): JSONObject =
        call(request) { JSONObject(it.body?.string().orEmpty()) }

    /** Everything this app can see: with `drive.file`, only what it created itself. */
    fun list(): List<DriveFile> {
        val out = ArrayList<DriveFile>()
        var page: String? = null
        do {
            val url = FILES.toHttpUrl().newBuilder()
                .addQueryParameter("q", "trashed=false")
                .addQueryParameter("pageSize", "1000")
                .addQueryParameter("fields", "nextPageToken,files(id,name,mimeType,parents,appProperties,modifiedTime)")
                .apply { page?.let { addQueryParameter("pageToken", it) } }
                .build()
            val result = json(Request.Builder().url(url))
            val files = result.optJSONArray("files") ?: JSONArray()
            for (i in 0 until files.length()) {
                val f = files.getJSONObject(i)
                val props = f.optJSONObject("appProperties")
                out += DriveFile(
                    id = f.getString("id"),
                    name = f.getString("name"),
                    parent = f.optJSONArray("parents")?.optString(0),
                    isFolder = f.optString("mimeType") == FOLDER,
                    properties = props?.keys()?.asSequence()?.associateWith { props.getString(it) }.orEmpty(),
                    modified = f.optString("modifiedTime"),
                )
            }
            page = result.optString("nextPageToken").ifEmpty { null }
        } while (page != null)
        return out
    }

    fun createFolder(name: String, parent: String?, properties: Map<String, String> = emptyMap()): String {
        val meta = JSONObject().put("name", name).put("mimeType", FOLDER).put("appProperties", JSONObject(properties))
        if (parent != null) meta.put("parents", JSONArray().put(parent))
        return json(Request.Builder().url("$FILES?fields=id").post(meta.toString().toRequestBody(JSON))).getString("id")
    }

    /** Streams [file] up as a new file in [parent], or over [existing]; Drive keeps the earlier revision. */
    fun upload(file: File, name: String, parent: String, existing: String?, properties: Map<String, String>) {
        val meta = JSONObject().put("name", name).put("appProperties", JSONObject(properties))
        // Drive accepts `parents` only when the file is created.
        if (existing == null) meta.put("parents", JSONArray().put(parent))
        val url = if (existing == null) "$UPLOAD?uploadType=resumable" else "$UPLOAD/$existing?uploadType=resumable"
        val body = meta.toString().toRequestBody(JSON)
        val start = Request.Builder().url(url).method(if (existing == null) "POST" else "PATCH", body)
        val session = call(start) { it.header("Location") } ?: throw IOException("no upload session")
        call(Request.Builder().url(session).put(file.asRequestBody(BINARY))) { }
    }

    fun download(id: String, out: OutputStream) {
        call(Request.Builder().url("$FILES/$id?alt=media")) { response ->
            (response.body ?: throw IOException("empty response")).byteStream().copyTo(out)
        }
    }

    private companion object {
        const val FILES = "https://www.googleapis.com/drive/v3/files"
        const val UPLOAD = "https://www.googleapis.com/upload/drive/v3/files"
        const val FOLDER = "application/vnd.google-apps.folder"
        val JSON = "application/json; charset=utf-8".toMediaType()
        val BINARY = "application/octet-stream".toMediaType()
    }
}
