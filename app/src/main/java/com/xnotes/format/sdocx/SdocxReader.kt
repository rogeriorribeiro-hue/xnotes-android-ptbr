package com.xnotes.format.sdocx

import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

data class SdocxPoint(val x: Float, val y: Float, val pressure: Float)

data class SdocxStroke(val points: List<SdocxPoint>, val argbColor: Int, val width: Float, val isHighlighter: Boolean)

data class SdocxPage(val width: Float, val height: Float, val strokes: List<SdocxStroke>)

data class SdocxDocument(
    val title: String,
    val pages: List<SdocxPage>,
    val embeddedPdfBytes: ByteArray? = null,
    val embeddedPdfName: String? = null,
)

class SdocxFormatException(message: String) : Exception(message)

object SdocxReader {

    fun read(bytes: ByteArray): SdocxDocument {
        val files = readZip(bytes)
        val note = files["note.note"] ?: throw SdocxFormatException("not a Samsung Notes .sdocx (no note.note)")
        val header = runCatching { parseNoteHeader(note) }.getOrElse { NoteHeader("", emptyMap()) }

        val pageIds = files["pageIdInfo.dat"]?.let { runCatching { parsePageOrder(it) }.getOrNull() }
            ?.takeIf { ids -> ids.all { files.containsKey("$it.page") } }
            ?: files.keys.filter { it.endsWith(".page") && !it.contains('/') }.map { it.removeSuffix(".page") }

        var firstError: Throwable? = null
        val pages = pageIds.mapNotNull { id ->
            val pageBytes = files["$id.page"] ?: return@mapNotNull null
            runCatching { parsePage(pageBytes, header.penNames) }
                .onFailure { if (firstError == null) firstError = it }
                .getOrNull()
        }
        if (pages.isEmpty()) throw SdocxFormatException(
            "no readable pages in .sdocx (${pageIds.size} listed)" +
                (firstError?.let { "; first error: ${it.javaClass.simpleName}: ${it.message}" } ?: ""),
        )

        val pdfEntry = files.entries.firstOrNull { (k, v) ->
            val lower = k.lowercase()
            (lower.endsWith(".pdf") || lower.contains("@pdf_")) && v.size >= 4 &&
                v[0] == '%'.code.toByte() && v[1] == 'P'.code.toByte() && v[2] == 'D'.code.toByte() && v[3] == 'F'.code.toByte()
        }

        return SdocxDocument(
            title = header.title,
            pages = pages,
            embeddedPdfBytes = pdfEntry?.value,
            embeddedPdfName = pdfEntry?.key?.substringAfterLast('/'),
        )
    }

    fun looksLikeSdocx(bytes: ByteArray): Boolean =
        runCatching { readZip(bytes).containsKey("note.note") }.getOrDefault(false)

    private fun trimmedZipLength(bytes: ByteArray): Int {
        var pos = bytes.size - 22
        while (pos >= 0) {
            if (bytes[pos] == 0x50.toByte() &&
                bytes[pos + 1] == 0x4B.toByte() &&
                bytes[pos + 2] == 0x05.toByte() &&
                bytes[pos + 3] == 0x06.toByte()
            ) {
                val cdSz = ((bytes[pos + 12].toLong() and 0xFF) or
                    ((bytes[pos + 13].toLong() and 0xFF) shl 8) or
                    ((bytes[pos + 14].toLong() and 0xFF) shl 16) or
                    ((bytes[pos + 15].toLong() and 0xFF) shl 24))
                val cdOf = ((bytes[pos + 16].toLong() and 0xFF) or
                    ((bytes[pos + 17].toLong() and 0xFF) shl 8) or
                    ((bytes[pos + 18].toLong() and 0xFF) shl 16) or
                    ((bytes[pos + 19].toLong() and 0xFF) shl 24))
                if (cdOf + cdSz == pos.toLong()) {
                    val cLen = (bytes[pos + 20].toInt() and 0xFF) or ((bytes[pos + 21].toInt() and 0xFF) shl 8)
                    val end = pos + 22 + cLen
                    if (end in 22..bytes.size) return end
                }
            }
            pos--
        }
        return bytes.size
    }

