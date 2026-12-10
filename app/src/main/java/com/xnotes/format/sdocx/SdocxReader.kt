package com.xnotes.format.sdocx

/*
 * Adapted from NoteKonverter (github.com/volkanozdamar/NoteKonverter), MIT License.
 * Copyright (c) the NoteKonverter contributors.
 *
 * This file carries over only the pure-Kotlin .sdocx reading layer (no Android or UI
 * dependencies), trimmed to what the Br Notes importer needs: stroke geometry, pressure,
 * colour, width and pen kind, per page. Text boxes, images, shapes and PDF backgrounds are
 * not parsed — see SdocxImporter's doc comment for what that means for a first import.
 *
 * Format layout follows the community reverse-engineering of Samsung's WDoc format
 * (github.com/twangodev/sdocx, github.com/bxff/samsung-notes-format): a ZIP holding
 * `note.note`, `pageIdInfo.dat` and one `<uuid>.page` per page.
 */

import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

/** One point of a Samsung Notes stroke, in the page's own coordinate space (no unit conversion). */
data class SdocxPoint(val x: Float, val y: Float, val pressure: Float)

/** One handwritten or highlighter stroke. */
data class SdocxStroke(val points: List<SdocxPoint>, val argbColor: Int, val width: Float, val isHighlighter: Boolean)

/** One page: its own width/height as stored in the file, plus its strokes top-to-bottom in z-order. */
data class SdocxPage(val width: Float, val height: Float, val strokes: List<SdocxStroke>)

/** A parsed .sdocx note: its title (if any) and pages in reading order. */
data class SdocxDocument(val title: String, val pages: List<SdocxPage>)

class SdocxFormatException(message: String) : Exception(message)

/**
 * Reads the handwriting out of a Samsung Notes `.sdocx` archive. Kotlin/JVM only — no native
 * code, no Android dependency — so it can run on any thread, including a plain [Dispatchers.IO]
 * coroutine, exactly like the existing Markdown/PDF import path in Editor.kt.
 */
object SdocxReader {

    /** Reads [bytes] (the whole .sdocx file) into an [SdocxDocument]. Throws [SdocxFormatException]
     *  when the archive isn't a Samsung Notes package, or has no pages this reader can use. */
    fun read(bytes: ByteArray): SdocxDocument {
        val files = readZip(bytes)
        val note = files["note.note"] ?: throw SdocxFormatException("not a Samsung Notes .sdocx (no note.note)")
        val header = runCatching { parseNoteHeader(note) }.getOrElse { NoteHeader("", emptyMap()) }

        val pageIds = files["pageIdInfo.dat"]?.let { runCatching { parsePageOrder(it) }.getOrNull() }
            ?.takeIf { ids -> ids.all { files.containsKey("$it.page") } }
            ?: files.keys.filter { it.endsWith(".page") && !it.contains('/') }.map { it.removeSuffix(".page") }

        // One damaged or unexpected page must not sink the whole note: skip it and keep the rest,
        // remembering the first failure so an all-pages failure still reports something useful.
        var firstError: Throwable? = null
        val pages = pageIds.mapNotNull { id ->
            val bytes = files["$id.page"] ?: return@mapNotNull null
            runCatching { parsePage(bytes, header.penNames) }
                .onFailure { if (firstError == null) firstError = it }
                .getOrNull()
        }
        if (pages.isEmpty()) throw SdocxFormatException(
            "no readable pages in .sdocx (${pageIds.size} listed)" +
                (firstError?.let { "; first error: ${it.javaClass.simpleName}: ${it.message}" } ?: ""),
        )
        return SdocxDocument(header.title, pages)
    }

    /** True when [bytes] looks like a Samsung Notes package (has `note.note`), without fully parsing it.
     *  Cheap enough to call from the MIME-sniffing path in EditorActivity.kt. */
    fun looksLikeSdocx(bytes: ByteArray): Boolean =
        runCatching { readZip(bytes).containsKey("note.note") }.getOrDefault(false)

