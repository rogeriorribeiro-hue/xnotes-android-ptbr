package com.xnotes.format.sdocx

import com.xnotes.core.model.Document
import com.xnotes.core.model.Page
import com.xnotes.core.model.Rgba
import com.xnotes.core.model.Stroke
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolDefaults

object SdocxImporter {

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
        val rawRgba = Rgba.fromArgb(src.argbColor)
        val strokeAlpha = (src.argbColor ushr 24) and 0xFF
        val tool = if (src.isHighlighter) Tool.HIGHLIGHTER else Tool.PEN
        val base = ToolDefaults.configFor(tool)
        val baseWidth = src.width.toDouble().takeIf { it > 0.0 } ?: base.baseWidth
        val config = if (src.isHighlighter) {
            val tunedAlpha = (if (strokeAlpha in 1..254) (strokeAlpha / 255.0) * 0.82 else 0.52).coerceIn(0.22, 0.60)
            base.copy(
                baseWidth = baseWidth,
                rgba = rawRgba.withAlpha(255),
                highlighterAlpha = tunedAlpha,
                pressureEnabled = false,
                pressureMinFactor = 1.0,
                taperEnabled = false,
                directionStrength = 0.0,
                speedStrength = 0.0,
            )
        } else {
            base.copy(
                baseWidth = baseWidth * 1.15,
                rgba = rawRgba.withAlpha(255),
                pressureMinFactor = 0.65,
            )
        }
        val n = src.points.size
        val xs = DoubleArray(n)
        val ys = DoubleArray(n)
        val ps = DoubleArray(n)
        for (i in 0 until n) {
            val p = src.points[i]
            xs[i] = p.x.toDouble()
            ys[i] = p.y.toDouble()
            ps[i] = if (src.isHighlighter) 1.0 else p.pressure.toDouble()
        }
        val stroke = Stroke(tool, config)
        stroke.setSamples(xs, ys, ps, ts = null, count = n)
        stroke.trimToSize()
        stroke.finished = true
        return stroke
    }

    private const val DEFAULT_PAGE_SIDE = 1600.0
}