    private fun readZip(bytes: ByteArray): Map<String, ByteArray> {
        val out = LinkedHashMap<String, ByteArray>()
        val zipLen = trimmedZipLength(bytes)
        ZipInputStream(bytes.inputStream().let { stream ->
            object : java.io.FilterInputStream(stream) {
                private var remaining = zipLen
                override fun read(): Int {
                    if (remaining <= 0) return -1
                    val b = super.read()
                    if (b >= 0) remaining--
                    return b
                }
                override fun read(b: ByteArray, off: Int, len: Int): Int {
                    if (remaining <= 0 || len <= 0) return -1
                    val n = super.read(b, off, minOf(len, remaining))
                    if (n > 0) remaining -= n
                    return n
                }
            }
        }).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) {
                    val buf = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    while (true) {
                        val n = zip.read(chunk)
                        if (n < 0) break
                        buf.write(chunk, 0, n)
                    }
                    val data = buf.toByteArray()
                    out[entry.name] = data
                    val base = entry.name.substringAfterLast('/')
                    if (!out.containsKey(base)) out[base] = data
                }
                zip.closeEntry()
            }
        }
        return out
    }

    private class NoteHeader(val title: String, val penNames: Map<Int, String>)

    private fun parseNoteHeader(data: ByteArray): NoteHeader {
        val s = ByteSource(data)
        val flexOffset = s.i32()
        s.skip(s.u8())
        val fieldMask = maskValue(s.bytes(s.u8()))
        s.skip(4)
        s.utf16()
        s.skip(4 + 8 + 8 + 4 + 4 + 4 + 4 + 4)
        val titleSize = s.i32()
        val title = runCatching { titleText(data.copyOfRange(s.pos, s.pos + titleSize)) }.getOrNull().orEmpty()
        val penNames = runCatching { parseStringTable(data, flexOffset, fieldMask) }.getOrNull().orEmpty()
        return NoteHeader(title, penNames)
    }

    private fun titleText(obj: ByteArray): String {
        var p = 0
        val s = ByteSource(obj)
        while (p + 10 < obj.size) {
            s.pos = p
            val size = s.i32()
            val type = s.i16()
            val flex = s.i32()
            s.skip(s.u8())
            val fieldMask = maskValue(s.bytes(s.u8()))
            if (type == 7 && fieldMask and 1L != 0L) {
                s.pos = p + flex
                s.skip(4)
                val len = s.i32()
                return String(CharArray(len) { s.u16().toChar() })
            }
            if (size <= 0) break
            p += size
        }
        return ""
    }

    private fun parseStringTable(data: ByteArray, flexOffset: Int, mask: Long): Map<Int, String> {
        val s = ByteSource(data)
        s.pos = flexOffset
        fun has(bit: Int) = mask and (1L shl bit) != 0L
        if (has(2) || has(4) || has(5) || has(8)) return emptyMap()
        if (has(0)) s.utf16()
        if (has(1)) { s.skip(8); s.utf16() }
        if (has(3)) s.skip(16)
        if (has(6)) s.utf16()
        if (has(7)) s.skip(4)
        if (has(9)) s.skip(12)
        if (!has(10)) return emptyMap()
        s.skip(4)
        val count = s.u16()
        val raw = LinkedHashMap<Int, String>(count)
        var idx = 0
        repeat(count) {
            val id = s.i32()
            val name = s.utf16()
            raw[id] = name
            raw[idx++] = name
        }
        return raw
    }

    private fun parsePageOrder(data: ByteArray): List<String> {
        val s = ByteSource(data)
        s.skip(32)
        val count = s.u16()
        return List(count) { s.utf16().also { s.skip(32) } }
    }

    private fun parsePage(data: ByteArray, penNames: Map<Int, String>): SdocxPage {
        val s = ByteSource(data)
        val layerOffset = s.i32()
        s.skip(4)
        s.skip(s.u8())
        s.skip(s.u8())
        s.skip(4)
        val width = s.i32().toFloat()
        val height = s.i32().toFloat()

        val strokes = ArrayList<SdocxStroke>()
        s.pos = layerOffset
        val layerCount = s.u16()
        s.skip(2)
        try {
            repeat(layerCount) {
                val layerStart = s.pos
                s.pos = layerStart + s.i32()
                val objectCount = s.i32()
                repeat(objectCount) { readObject(s, data, penNames, strokes) }
                s.skip(32)
            }
        } catch (e: IndexOutOfBoundsException) {
            if (strokes.isEmpty() && width <= 0f) throw e
        }
        return SdocxPage(width, height, strokes)
    }

    private fun readObject(s: ByteSource, data: ByteArray, penNames: Map<Int, String>, out: MutableList<SdocxStroke>) {
        val type = s.u8()
        val children = s.u16()
        val declared = s.i32()
        val payloadStart = s.pos
        if (type == 1 || type == 15) {
            runCatching { decodeStroke(data, payloadStart, declared - 32, penNames) }.getOrNull()?.let(out::add)
        }
        s.pos = payloadStart + declared
        repeat(children) { readObject(s, data, penNames, out) }
    }

    private fun decodeStroke(data: ByteArray, start: Int, length: Int, penNames: Map<Int, String>): SdocxStroke? {
        val s = ByteSource(data)
        s.pos = start
        val baseSize = s.i32()
        val frame = start + baseSize
        if (baseSize <= 0 || baseSize >= length) return null

        s.pos = frame
        s.skip(4)
        if (s.i16() != 1) return null
        val flexOffset = s.i32()
        val props = maskValue(s.bytes(s.u8()))
        val fields = maskValue(s.bytes(s.u8()))
        val n = s.u16()
        if (n == 0) return null

        val compressed = props and 0x1L != 0L
        val xs = DoubleArray(n)
        val ys = DoubleArray(n)
        val pressure = FloatArray(n)
        if (compressed) {
            xs[0] = s.f64(); ys[0] = s.f64()
            for (i in 1 until n) {
                xs[i] = xs[i - 1] + signedMagnitude(s.u16()) / 32.0
                ys[i] = ys[i - 1] + signedMagnitude(s.u16()) / 32.0
            }
            pressure[0] = s.f32()
            for (i in 1 until n) pressure[i] = pressure[i - 1] + signedMagnitude(s.u16()) / 4096f
            s.i32()
            for (i in 1 until n) s.u16()
        } else {
            for (i in 0 until n) { xs[i] = s.f64(); ys[i] = s.f64() }
            for (i in 0 until n) pressure[i] = s.f32()
            for (i in 0 until n) s.i32()
        }

        s.pos = frame + flexOffset
        fun has(bit: Int) = fields and (1L shl bit) != 0L
        var legacyPen = -1
        var presetIdx = -1
        var penId = -1
        var color = 0xFF000000.toInt()
        var width = 4f
        if (has(0)) legacyPen = s.i32()
        if (has(1)) presetIdx = s.i32()
        if (has(2)) color = s.i32()
        if (has(3)) width = s.f32()
        if (!has(5) && !has(6)) {
            if (has(4)) s.skip(1)
            if (has(7)) penId = s.i32()
        }
        val penName = penNames[penId]
            ?: penNames[legacyPen]
            ?: penNames[presetIdx]
            ?: ""
        val alpha = (color ushr 24) and 0xFF
        val isHighlighter = alpha in 1..252 ||
            penName.contains("Marker", ignoreCase = true) ||
            penName.contains("Highlighter", ignoreCase = true)

        val points = List(n) { i -> SdocxPoint(xs[i].toFloat(), ys[i].toFloat(), pressure[i].coerceIn(0f, 1f)) }
        return SdocxStroke(points, color, width, isHighlighter)
    }

    private fun signedMagnitude(word: Int): Int {
        val m = word and 0x7FFF
        return if (word and 0x8000 != 0) -m else m
    }

    private fun maskValue(bytes: ByteArray): Long {
        var v = 0L
        for (i in bytes.indices.reversed()) v = (v shl 8) or (bytes[i].toLong() and 0xFF)
        return v
    }

    private class ByteSource(private val data: ByteArray) {
        var pos: Int = 0

        fun u8(): Int = data[pos++].toInt() and 0xFF
        fun i16(): Int {
            val v = (data[pos].toInt() and 0xFF) or ((data[pos + 1].toInt() and 0xFF) shl 8)
            pos += 2
            return v.toShort().toInt()
        }
        fun u16(): Int {
            val v = (data[pos].toInt() and 0xFF) or ((data[pos + 1].toInt() and 0xFF) shl 8)
            pos += 2
            return v
        }
        fun i32(): Int {
            var v = 0
            for (i in 0 until 4) v = v or ((data[pos + i].toInt() and 0xFF) shl (8 * i))
            pos += 4
            return v
        }
        fun f32(): Float = Float.fromBits(i32())
        fun f64(): Double {
            var v = 0L
            for (i in 0 until 8) v = v or ((data[pos + i].toLong() and 0xFF) shl (8 * i))
            pos += 8
            return Double.fromBits(v)
        }
        fun skip(n: Int) { pos += n }
        fun bytes(n: Int): ByteArray = data.copyOfRange(pos, pos + n).also { pos += n }
        fun utf16(): String {
            val len = i32()
            return String(CharArray(len) { u16().toChar() })
        }
    }
}