    private fun readZip(bytes: ByteArray): Map<String, ByteArray> {
        val out = LinkedHashMap<String, ByteArray>()
        ZipInputStream(bytes.inputStream()).use { zip ->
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
                    out[entry.name.substringAfterLast('/')] = buf.toByteArray()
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
        s.skip(s.u8()) // property mask
        val fieldMask = maskValue(s.bytes(s.u8()))
        s.skip(4) // format version
        s.utf16() // note id
        s.skip(4 + 8 + 8 + 4 + 4 + 4 + 4 + 4) // revision, times, size, padding, min version
        val titleSize = s.i32()
        val title = runCatching { titleText(data.copyOfRange(s.pos, s.pos + titleSize)) }.getOrNull().orEmpty()
        val penNames = runCatching { parseStringTable(data, flexOffset, fieldMask) }.getOrNull().orEmpty()
        return NoteHeader(title, penNames)
    }

    /** Finds the type-7 shape-text frame of the title object and returns its text. */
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
                s.skip(4) // payload size
                val len = s.i32()
                return String(CharArray(len) { s.u16().toChar() })
            }
            if (size <= 0) break
            p += size
        }
        return ""
    }

    /** Document flexible fields up to bit 10 (string-ID table, which maps pen-name IDs). */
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
        s.skip(4) // byte size
        val count = s.u16()
        return buildMap { repeat(count) { put(s.i32(), s.utf16()) } }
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
        s.skip(4) // flexible offset
        s.skip(s.u8())
        s.skip(s.u8())
        s.skip(4) // orientation
        val width = s.i32().toFloat()
        val height = s.i32().toFloat()

        val strokes = ArrayList<SdocxStroke>()
        s.pos = layerOffset
        val layerCount = s.u16()
        s.skip(2) // current layer index
        // Layout drift between Samsung Notes versions can run a record past the end of the page;
        // when it does, keep every stroke already decoded instead of discarding the whole page.
        try {
            repeat(layerCount) {
                val layerStart = s.pos
                s.pos = layerStart + s.i32() // skip the layer header frame (its size includes itself)
                val objectCount = s.i32()
                repeat(objectCount) { readObject(s, data, penNames, strokes) }
                s.skip(32) // layer hash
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
        s.skip(4) // frame size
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
            s.i32() // t0, unused here
            for (i in 1 until n) s.u16() // dt, unused here
        } else {
            for (i in 0 until n) { xs[i] = s.f64(); ys[i] = s.f64() }
            for (i in 0 until n) pressure[i] = s.f32()
            for (i in 0 until n) s.i32() // per-point time, unused here
        }
        // Tilt/orientation channels (props bit 2) follow but are not carried over.

        s.pos = frame + flexOffset
        fun has(bit: Int) = fields and (1L shl bit) != 0L
        var legacyPen = -1
        var penId = -1
        var color = 0xFF000000.toInt()
        var width = 4f
        if (has(0)) legacyPen = s.i32()
        if (has(1)) s.skip(4)
        if (has(2)) color = s.i32()
        if (has(3)) width = s.f32()
        if (!has(5) && !has(6)) {
            if (has(4)) s.skip(1)
            if (has(7)) penId = s.i32()
        }
        val penName = penNames[if (penId >= 0) penId else legacyPen].orEmpty()
        val isHighlighter = "Marker" in penName || "Highlighter" in penName

        val points = List(n) { i -> SdocxPoint(xs[i].toFloat(), ys[i].toFloat(), pressure[i].coerceIn(0f, 1f)) }
        return SdocxStroke(points, color, width, isHighlighter)
    }

    /** Sign in bit 15, magnitude in the low 15 bits. */
    private fun signedMagnitude(word: Int): Int {
        val m = word and 0x7FFF
        return if (word and 0x8000 != 0) -m else m
    }

    private fun maskValue(bytes: ByteArray): Long {
        var v = 0L
        for (i in bytes.indices.reversed()) v = (v shl 8) or (bytes[i].toLong() and 0xFF)
        return v
    }

    /** Minimal little-endian byte cursor over a decoded buffer; local to this file so the importer
     *  package carries no dependency beyond the JVM standard library. */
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
