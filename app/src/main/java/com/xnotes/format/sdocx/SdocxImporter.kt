package com.xnotes.format.sdocx

import com.xnotes.core.model.Document
import com.xnotes.core.model.Page
import com.xnotes.core.model.Rgba
import com.xnotes.core.model.Stroke
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig
import com.xnotes.core.tools.ToolDefaults

/**
 * Converts a parsed [SdocxDocument] (Samsung Notes) into a Br Notes [Document], page by page,
 * stroke by stroke. Each page keeps the width/height the .sdocx file itself declares: unlike an
 * e-reader exporter that slices long Samsung pages into fixed sheets, Br Notes already supports
 * custom page sizes and continuous scrolling, so no rescaling or slicing is needed — a page's
 * samples are placed at the coordinates the file already gives them.
 *
 * First-version scope (matches what [SdocxReader] extracts): pen and highlighter strokes only,
 * with their points, pressure, colour and width preserved and individually editable afterwards —
 * same as any stroke drawn in the app. Typed text, images, shapes and PDF backgrounds in the
 * original note are not read by this importer and are silently dropped; see the project notes on
 * the known limits of this first pass before promising more than that to a user.
 */
object SdocxImporter {

    /** Builds a new [Document] from [sdocx]. [title] is used only as the caller's suggested note
     *  name; this function never writes a title field in the model itself (Br Notes derives the
     *  display title from the file name, same as every other import path). */
    fun toDocument(sdocx: SdocxDocument): Document {
        val doc = Document()
        for (sdocxPage in sdocx.pages) {
            val width = sdocxPage.width.toDouble().takeIf { it > 0.0 } ?: DEFAULT_PAGE_SIDE
            val height = sdocxPage.height.toDouble().takeIf { it > 0.0 } ?: DEFAULT_PAGE_SIDE
            val page = Page(width, height)
            for (sdocxStroke in sdocxPage.strokes) {
                toStroke(sdocxStroke)?.let { page.items.add(it) }
            }
            doc.pages.add(page)
        }
        if (doc.pages.isEmpty()) doc.pages.add(Page(DEFAULT_PAGE_SIDE, DEFAULT_PAGE_SIDE))
        doc.created = System.currentTimeMillis()
        return doc
    }

    private fun toStroke(src: SdocxStroke): Stroke? {
        if (src.points.isEmpty()) return null
        val tool = if (src.isHighlighter) Tool.HIGHLIGHTER else Tool.PEN
        val base = ToolDefaults.configFor(tool)
        val config = base.copy(
            baseWidth = src.width.toDouble().takeIf { it > 0.0 } ?: base.baseWidth,
            rgba = Rgba.fromArgb(src.argbColor),
        )
        val n = src.points.size
        val xs = DoubleArray(n)
        val ys = DoubleArray(n)
        val ps = DoubleArray(n)
        for (i in 0 until n) {
            val p = src.points[i]
            xs[i] = p.x.toDouble()
            ys[i] = p.y.toDouble()
            ps[i] = p.pressure.toDouble()
        }
        val stroke = Stroke(tool, config)
        // Parallel-array constructor: the codec's own intended entry point for a point count already
        // known up front, so the importer doesn't materialize one Sample object per point only to
        // have setSamples(List<Sample>) repack it into the same arrays a moment later.
        stroke.setSamples(xs, ys, ps, ts = null, count = n)
        stroke.trimToSize()
        stroke.finished = true
        return stroke
    }

    /** Fallback page side (px) for the rare page whose declared width/height reads as zero or
     *  negative; matches the app's other "something was off, fall back to something sane" spots
     *  rather than silently producing a zero-area page. */
    private const val DEFAULT_PAGE_SIDE = 1600.0
}
