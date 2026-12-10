package com.xnotes.ui

import com.xnotes.ui.theme.audioLook
import com.xnotes.core.model.forExport
import android.content.Context
import android.util.LruCache
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.xnotes.R
import com.xnotes.canvas.CanvasState
import com.xnotes.canvas.CanvasView
import com.xnotes.canvas.EditingField
import com.xnotes.canvas.FlowTextController
import com.xnotes.canvas.InitialView
import com.xnotes.canvas.InteractionController
import com.xnotes.canvas.StylusButtonLatch
import com.xnotes.canvas.TextBar
import com.xnotes.core.fill.ColorDrop
import com.xnotes.core.fill.DropAction
import com.xnotes.core.fill.FillGrid
import com.xnotes.core.geometry.Pt
import com.xnotes.core.geometry.Rect
import com.xnotes.core.history.AddItem
import com.xnotes.core.history.AddPage
import com.xnotes.core.history.Command
import com.xnotes.core.history.AddMarkups
import com.xnotes.core.history.RemoveMarkup
import com.xnotes.core.history.ReplaceMarkup
import com.xnotes.core.history.CompositeCommand
import com.xnotes.core.history.DeletePage
import com.xnotes.core.history.EraseItems
import com.xnotes.core.history.History
import com.xnotes.core.history.InsertItem
import com.xnotes.core.history.MovePages
import com.xnotes.core.history.ReshapePages
import com.xnotes.core.history.RefillShapes
import com.xnotes.core.history.RestyleItems
import com.xnotes.core.model.Bookmark
import com.xnotes.core.model.CanvasItem
import com.xnotes.core.model.Document
import com.xnotes.core.model.DrawStyle
import com.xnotes.core.model.ImageData
import com.xnotes.core.model.ImageItem
import com.xnotes.core.model.MarkupType
import com.xnotes.core.model.Orientation
import com.xnotes.core.model.Page
import com.xnotes.core.model.PageLayers
import com.xnotes.core.model.PageMargins
import com.xnotes.core.model.PageShape
import com.xnotes.core.model.PageTurn
import com.xnotes.core.model.PageSizeChoice
import com.xnotes.core.model.PagePattern
import com.xnotes.core.model.PageSize
import com.xnotes.core.model.PageStyle
import com.xnotes.core.model.PageTemplates
import com.xnotes.core.model.TemplateMemory
import com.xnotes.core.model.Rgba
import com.xnotes.core.model.TextItem
import com.xnotes.core.model.TextMarkup
import com.xnotes.core.model.TextStyle
import com.xnotes.core.pal.FontFace
import com.xnotes.core.pal.Renderer
import com.xnotes.core.pal.TextMeasurer
import com.xnotes.core.pdf.MarkupPainter
import com.xnotes.core.search.SearchCorpus
import com.xnotes.core.search.SearchHit
import com.xnotes.core.search.SearchQuery
import com.xnotes.core.search.SearchResults
import com.xnotes.core.search.SearchSession
import com.xnotes.core.search.SearchText
import com.xnotes.core.search.TypedText
import com.xnotes.core.search.TypedTexts
import com.xnotes.core.model.deepCopy
import com.xnotes.core.model.snapshot
import com.xnotes.core.model.insets
import com.xnotes.core.model.sourceHeight
import com.xnotes.core.model.sourceWidth
import com.xnotes.core.model.paintPaperStrips
import com.xnotes.core.model.paperStrips
import com.xnotes.core.model.resolvedPageColor
import com.xnotes.core.text.CellIndex
import com.xnotes.core.text.CharStyle
import com.xnotes.core.text.DeadKeyLatch
import com.xnotes.core.text.FlowDefaults
import com.xnotes.core.text.FlowEditor
import com.xnotes.core.text.FlowFrame
import com.xnotes.core.text.FlowLayout
import com.xnotes.core.text.FlowMargins
import com.xnotes.core.text.FlowPainter
import com.xnotes.platform.TemplateLibrary
import com.xnotes.core.text.FlowPos
import com.xnotes.core.text.FlowRange
import com.xnotes.core.text.InputRules
import com.xnotes.core.text.ListKind
import com.xnotes.core.text.PageBox
import com.xnotes.core.text.ParaAlign
import com.xnotes.core.text.Paragraph
import com.xnotes.core.text.SlashCommands
import com.xnotes.core.text.FlowTable
import com.xnotes.core.text.TableDefaults
import com.xnotes.core.text.TableEditor
import com.xnotes.core.text.TableSnapshot
import com.xnotes.core.text.TableStyle
import com.xnotes.core.text.withTableSeparators
import com.xnotes.core.text.wordBoundary
import com.xnotes.core.text.MathCaret
import com.xnotes.core.tools.InkPalette
import com.xnotes.core.tools.ShapeConfig
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolDefaults
import com.xnotes.core.tools.ToolbarLayout
import com.xnotes.core.util.DocumentKind
import com.xnotes.core.util.FileStamp
import com.xnotes.core.util.NameTemplate
import com.xnotes.format.DocumentCodec
import com.xnotes.format.FileWindow
import com.xnotes.format.SvgColors
import com.xnotes.format.XNoteFormatException
import com.xnotes.format.XnotesPdf
import com.xnotes.platform.AndroidImageCodec
import com.xnotes.platform.AndroidSurfaceFactory
import com.xnotes.platform.AndroidTextMeasurer
import com.xnotes.settings.ExplorerView
import com.xnotes.settings.LiveSettings
import com.xnotes.settings.SwatchRole
import com.xnotes.settings.Preferences
import com.xnotes.settings.CornerStyle
import com.xnotes.settings.ToolbarLook
import com.xnotes.settings.MaterialColourMode
import com.xnotes.settings.Settings
import com.xnotes.settings.SettingsRepository
import com.xnotes.ui.theme.MaterialColors
import com.xnotes.ui.theme.Palette
import com.xnotes.ui.theme.dynamicMaterialColors
import java.io.InputStream
import java.io.OutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.xnotes.core.model.sourcePoint
import com.xnotes.core.model.displayRects

/**
- The app-side glue between the imperative canvas (CanvasView + CanvasState +
- InteractionController + History) and the Compose chrome. Exposes Compose-
- observable state and the actions the toolbar/menus invoke.
 */
/** Target of the long-press paste context menu (viewport position + paste point). */
/**
- Where a long press landed. [locked] is the pinned item under it, if there was one, and it turns
- the menu into a single offer to release that item.
 */
data class ContextMenuTarget(
    val viewportX: Double,
    val viewportY: Double,
    val content: com.xnotes.core.geometry.Pt,
    val locked: com.xnotes.core.model.CanvasItem? = null,
)

/**
- One entry (folder or .xnote file) in the in-app explorer. [documentUri] is a SAF document URI.
- [modified] is SAF's last-modified time; [created] is the app-tracked creation time used for grid
- ordering (SAF exposes no creation time — see [CreationTimeStore]). [parentDocId] is the listing
- folder (where colour writes go), and [color] is the item's explorer colour code, if any.
 */
data class BrowseEntry(
    val name: String,
    val documentUri: String,
    val isDir: Boolean,
    val size: Long = 0,
    val modified: Long = 0,
    val created: Long = 0,
    val parentDocId: String = "",
    val color: Rgba? = null,
)

/** Every note and canvas under a folder, and the names of the folders they sit in, by document id. */
class TreeFiles(val files: List<BrowseEntry>, val folderNames: Map<String, String>)

/** The document an export of [picked] writes as a plain PDF; null when it takes a zip, for several items or any folder. */
fun lonePdf(picked: List<BrowseEntry>): BrowseEntry? = picked.singleOrNull()?.takeIf { !it.isDir }

/**
- A deleted note, canvas or folder waiting in Trash. [entry] is the item where it now lies; [path] names the
- folders it was deleted from, below the top folder, so it can go back even on another device.
 */
class TrashItem(val wrapperDocId: String, val entry: BrowseEntry, val path: List<String>, val deleted: Long)

/** A document from Recent as the explorer shows it: the file now, when it was opened and the folder it sits in. */
class RecentEntry(val entry: BrowseEntry, val opened: Long, val where: String?)

/** A picked PDF awaiting a name before it's imported into the explorer's current folder. */
data class PendingImport(val defaultName: String, val uri: String, val markdown: Boolean = false, val sdocx: Boolean = false)

/** How far a multi-file PDF import has got; drives the count in the import dialog. */
data class ImportProgress(val done: Int, val total: Int)

/** Which version of a PDF changed in another app a note is made from: the note xnotes left in it, or its pages now. */
enum class PdfVersion { OURS, THEIRS }

/** Per-folder colour sidecar: a hidden ".xnote" dir holding "colors.json" (item name -> hex). */
private const val SIDECAR_DIR = ".xnote"
private const val SIDECAR_FILE = "colors.json"
/** In the root folder's sidecar only: the names given to colour codes, so they sync with the notes. */
private const val COLOR_NAMES_FILE = "color-names.json"

/** The most a settings backup's entry may hold: fonts are the largest thing in one. */
private const val SETTINGS_ENTRY_MAX = 32L * 1024 * 1024

/** The top folder's sidecar file naming the notes pinned to the top of it. */
private const val PINS_FILE = "pins.json"

/** Inside the top folder's sidecar: deleted items, each in a folder of its own with a [TRASH_INFO] beside it. */
private const val TRASH_DIR = "trash"
private const val TRASH_INFO = "trash.json"

/** Inside the top folder's sidecar: the template library, made on the first import. */
private const val TEMPLATES_DIR = "templates"

/** How long after a tap its settings change is written, clear of the 150 ms animations it starts. */
private const val SETTINGS_SAVE_DELAY_MS = 400L

/** How many opened documents Recent remembers. */
private const val RECENT_MAX = 40

/** How long the view must sit still before a PDF text selection's menu shows again. */
private const val PDF_TEXT_MENU_SETTLE_MS = 250L

/** Text handed to another app's text action at most, well inside what an intent can carry. */
private const val PROCESS_TEXT_MAX = 100_000

/** Ctrl shortcuts a focused text field keeps for itself (select, clipboard, undo, word moves). */
private val FIELD_CTRL_KEYS = setOf(
    android.view.KeyEvent.KEYCODE_A, android.view.KeyEvent.KEYCODE_C, android.view.KeyEvent.KEYCODE_V,
    android.view.KeyEvent.KEYCODE_X, android.view.KeyEvent.KEYCODE_Z, android.view.KeyEvent.KEYCODE_Y,
    android.view.KeyEvent.KEYCODE_DPAD_LEFT, android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
    android.view.KeyEvent.KEYCODE_DEL, android.view.KeyEvent.KEYCODE_FORWARD_DEL,
)

/** Ctrl shortcuts that change a note, which a read-only note leaves alone. */
private val CTRL_EDIT_KEYS = setOf(
    android.view.KeyEvent.KEYCODE_Z, android.view.KeyEvent.KEYCODE_X, android.view.KeyEvent.KEYCODE_V,
    android.view.KeyEvent.KEYCODE_D, android.view.KeyEvent.KEYCODE_G, android.view.KeyEvent.KEYCODE_A,
    android.view.KeyEvent.KEYCODE_LEFT_BRACKET, android.view.KeyEvent.KEYCODE_RIGHT_BRACKET,
)

/** Plain keys that change a note or arm a tool, left alone while it is read-only. */
private val EDIT_KEYS = setOf(
    android.view.KeyEvent.KEYCODE_DEL, android.view.KeyEvent.KEYCODE_FORWARD_DEL,
    android.view.KeyEvent.KEYCODE_P, android.view.KeyEvent.KEYCODE_C, android.view.KeyEvent.KEYCODE_H,
    android.view.KeyEvent.KEYCODE_E, android.view.KeyEvent.KEYCODE_V, android.view.KeyEvent.KEYCODE_L,
    android.view.KeyEvent.KEYCODE_S, android.view.KeyEvent.KEYCODE_T,
)

/** How far off an address written in a PDF's text a tap may land and still open it. */
private const val AUTO_LINK_SLOP_DP = 4.0

/** How near ink a finger tap during playback may land to play from it. */
private const val INK_TAP_DP = 8.0

/** Room kept round ink the view follows to. */
private const val FOLLOW_MARGIN_DP = 64.0

/** Past this many on one page, ink the playhead crossed rebuilds off-thread rather than repainting inline. */
private const val MANY_CROSSED = 64

/** A markdown file bigger than this is not notes; the import refuses it rather than lay out a book. */
private const val MAX_MARKDOWN_BYTES = 8 * 1024 * 1024

/** Page-adding passes for an imported markdown note; one is exact unless the pages differ in size. */
private const val MARKDOWN_PAGE_PASSES = 4

/** How far a markup's note window stands off the markup. */
private const val NOTE_PEEK_GAP_DP = 10.0

/** How far in from the view's edges a markup's note window opens, at least. */
private const val NOTE_PEEK_MARGIN_DP = 8.0

/** The one thread every pane's search scans on, at background priority. */
private val searchWorker: java.util.concurrent.Executor by lazy {
    java.util.concurrent.Executors.newSingleThreadExecutor { r ->
        Thread({
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
            r.run()
        }, "xnotes-search").apply { isDaemon = true }
    }
}


/** What the panes know of the files they write, kept for the process since a tab's document moves between them. */
private object FileKnowledge {
    val stamps = java.util.concurrent.ConcurrentHashMap<String, FileStamp>()
    val entries = java.util.concurrent.ConcurrentHashMap<String, com.xnotes.format.ZipTail.Directory>()
    val ends = java.util.concurrent.ConcurrentHashMap<String, ByteArray>()
    val tails = java.util.concurrent.ConcurrentHashMap<String, XnotesPdf.Tail>()
    val forks = com.xnotes.core.util.ForkLedger()
}

/** Recent, shared by both panes of a split so a note opened in either shows up; null until first read from settings. */
private val sharedRecents = androidx.compose.runtime.mutableStateOf<List<com.xnotes.settings.RecentDoc>?>(null)

/**
- Which pane of a split view an editor drives. [PRIMARY] is the app's one editor in the ordinary
- single-note case and the first pane of a split; [SECONDARY] is the second pane, built only when a
- split opens. The two differ in the app-level chrome they own, not in what they can edit: the
- secondary never purges the shared temp dirs (the primary may have a note live in them), keeps its
- session in its own slot, and leaves the tool/toolbar preference snapshot to the primary.
 */
enum class Pane { PRIMARY, SECONDARY }

@Stable
class Editor(context: Context, val pane: Pane = Pane.PRIMARY) : ToolPopupHost, SelectionMenuHost, LongPressMenuHost, TextEditHost, SwatchStore, ColorDropHost, AudioHost, CropHost, ZoomPillHost {

    private val appContext = context.applicationContext

    /** The context the views are built from, kept so a second pane can be built the same way. The
-  application context will not do: it is not attached to a display, so the cutout probe throws
-  on it and any View made from it misses the activity's theme. */
    private val viewContext = context
    private val settingsRepo = SettingsRepository(context)

    /** Read and written through the process-wide [LiveSettings] so both split panes share one copy. */
    private var settings: Settings
        get() = LiveSettings.get(settingsRepo)
        set(value) { LiveSettings.set(value) }
    private var pdfSource: com.xnotes.platform.PdfSource? = null

    /** Whether the open note has a PDF, which the text markup tool needs. Set by the init block, so declared before it. */
    var hasPdf by mutableStateOf(false)
        private set

    /** The markup tool was asked for while the note had no PDF; it comes back with the next note that has one. */
    private var markupResting = false

    private val deviceHasDisplayCutout = com.xnotes.deviceHasDisplayCutout(context)

    /** The flow defaults a new note starts with when none are saved: text sized for this screen. */
    val factoryFlow = FlowDefaults(sizePt = FlowDefaults.sizeForScreen(com.xnotes.deviceShortSideDp(context)))

    /** Whether the OS is in dark mode right now; resolves the "system" appearance. */
    private var systemInDarkMode = (context.resources.configuration.uiMode and
        android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES

    /** Whether the window runs in fullscreen. Persisted via [Preferences.startFullscreen]; when unset
-  it defaults to on unless the display has a camera cutout. The activity observes this and drives
-  the window. */
    var fullscreen by mutableStateOf(settings.prefs.startFullscreen ?: !deviceHasDisplayCutout)
        private set

    /** Prepares one of the shared temp dirs. The launch purge drops temps orphaned by a crash, which
-  is safe for the primary editor because no real note is open yet at construction: an activity
-  rebuilt in a living process waits out the editor it replaces first ([RetiredEditors]). A
-  secondary pane is built mid-session, with the primary's note already live in these dirs, so
-  it only takes the handle. */
    private fun tempDir(name: String): java.io.File =
        java.io.File(appContext.filesDir, name).apply {
            mkdirs()
            if (pane == Pane.PRIMARY) listFiles()?.forEach { it.delete() }
        }

    /** Private dir holding each note's source PDF as a file, so a large PDF is never held whole in
-  RAM (the renderer memory-maps it). Under filesDir, not the reclaimable cacheDir: the OS could
-  evict a cacheDir copy mid-session, and the next autosave would then fail to re-embed the PDF.
-  Both panes share it; the files inside carry unique temp names. */
    private val pdfDir = tempDir("pdfsrc")

    /** Encoded inserted images, streamed to disk so a note full of large images never loads all their
-  bytes into the heap; the renderer decodes from these files on demand. Under filesDir (not the
-  reclaimable cacheDir). */
    private val imageDir = tempDir("noteimg")

    /** Scratch dir for [writeNoteSafely]: a note is encoded here in full before any SAF file is
-  touched, so a failed encode can never truncate a good note. Lives under filesDir (not the
-  reclaimable cacheDir). */
    private val saveTmpDir = tempDir("savetmp")

    /** Where a batch export renders each document before it joins the zip; one file at a time. */
    private val batchDir = tempDir("batchpdf")

    init {
        // The purge above took the files of what an earlier editor in this process copied.
        if (pane == Pane.PRIMARY) {
            PageClipboard.put(null)
            com.xnotes.canvas.ItemClipboard.clip = null
        }
    }

    /** A commit put a whole new file where this editor may be tracking one: what it knew of the old file is let go. */
    private val pdfReplaced = com.xnotes.platform.PdfExports.Listener { uri, name, before, after ->
        pdfTails.remove(uri)
        if (knownStamps.containsKey(uri)) rememberStamp(uri) // the next save starts from the new file, not a fork
        if (pane == Pane.PRIMARY) carryTile(uri, name, before, after)
    }

    init {
        com.xnotes.platform.PdfExports.init(appContext)
        com.xnotes.platform.PdfExports.listen(pdfReplaced)
        // The exports the queue runs are drawn by the primary editor, in its theme and with its fonts.
        if (pane == Pane.PRIMARY) {
            com.xnotes.platform.PdfExports.exporter = com.xnotes.platform.PdfExports.Exporter { note, pdfName, to, temp, onProgress, isCancelled ->
                // Pages first, then the write: half the ring each, since only one of the two is slow for any one note.
                exportNoteFile(note, pdfName, to, { done, total ->
                    onProgress(if (total < 0) 0.5f + done / 2000f else if (total > 0) done / (2f * total) else 0f)
                }, isCancelled, temp)
            }
        }
    }

    /** The sticker library: encoded image files kept under filesDir across sessions (never purged).
-  Only [java.io.File] handles are held in memory; thumbnails and inserts decode from disk. */
    // The directory keeps its old "stamps" name so libraries saved before the rename still load.
    private val stickerDir = java.io.File(appContext.filesDir, "stamps").apply { mkdirs() }

    /** Sticker files, oldest first (names embed the add time so a plain name sort is stable). */
    var stickers: List<java.io.File> by mutableStateOf(listStickers())
        private set

    private fun listStickers(): List<java.io.File> = stickerDir.listFiles()?.sortedBy { it.name }.orEmpty()

    /** Re-read the library into both panes: they browse one shared directory, so a sticker added
-  or removed on one toolbar has to show up on the other. */
    private fun refreshStickers() {
        stickers = listStickers()
        sibling?.let { it.stickers = it.listStickers() }
    }

    /** The temp PDF file backing the currently open document, tracked so it's deleted when the note
-  is swapped out (transient docs used for export/thumbnails manage their own files locally). */
    private var openPdfTemp: java.io.File? = null

    val state = CanvasState(
        blankDocument().also { stampNewNoteDefaults(it) },
        AndroidSurfaceFactory(),
        buildPalette(settings.prefs),
    )
    val history = History()
    val view = CanvasView(context).also { it.state = state }

    /** The front buffer wet ink goes into, above [view] and transparent whenever no pen is down. */
    val pad = com.xnotes.gl.GlWetPad(context, onTop = true)

    /**
- The two surfaces, in order. The pad is a sibling above the canvas rather than part of it: the
- canvas paints into the window and the front buffer has to be a surface of its own.
     */
    val surfaces = android.widget.FrameLayout(context).apply {
        addView(view, android.widget.FrameLayout.LayoutParams(-1, -1))
        addView(pad, android.widget.FrameLayout.LayoutParams(-1, -1))
    }
    private val textMeasurer = AndroidTextMeasurer()
    private val imageCodec = AndroidImageCodec()
    private val codec = DocumentCodec(imageCodec, textMeasurer) { doc, pdfPage ->
        pdfSource?.takeIf { doc.pdfFile != null && it.file == doc.pdfFile }?.pageGeometry(pdfPage)
    }
    private val canvasCodec = com.xnotes.format.CanvasCodec(imageCodec, textMeasurer)

    /** One flow layout + snapshot: repainted from cache threads, so only the published frame is read. */
    private class PublishedFlow(val frame: FlowFrame, val indexOf: Map<Page, Int>)
    private val flowLayout = FlowLayout(textMeasurer, com.xnotes.platform.MathRendering)

    private val treeSitter = com.xnotes.platform.TreeSitterHighlighter(appContext)
    private val highlighter: com.xnotes.core.text.CodeHighlighter? =
        treeSitter.takeIf { com.xnotes.platform.TreeSitterNative.loaded }

    /** A user-imported Helix code theme (parsed once); null = the built-in dark/light pair. */
    private var customCodeTheme: com.xnotes.core.text.HighlightTheme? =
        settings.prefs.codeThemePath?.let { path ->
            runCatching { com.xnotes.format.HelixTheme.parse(java.io.File(path).readText()) }.getOrNull()
        }

    private fun activeCodeTheme(): com.xnotes.core.text.HighlightTheme = customCodeTheme
        ?: if (resolvedAppearance(settings.prefs) != "light") {
            com.xnotes.core.text.HighlightTheme.DARK
        } else {
            com.xnotes.core.text.HighlightTheme.LIGHT
        }

    /** Derived spans per code paragraph, keyed by its revision (main thread only). */
    private val highlightCache = HashMap<Paragraph, Pair<Int, List<com.xnotes.core.text.HighlightSpan>>>()
    private var highlightJob: kotlinx.coroutines.Job? = null

    @Volatile private var publishedFlow: PublishedFlow? = null

    // Declared this early because the constructor already republishes the flow, which reads them.

    /** The table in structure-edit mode (handles and row/column chrome over it), or null. */
    var editingTable by mutableStateOf<FlowTable?>(null)
        private set

    /** Bumped whenever the table chrome must re-place itself (layout or view moved). */
    var tableChromeTick by mutableStateOf(0)
        private set

    /** The table whose action bar is up (a long press landed in it), or null. */
    var tableMenu by mutableStateOf<FlowTable?>(null)
        private set
    private var publishedFlowStamp = -1L
    private var publishedPageList: List<Page> = emptyList()
    /** Each pane keeps its working session in its own slot, so two open notes never overwrite
-  each other's saved document. */
    private val sessionDir = java.io.File(appContext.filesDir, if (pane == Pane.PRIMARY) "session" else "session-b")
    private val session = com.xnotes.platform.SessionStore(sessionDir, codec, pdfDir, imageDir)
    private val canvasSession = com.xnotes.platform.CanvasSessionStore(sessionDir, canvasCodec, imageDir)
    private val viewStates = com.xnotes.platform.ViewStateStore(com.xnotes.platform.JsonStore.viewStates(appContext))
    private var lastSessionContentVersion = -1
    private var sessionLoaded = false

    // The disk cache is shared by both panes and remembers which theme produced its pixels.
    private val thumbCache = com.xnotes.platform.NoteThumbnailCache(java.io.File(appContext.filesDir, "note_thumbs"))
    @Volatile private var thumbnailGeneration = -1L
    private var thumbnailTheme: String? = null
    var thumbnailVersion by mutableStateOf(0)
        private set
    /** In-memory note-tile thumbnails keyed by SAF URI, bounded by bytes (Compose owns the pixels —
-  no manual recycle). */
    private val noteThumbs = object : LruCache<String, ImageBitmap>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }
    /** App-tracked creation times for explorer ordering (SAF exposes only last-modified). */
    private val createdStore = com.xnotes.platform.CreationTimeStore(com.xnotes.platform.JsonStore.createdTimes(appContext))
    private val docMeta = com.xnotes.platform.DocMetaStore(com.xnotes.platform.JsonStore.docMeta(appContext))
    /** A single lowest-priority background thread renders explorer thumbnails one at a time, so a
-  folder of many notes fills in gradually without ever competing with the UI/render threads. */
    private val thumbDispatcher = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
        Thread(r, "note-thumbs").apply { priority = Thread.MIN_PRIORITY }
    }.asCoroutineDispatcher()
    /**
- Side-panel page thumbnails, rendered once and reused so scrolling the panel doesn't re-render.
- Keyed by [Page] **identity** (not index) so a drag-reorder keeps each page's bitmap instead of
- re-rendering every row; the whole cache is dropped when [contentVersion] moves (a real edit).
     */
    private val pageThumbs = object : LruCache<Page, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: Page, value: ImageBitmap) = value.width * value.height * 4
    }
    private var pageThumbsVersion = -1
    /** In-memory caches so reopening the backstage paints instantly (seed first, refresh after). */
    private val browseCache = java.util.concurrent.ConcurrentHashMap<String, List<BrowseEntry>>()
    private val rootNameCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    /** When non-null, the current note lives in the granted folder and autosaves to this URI. */
    var autosaveUri: String? = null
        private set
    /** Parent of everything this editor runs in the background; [RetiredEditors] completes it once the editor is retired. */
    private val background = kotlinx.coroutines.SupervisorJob()
    private val autosaveScope = kotlinx.coroutines.CoroutineScope(background + kotlinx.coroutines.Dispatchers.Main)

    /** The note autosave's debounce timer. Cancelled freely: nothing has been written yet. */
    private var noteDebounceJob: kotlinx.coroutines.Job? = null

    /**
- The note write itself, from snapshot to bookkeeping. Never cancelled. The write blocks with
- no suspension point, so cancelling it does not stop the bytes; it only skips everything after
- them, leaving the note dirty, the thumbnail stale and a fork unadopted (so the next save forks
- again). Callers [kotlinx.coroutines.Job.join] it instead, which also keeps at most one write
- in flight and one waiting behind it.
     */
    private var noteWriteJob: kotlinx.coroutines.Job? = null

    /** Whether a note write is going out. */
    internal val writingNote: Boolean get() = noteWriteJob?.isActive == true

    /** Serializes every write to a note file so an autosave and a flush/Save-As can't truncate and
-  copy the same destination at once (which would corrupt it). */
    private val saveLock = Any()

    /** Buffer for the temp-to-storage copy every save ends with. `copyTo`'s 8 KB default turns a
-  large note into thousands of round trips through the provider; a megabyte at a time doesn't. */
    private val copyBuffer = 1024 * 1024

    /** Below this much ahead of the manifest, a note is rebuilt whole rather than spliced: writing
-  in place is only worth its (brief) window of an invalid file when the assets are the save. */
    private val MIN_SPLICE_BYTES = 1024L * 1024L

    private val PDF_MIME = "application/pdf"

    var tool by mutableStateOf(Tool.DEFAULT)
        private set
    var palette by mutableStateOf(state.palette)
        private set
    /** How round the chrome is, [Preferences.cornerStyle]. */
    var cornerStyle by mutableStateOf(CornerStyle.ROUNDED)
        private set
    /** How the toolbar is drawn, [Preferences.toolbarLook]. */
    var toolbarLook by mutableStateOf(ToolbarLook())
        private set
    /** Whether and how tinted the chrome is glass, [Preferences.liquidGlass] and [Preferences.glassIntensity]. */
    var glassLook by mutableStateOf(com.xnotes.ui.glass.GlassLook())
        private set
    override var zoomPercent by mutableStateOf(100)
        private set

    override var zoomPillShown by mutableStateOf(0)
        private set

    /** The fit magnet the view sits on, as its short label, or null between them. */
    override var zoomFit by mutableStateOf<Int?>(null)
        private set
    var pageIndex by mutableStateOf(0)
        private set
    var pageCount by mutableStateOf(state.document.pages.size)
        private set
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set
    /** Set when a canvas edit changed a persisted style, so the next pause writes it out. */
    private var settingsDirty = false

    var activeColorIndex by mutableStateOf(0)
        private set
    /** The swatches of the appearance in use; the other appearance's wait in [otherSwatches]. */
    var toolbarColors by mutableStateOf(InkPalette.dark)
        private set
    private var otherSwatches = InkPalette.light
    private var swatchesDark = true
    var toolbarColorCount by mutableStateOf(5)
        private set
    var toolbarLayout by mutableStateOf(ToolbarLayout.DEFAULT)

    /** The infinite canvas's own bar. Its own layout: the two surfaces hold different items. */
    var canvasToolbarLayout by mutableStateOf(ToolbarLayout.CANVAS_DEFAULT)
        private set
    var renderScale by mutableStateOf(1.0)
        private set
    var sidebarVisible by mutableStateOf(false)
    /** Granted explorer root (a SAF tree URI), or null until the user picks a folder. */
    var browseRoot by mutableStateOf(settings.browseRoot)
        private set
    /** Folders pinned to the home sidebar on this device, in pin order. */
    var pinnedFolders by mutableStateOf(settings.pinnedFolders)
        private set
    /** Names given to colour codes (only named colours reach the sidebar), read from the root's sidecar. */
    var colorNames by mutableStateOf<Map<Rgba, String>>(emptyMap())
        private set
    /** The view every folder shares, and the fallback for folders without one of their own. */
    var explorerView by mutableStateOf(settings.explorerView)
        private set
    /** Views set in a single folder, by folder key; consulted only while views are per folder. */
    var folderViews by mutableStateOf(settings.folderViews)
        private set
    /** A picked PDF awaiting a name before it's imported into the explorer; drives the inline name field. */
    var pendingImport by mutableStateOf<PendingImport?>(null)
        private set
    /** True while a committed import is being written off-thread; drives the "Importing…" dialog. */
    var importing by mutableStateOf(false)
        private set
    /** PDFs picked together, awaiting a batch import into the current folder; each keeps its own name. */
    var pendingImports by mutableStateOf<List<PendingImport>>(emptyList())
        private set
    /** Files finished so far in a batch import; null for a single-file import. */
    var importProgress by mutableStateOf<ImportProgress?>(null)
        private set
    /** Flipped by the import dialog's Cancel so the in-flight stream-copy aborts at its next buffer. */
    private val importCancelled = java.util.concurrent.atomic.AtomicBoolean(false)
    /** How far an export of explorer picks has got; drives its dialog, null while none runs. */
    var batchExport by mutableStateOf<com.xnotes.platform.PdfBatch.Progress?>(null)
        private set
    /** The running batch export's own cancel flag, so a later batch never un-cancels an earlier one. */
    private var batchCancel: java.util.concurrent.atomic.AtomicBoolean? = null
    /** Holds a batch export back until the one before it has cleaned up, so two never render at once. */
    private val batchLock = kotlinx.coroutines.sync.Mutex()
    /** True while a tapped note is being read off-thread; drives the "Opening note…" dialog. */
    var opening by mutableStateOf(false)
        private set
    /** True while a dirty note is being flushed to its folder file off-thread on close; drives the
-  "Saving your notes…" dialog so quitting a large note never freezes the UI (ANR). */
    var savingNote by mutableStateOf(false)
        private set
    /** Flipped by the open dialog's Cancel so a slow open is discarded instead of swapped in. */
    private val openCancelled = java.util.concurrent.atomic.AtomicBoolean(false)
    override var zoomLocked by mutableStateOf(false)
        private set

    /** Whether [viewDefaults] is the dark and OLED set rather than the light one. */
    var viewDefaultsDark by mutableStateOf(resolvedAppearance(settings.prefs) != "light")
        private set

    /** The theme's global View-menu defaults every note without overrides follows (persisted in settings.json). */
    var viewDefaults by mutableStateOf(settings.viewDefaults(viewDefaultsDark))
        private set

    /** The open note's View-menu overrides in both themes (stored app-side like zoom/scroll). */
    private var noteViewOverrides = com.xnotes.canvas.NoteViewOverrides()

    /** The open note's View-menu overrides for the current theme, the set the View menu edits. */
    var viewOverrides by mutableStateOf(com.xnotes.canvas.ViewOverrides())
        private set

    /** The open note's effective View settings: [viewOverrides] resolved over [viewDefaults].
-  This is what the canvas, caches and thumbnails all consume. */
    var viewSettings by mutableStateOf(viewDefaults)
        private set

    /** The View menu's autoscroll. Never a View setting: it starts off in every note, and only its speed is remembered. */
    var autoScrollOn by mutableStateOf(false)
        private set

    /** Autoscroll speed in tenths of a paper millimetre per second. */
    var autoScrollSpeed by mutableStateOf(settings.prefs.autoScrollSpeed)
        private set

    private val autoScroll by lazy {
        com.xnotes.canvas.AutoScroll(
            state,
            held = { canvasTouched || controller.isFlinging },
            onMoved = { refreshView(); onRender() },
            onEnded = { setAutoScroll(false) },
        )
    }
    var rulerVisible by mutableStateOf(false)
        private set
    var wandEnabled by mutableStateOf(false)
        private set

    /**
- While true the open note is only read: the toolbar gives way to the reading islands, every
- pointer pans, and only bookmarks change. It lasts until the note closes; every note opens editable.
     */
    var readOnly by mutableStateOf(false)
        private set

    /** Told of every press on the pages, so chrome over them can put away what a tap elsewhere should. */
    var onCanvasPress: (() -> Unit)? = null

    /** Told of a tap on the pages that nothing on them took. */
    var onCanvasTap: (() -> Unit)? = null

    /** Told once a touch has dragged or pinched the pages past tap range. */
    var onCanvasDrag: (() -> Unit)? = null

    /** Read-only waits while this note records, since a recording stamps what is written. */
    val canReadOnly: Boolean get() = AudioRecording.session?.owner !== this

    /** Turn read-only on or off; on, whatever was being edited is let go of first. */
    fun toggleReadOnly() {
        val on = !readOnly
        if (canvasOpen || (on && !canReadOnly)) return
        if (on) {
            commitText()
            flowText.endSession()
            endTableEdit()
            tableMenu = null
            flowContextMenu = null
            markupMenu = null
            dismissContextMenu()
            clearPageSelection()
        }
        expectBarSpace()
        controller.readOnly = on
        readOnly = on
        view.requestRender()
    }

    /** Every note opens editable, so closing or swapping one ends read-only, with nothing to keep in place. */
    private fun endReadOnly() {
        controller.readOnly = false
        readOnly = false
        coverReadOnly = false
    }

    /** A docked bar on the top or left gives its room to the pages or takes it back: they keep their place on screen. */
    private fun expectBarSpace() {
        val look = toolbarLook
        if (look.floating || !noteOpen) return
        val px = barMetrics(look.size).thickness.value * state.devicePxPerDp
        when (look.position) {
            com.xnotes.settings.ToolbarPosition.TOP -> state.expectEdgeMove(top = true, px)
            com.xnotes.settings.ToolbarPosition.LEFT -> state.expectEdgeMove(top = false, px)
            else -> Unit
        }
    }

    var hasSelection by mutableStateOf(false)
        private set
    var shapeConfig by mutableStateOf(ShapeConfig())
        private set
    var message by mutableStateOf<String?>(null)
    /** A button the next [message] carries, such as Undo, with what it does. */
    var messageAction by mutableStateOf<Pair<String, () -> Unit>?>(null)

    /** Show [text], with [action] as a button on it. */
    fun say(text: String, action: Pair<String, () -> Unit>? = null) {
        messageAction = action
        message = text
    }

    /** Windows over the main screen that show [message] themselves, such as New note, which would hide it. */
    var messageHosts by mutableStateOf(0)

    /** Show [message] on [host], then clear it; its action, when it has one, runs if tapped. */
    suspend fun showMessage(host: androidx.compose.material3.SnackbarHostState) {
        val text = message ?: return
        val action = messageAction
        messageAction = null
        val result = host.showSnackbar(
            text, actionLabel = action?.first,
            duration = if (action != null) androidx.compose.material3.SnackbarDuration.Long else androidx.compose.material3.SnackbarDuration.Short,
        )
        if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) action?.second?.invoke()
        message = null
    }

    /** How many items wait in Trash in the current folder tree. */
    var trashCount by mutableStateOf(0)
        private set

    /** Bumped when files change behind the explorer's back (an undone trash, say), so it lists again. */
    var treeVersion by mutableStateOf(0)
        private set

    /** Bumped on every preferences change so open panes refresh (e.g. after an .scm import). */
    var prefsVersion by mutableStateOf(0)
        private set
    var editingField by mutableStateOf<EditingField?>(null)
        private set

    /** The floating text style bar's target (active box rect + style), or null when no box is active. */
    override var textBar by mutableStateOf<TextBar?>(null)
        private set

    /** Viewport rect to anchor the on-selection menu, or null when hidden. */
    var selectionMenu by mutableStateOf<com.xnotes.core.geometry.Rect?>(null)
        private set

    override val selectionMenuRect: com.xnotes.core.geometry.Rect? get() = selectionMenu

    /** Viewport rect to anchor the screenshot tool's "copy as image" menu, or null when hidden. */
    var screenshotMenu by mutableStateOf<com.xnotes.core.geometry.Rect?>(null)
        private set

    /** Long-press paste context menu target, or null when hidden. */
    override var contextMenu by mutableStateOf<ContextMenuTarget?>(null)
        private set
    var title by mutableStateOf(state.document.title)
        private set
    var dirty by mutableStateOf(false)
        private set

    /** True when a note is open (the editor is pushed on top of backstage); false = backstage is the
-  bare root of the stack. Starts false so every launch lands on home with no phantom note. */
    var noteOpen by mutableStateOf(false)
        private set

    /** True when the open document is an infinite canvas rather than a paged note, so the editor
-  layer hosts the GL canvas and its own chrome. Meaningful only while [noteOpen]. */
    var canvasOpen by mutableStateOf(false)
        private set

    private var infiniteOrNull: InfiniteEditor? = null

    /** The infinite canvas's orchestrator, built on first use. It hangs off this editor rather
-  than standing beside it so it can never race the temp-directory purge in this constructor,
-  which would delete an open note's live PDF and image files out from under it. */
    val infinite: InfiniteEditor
        get() = infiniteOrNull ?: InfiniteEditor(appContext).also {
            infiniteOrNull = it
            it.applyPalette(palette)
            // Both editors write inserted images into the same purged-on-launch temp dir.
            it.imageDir = imageDir
            it.onMessage = { m, action -> say(m, action) }
            it.tabsHud = { tabsHud() }
            for (t in ToolDefaults.persistedTools) it.setToolConfig(t, settings.configFor(t))
            it.armShapeConfig(settings.shapeConfig)
            it.toolbarColors = toolbarColors
            it.recentColors = settings.recentColors
            it.toolbarColorCount = toolbarColorCount
            it.toolbarLayout = canvasToolbarLayout
            it.showMinimap(settings.canvasMinimap)
            it.onMinimapToggled = { visible ->
                settings = settings.copy(canvasMinimap = visible)
                settingsRepo.save(settings)
                sibling?.infiniteOrNull?.showMinimap(visible)
            }
            it.pad.frontBuffering = !settings.prefs.disableFrontBuffering
            it.pickColor(activeColorIndex)
            // A style tuned on the canvas is the same style, so it persists through this editor.
            it.onToolStyleChanged = { settingsDirty = true }
            it.onSwatchColorChanged = { index, color -> adoptSwatchColor(index, color) }
            it.onSwatchRecolored = { index, color ->
                recolorSwatch(index, color)
                settingsDirty = true
            }
            // The new-canvas background lives in the settings file this editor owns.
            it.newCanvasBackground = newCanvasBackground
            it.onSaveNewCanvasBackground = { bg -> saveNewCanvasBackground(bg) }
            it.swatchStore = this
            it.onColorRemembered = { color ->
                settings = settings.rememberColor(color)
                it.recentColors = settings.recentColors
            }
            it.onSay = { text -> say(text) }
            it.view.onTwoFingerTap = { dispatchTapGesture(preferences.twoFingerTap) }
            it.view.onThreeFingerTap = { dispatchTapGesture(preferences.threeFingerTap) }
            it.view.onFourFingerTap = { dispatchTapGesture(preferences.fourFingerTap) }
        }

    /** Take on a swatch the canvas recoloured, so both bars show it and the next save keeps it. */
    private fun adoptSwatchColor(index: Int, color: Rgba) {
        if (index !in toolbarColors.indices) return
        toolbarColors = toolbarColors.toMutableList().also { it[index] = color }
        activeColorIndex = index
        controller.pickInk(color)
        settingsDirty = true
    }

    /** The canvas's autosave binding, the sibling of [autosaveUri] for the paged note. */
    var canvasAutosaveUri: String? = null
        private set

    /** The canvas siblings of [noteDebounceJob] / [noteWriteJob], for the same reasons. */
    private var canvasDebounceJob: kotlinx.coroutines.Job? = null
    private var canvasWriteJob: kotlinx.coroutines.Job? = null

    /**
- Read the `.xcanvas` at [uri] and push its editor on top of backstage. IO, so call it off the
- main thread; the model swap itself hops back to the main thread.
     */
    suspend fun openCanvasAsync(uri: String, name: String?): Boolean {
        val doc = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                appContext.contentResolver.openInputStream(android.net.Uri.parse(uri))?.use {
                    canvasCodec.read(it, imageDir)
                }?.also { it.created = settleCreated(uri, it.created) }
            }.getOrNull()
        } ?: return false
        openCanvasDocument(doc, uri, name)
        rememberOpened(uri, name)
        return true
    }

    private fun openCanvasDocument(
        doc: com.xnotes.core.infinite.InfiniteDocument,
        uri: String?,
        displayName: String?,
        fromSession: Boolean = false,
    ) {
        yieldPane()
        flushAutosave() // a paged note may be open underneath; do not leave its edits unwritten
        doc.path = uri
        doc.displayName = displayName
        val canvas = infinite
        canvas.replaceDocument(doc)
        canvas.applyPalette(palette)
        canvas.applyInputPrefs(
            settings.prefs.fingerDraws,
            controller.penButtonTool,
            controller.penButton2Tool,
            settings.prefs.zoomLockPan,
            settings.prefs.detectShapes,
            settings.prefs.scrollMomentum,
        )
        canvas.applyZoomRange(settings.prefs.canvasMinZoomPercent, settings.prefs.canvasMaxZoomPercent)
        canvas.onContentChanged = { scheduleCanvasAutosave() }
        // Only a canvas living under the granted folder autosaves; anything else is left alone,
        // matching how a note opened from outside the root behaves.
        canvasAutosaveUri = if (uri != null && browseRoot?.let { isUnderTree(uri, it) } == true) uri else null
        canvasAutosaveUri?.let { rememberStamp(it) }
        setAutoScroll(false)
        canvasOpen = true
        noteOpen = true
        canvas.recoverRecordings(fromSession)
        nowShowing()
    }

    /** Write [doc] to [uri] through a private temp, so a failed encode never truncates a good file. */
    private fun writeCanvasSafely(uri: String, doc: com.xnotes.core.infinite.InfiniteDocument): Boolean =
        synchronized(saveLock) {
            runCatching {
                val tmp = java.io.File.createTempFile("save", ".xcanvas", saveTmpDir)
                try {
                    java.io.FileOutputStream(tmp).use { canvasCodec.write(doc, it) }
                    // Opening the canvas truncates it, so the temp is opened first; see [copyOver].
                    val copied = com.xnotes.core.util.copyOver(tmp, copyBuffer) {
                        appContext.contentResolver.openOutputStream(android.net.Uri.parse(uri), "wt")
                    }
                    if (!copied) return@runCatching false
                    rememberStamp(uri, entriesIn(tmp))
                    true
                } finally {
                    tmp.delete()
                }
            }.getOrDefault(false)
        }

    private fun scheduleCanvasAutosave() {
        val uri = canvasAutosaveUri ?: return
        canvasDebounceJob?.cancel()
        canvasDebounceJob = autosaveScope.launch {
            kotlinx.coroutines.delay(1200L) // debounce: write after a short idle
            canvasWriteJob?.join() // wait out a write already going out rather than racing it
            val canvas = infiniteOrNull ?: return@launch
            val doc = canvas.document
            if (!doc.dirty) return@launch
            startCanvasWrite(uri, doc, doc.displayName ?: doc.title)
        }
    }

    /**
- The canvas sibling of [startNoteWrite], tracked as [canvasWriteJob] and never cancelled. The
- writer gets its own item list over the live items ([InfiniteDocument.snapshotForWrite]), taken
- here on the main thread; the bookkeeping stays on the live [doc].
     */
    private fun startCanvasWrite(
        uri: String,
        doc: com.xnotes.core.infinite.InfiniteDocument,
        title: String,
        onDone: (() -> Unit)? = null,
    ) {
        val snapshot = doc.snapshotForWrite()
        val wasDirty = doc.dirty
        doc.dirty = false // the snapshot holds these edits; see [startNoteWrite]
        canvasWriteJob = autosaveScope.launch {
            val res = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                saveCanvasGuarded(uri, snapshot, title, doc)
            }
            if (res != null) {
                if (infiniteOrNull?.document === doc) res.fork?.let { adoptCanvasFork(it) }
                invalidateThumb(res.uri)
            } else if (wasDirty) {
                doc.dirty = true // nothing was written; the edits are still unsaved, on screen or set aside
            }
            onDone?.invoke()
        }
    }

    /** Start writing the open canvas to its file; a no-op when it is not a folder canvas or not
-  dirty. The sibling of [flushAutosave]: [startCanvasWrite] snapshots on the main thread and
-  puts the bytes out on IO, so pausing over a dense canvas never blocks on SAF. */
    fun flushCanvasAutosave() {
        canvasDebounceJob?.cancel() // only the debounce; a write already going out is left to finish
        val uri = canvasAutosaveUri ?: return
        val doc = infiniteOrNull?.document ?: return
        if (!doc.dirty) return
        startCanvasWrite(uri, doc, doc.displayName ?: doc.title)
    }

    /**
- Flush the open canvas to its folder file off the main thread, then run [onDone] on the main
- thread. Shows the "Saving your notes…" overlay while it runs when [showOverlay]. Runs [onDone]
- at once (no save) when the canvas isn't a folder canvas or isn't dirty, so the common case
- stays instant. The sibling of [flushThen], for the same reason: a dense canvas takes long
- enough to write that doing it on the main thread freezes the UI on close.
     */
    private fun flushCanvasThen(showOverlay: Boolean, onDone: () -> Unit) {
        canvasDebounceJob?.cancel()
        val uri = canvasAutosaveUri
        val doc = infiniteOrNull?.document
        if (uri == null || doc == null || !doc.dirty) { onDone(); return }
        val title = doc.displayName ?: doc.title
        if (showOverlay) savingNote = true
        autosaveScope.launch {
            canvasWriteJob?.join() // a write already going out finishes first; it may be all there was
            if (!doc.dirty) { savingNote = false; onDone(); return@launch }
            startCanvasWrite(uri, doc, title) {
                savingNote = false
                onDone()
            }
        }
    }

    /** Bumped whenever page content changes, to refresh thumbnails. */
    var contentVersion by mutableStateOf(0)
        private set

    /** Bumped when the bookmark list changes. */
    var bookmarkVersion by mutableStateOf(0)
        private set

    /** The open PDF's extracted outline (its table of contents), empty for non-PDF notes or PDFs with
-  no outline. Parsed off-thread on document open; [tocVersion] bumps when it arrives. */
    private var toc: List<com.xnotes.platform.PdfOutlineEntry> = emptyList()
    val tableOfContents: List<com.xnotes.platform.PdfOutlineEntry> get() = toc
    var tocVersion by mutableStateOf(0)
        private set

    /** The outline entries folded shut in the Contents tab, by index; a new outline opens unfolded. */
    var tocFolded by mutableStateOf<Set<Int>>(emptySet())

    /** Bumped when the side-panel thumbnails must re-render (rotation or PDF filter change).
-  Observed by the thumbnail producer. */
    var pdfThumbTick by mutableStateOf(0)
        private set

    /** Pages the side panel has selected, by **identity** so reorder/delete never breaks the set. */
    private val selectedPages = mutableStateListOf<Page>()

    /** Deep-cloned pages held for paste (cleared when the document changes). A snapshot list so
-  paste affordances recompose when it gains/loses contents. */

    /** The current document's storage location (a SAF content URI string), or null. */
    val currentUri: String? get() = state.document.path

    /** The bookmarks in page order; ones on the same page keep the order they were made in. */
    val bookmarks: List<Bookmark> get() = state.document.bookmarks.sortedBy { it.page }

    val controller: InteractionController = InteractionController(
        state,
        history,
        textMeasurer,
        requestRender = { onRender() },
        onContentChanged = { refreshContent() },
        onViewChanged = { refreshView() },
        onPinchEngaged = { zoomPillShown++ },
        onSelectionChanged = { selected -> hasSelection = selected; flowSelTick++; refreshTextBar() },
        onToolChanged = { t ->
            tool = t
            if (t != Tool.TEXT) {
                endTableEdit()
                tableMenu = null
            }
        },
        onTextEditStart = { field -> editingField = field; refreshTextBar() },
        onTextEditEnd = { editingField = null; refreshTextBar() },
        onSelectionMenu = { rect -> selectionMenu = rect },
        onScreenshotMenu = { rect -> screenshotMenu = rect },
        onContextMenu = { vp, content, locked -> contextMenu = ContextMenuTarget(vp.x, vp.y, content, locked) },
        onAddPageAtEnd = { addPageAtEnd() },
        onHaptic = { runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS) } },
    )

    /**
- Accents from a physical keyboard's dead keys, composed through the layout the user
- selected. Declared ahead of [flowText] because its caret callback clears the latch.
     */
    private val deadKeys = DeadKeyLatch { accent, ch ->
        android.view.KeyCharacterMap.getDeadChar(accent, ch)
    }

    val flowText: FlowTextController = FlowTextController(
        state,
        history,
        flow = { state.document.flow },
        frame = { publishedFlow?.frame },
        slotHeight = { flowLayout.defaultSlotHeight(state.document.flow) },
        onChanged = { live -> onFlowChanged(live) },
        onFlushed = { onFlowFlushed() },
        onSessionChanged = { active -> onFlowSessionChanged(active) },
        onViewChanged = { refreshView() },
        requestRender = { onRender() },
    ).also { ctrl ->
        controller.flowText = ctrl
        controller.boxReveal = { para -> revealedMathIn(para) }
        controller.onBoxTyping = { typing ->
            boxTyping = typing
            boxRevealedMath = -1L
            flowSelTick++
        }
        ctrl.onHaptic = {
            runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS) }
        }
        ctrl.onCaretChanged = {
            flowSelTick++
            flowContextMenu = null
            deadKeys.clear()
            // A dismissal only covers the slash it was made against: stepping back onto
            // or before it means the user is starting over, so the menu may open again.
            slashDismissed = slashDismissed?.takeIf { d ->
                val at = ctrl.selection.normalized().start
                at.para == d.para && at.offset > d.offset
            }
            emojiDismissed = emojiDismissed?.takeIf { d ->
                val at = ctrl.selection.normalized().start
                at.para == d.para && at.offset > d.offset
            }
            // Typing re-filters the menu, so any arrowed-to row stops meaning anything.
            slashSelected = -1
            emojiSelected = -1
            // Walking out of a formula is what releases the edge it was held at.
            if (mathHeld >= 0L && !heldMathHoldsCaret()) mathHeld = -1L
            // Opening or closing a formula changes how the paragraph is shaped,
            // not just where the caret sits, so the frame has to be laid out
            // again. Nothing else here does: a caret move cannot otherwise
            // reshape. The comparison is against what is published rather than
            // what was last asked for, because an edit lays out before it moves
            // the caret and can leave a frame behind that neither one matches.
            val box = ctrl.box
            if (box != null) {
                // A box sets its own text: opening or closing a formula there is its layout's to redo.
                val key = revealedMathKey()
                if (key != boxRevealedMath) {
                    boxRevealedMath = key
                    box.item.reflow()
                    onRender()
                }
            } else if (revealedMathKey() != revealedMath) {
                republishFlow(invalidate = true)
                onRender()
            }
        }
        ctrl.onSlashEnter = { commitSlashMenu() }
        ctrl.onEmojiEnter = { commitEmojiMenu() }
        ctrl.styleAt = { pos -> mathStyleAt(pos) }
        ctrl.onContextMenu = { viewport -> flowContextMenu = flowMenuAnchor(viewport) }
        ctrl.gated = { tableEditLive() }
        ctrl.onTableHold = { table ->
            tableMenu = table
            tableChromeTick++
        }
        ctrl.onGatedTap = { endTableEdit() }
        ctrl.caretMetricsFor = { style ->
            val flow = ctrl.surface.flow
            val para = flow.paragraphs.getOrNull(ctrl.selection.normalized().start.para) ?: Paragraph()
            textMeasurer.metrics(com.xnotes.core.text.resolveFont(flow, para, style))
        }
    }

    /** Bumped whenever the flow caret/selection or pending style moves (the format bar keys on it). */
    var flowSelTick by mutableStateOf(0)
        private set

    /** The text the caret is in: a text box's while one is being typed in, else the note's own. */
    private val liveFlow: com.xnotes.core.text.TextFlow get() = flowText.surface.flow

    /** True while a text box is being typed in (drives the format strip and Back). */
    var boxTyping by mutableStateOf(false)
        private set

    private val flowInput = com.xnotes.canvas.FlowInput(view, flowText, { flowText.surface.flow })
        .also {
            view.flowInput = it
            it.onPaste = { pastePlainAtCaret() }
            it.onBackspaceSpecial = { flowBackspaceSpecial() }
            it.onForwardDeleteSpecial = { flowForwardDeleteSpecial() }
        }

    /** True while the inline text caret session is live (drives the bottom format bar/IME). */
    var flowEditingActive by mutableStateOf(false)
        private set

    /** The PDF text of note pages, read through the open PDF's text cache. */
    private val pdfTexts = object : com.xnotes.canvas.PdfTextSource {
        private fun pdfPageOf(page: Int): Int? = state.document.pages.getOrNull(page)?.pdfKey

        override fun peek(page: Int) = pdfPageOf(page)?.let { pdfSource?.text?.peek(it) }

        override fun prefetch(page: Int) {
            pdfPageOf(page)?.let { pdfSource?.text?.prefetch(it) }
        }

        override fun request(page: Int, onReady: (com.xnotes.core.pdf.PageText?) -> Unit) {
            val src = pdfSource
            val pdf = pdfPageOf(page)
            if (src == null || pdf == null) return onReady(null)
            src.text.request(pdf) { text -> view.post { if (pdfSource === src) onReady(text) } }
        }
    }

    val pdfText = com.xnotes.canvas.PdfTextController(
        state, pdfTexts, onViewChanged = { refreshView() }, requestRender = { onRender() },
    ).also { ctrl ->
        controller.pdfText = ctrl
        ctrl.onHaptic = {
            runCatching { view.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS) }
        }
        ctrl.onSettled = { pdfTextMenu = ctrl.menuAnchor() }
        ctrl.onCleared = { pdfTextMenu = null }
        ctrl.onMarked = { sel -> controller.configFor(Tool.MARKUP).markupMode.type?.let { markSelection(sel, it) } }
        ctrl.drawMark = { r, page, quads ->
            val cfg = controller.configFor(Tool.MARKUP)
            val type = cfg.markupMode.type
            val p = state.document.pages.getOrNull(page)
            if (type != null && p != null) {
                val mark = TextMarkup("", type, controller.inkColor.withAlpha(255), cfg.markupIntensity, quads, "", null, 0L, 0L)
                markupOverlay.paintOn(r, page, p, listOf(mark))
            }
        }
    }

    /** Marks the PDF text selection as [type]: the selection bar's mark buttons. */
    fun markPdfSelection(type: MarkupType) {
        pdfText.selection?.let { markSelection(it, type) }
    }

    /** Marks [sel] as [type] in the active ink colour, a markup on each page it covers, as one undo step. */
    fun markSelection(sel: com.xnotes.core.pdf.TextSelection, type: MarkupType) {
        val intensity = controller.configFor(Tool.MARKUP).markupIntensity
        val color = controller.inkColor
        readPdfTexts(sel.start.page..sel.end.page) { texts ->
            pdfText.clear()
            val made = com.xnotes.core.pdf.Markups.of(sel, { texts[it] }, type, color, intensity, System.currentTimeMillis())
            val pages = state.document.pages
            val steps = made.groupBy({ it.first }, { it.second })
                .mapNotNull { (i, marks) -> pages.getOrNull(i)?.let { AddMarkups(it, marks) } }
            if (steps.isNotEmpty()) applyMarkupEdit(steps.singleOrNull() ?: CompositeCommand(steps))
        }
    }

    /** A markup's tap menu: the markup on note page [page], where it shows in the viewport, and the link under the tap. */
    class MarkupMenu(val page: Int, val markup: TextMarkup, val anchor: Rect, val openLink: (() -> Unit)?)

    /** The open markup menu, or null. */
    var markupMenu by mutableStateOf<MarkupMenu?>(null)
        private set

    /** The markup whose note is being written, or null. */
    var markupNote by mutableStateOf<MarkupMenu?>(null)
        private set

    /** What a tap lands on: [markup] on note page [page], and the tap in its page space when it is on the markup itself. */
    private class MarkupHit(val page: Int, val markup: TextMarkup, val local: Pt?)

    /** The markup a tap at viewport [at] lands on: a note icon first, being drawn on top, then the topmost markup there. */
    private fun markupHit(at: Pt): MarkupHit? {
        noteIcons.at(at)?.let { return MarkupHit(it.page, it.markup, null) }
        val content = state.viewportToContent(at)
        val pageIndex = state.pageIndexAtContent(content) ?: return null
        val page = state.document.pages.getOrNull(pageIndex) ?: return null
        if (page.markups.isEmpty()) return null
        val local = state.toPageSpace(pageIndex, content)
        // Markups lie on the page as it was before room was inserted, and room holds none.
        val at = page.sourcePoint(local) ?: return null
        val ptPerPx = 72.0 / state.document.dpi
        val m = MarkupPainter.markupAt(page.markups, at.x * ptPerPx, at.y * ptPerPx, markupSlopPt()) ?: return null
        return MarkupHit(pageIndex, m, at)
    }

    /** How far off a markup or a written address a tap may land, in points at the current zoom. */
    private fun markupSlopPt(): Double = AUTO_LINK_SLOP_DP * state.devicePxPerDp / state.zoom * 72.0 / state.document.dpi

    /**
- A tap at viewport [at] on a markup: one with a note shows the note first and its menu on the
- next tap; any other opens its menu, with "Open link" when [withLink] and a link lies under the
- tap. False when no markup is there.
     */
    private fun tapMarkup(at: Pt, withLink: Boolean): Boolean {
        val hit = markupHit(at) ?: return false
        val anchor = markupAnchor(hit.page, hit.markup) ?: return false
        if (hit.markup.note != null && notePeek?.markup !== hit.markup) {
            markupMenu = null
            notePeekSize = null
            notePeek = NotePeek(hit.page, hit.markup, anchor, state.viewportW, state.viewportH)
            return true
        }
        notePeek = null
        val local = hit.local
        val ptPerPx = 72.0 / state.document.dpi
        val link = if (withLink && local != null) {
            linkOpener(state.document.pages[hit.page], (local.x * ptPerPx).toFloat(), (local.y * ptPerPx).toFloat(), markupSlopPt().toFloat())
        } else {
            null
        }
        markupMenu = MarkupMenu(hit.page, hit.markup, anchor, link)
        return true
    }

    /** Opens the link at ([x], [y]) in points on [page]'s PDF page, an annotation's or an address in its text; null for none known yet. */
    private fun linkOpener(page: Page, x: Float, y: Float, slop: Float): (() -> Unit)? {
        val src = pdfSource ?: return null
        val pdfIdx = page.pdfKey ?: return null
        if (src.hasLinks(pdfIdx)) src.linkAt(pdfIdx, x, y)?.let { return { followLink(it) } }
        val text = src.text.peek(pdfIdx) ?: return null
        val link = com.xnotes.core.pdf.PageLinks.at(text, x, y, slop) ?: return null
        return { openUrl(link.uri) }
    }

    /** [m] on note page [pageIndex] in viewport px, its note icon included, for its menu to stand by; null when off the layout. */
    private fun markupAnchor(pageIndex: Int, m: TextMarkup): Rect? {
        val b = MarkupPainter.bounds(m) ?: return null
        if (pageIndex !in state.pageRects.indices) return null
        val s = state.document.dpi / 72.0
        val shown = state.document.pages[pageIndex].displayRects(Rect(b.x * s, b.y * s, b.w * s, b.h * s))
        if (shown.isEmpty()) return null
        val c = state.fromPageSpaceRect(pageIndex, shown.reduce { acc, r -> acc.union(r) })
        val tl = state.contentToViewport(Pt(c.left, c.top))
        val br = state.contentToViewport(Pt(c.right, c.bottom))
        val marks = Rect(tl.x, tl.y, br.x - tl.x, br.y - tl.y)
        if (m.note == null) return marks
        return noteIcons.iconOf(pageIndex, m)?.let { marks.union(noteIcons.bounds(it)) } ?: marks
    }

    fun dismissMarkupMenu() {
        markupMenu = null
    }

    /** A markup's note shown by a tap: the markup on note page [page], and where it and the view stood then, in px. */
    class NotePeek(val page: Int, val markup: TextMarkup, val openedAt: Rect, val viewW: Int, val viewH: Int)

    /** The note on show, or null. */
    var notePeek by mutableStateOf<NotePeek?>(null)
        private set

    /** Bumped as the view moves, so the note's window moves with its markup. */
    var notePeekTick by mutableStateOf(0)
        private set

    /** The note window's size in px as last laid out; null until it is. */
    private var notePeekSize: Pair<Int, Int>? = null

    fun notePeekLaidOut(w: Int, h: Int) {
        notePeekSize = w to h
    }

    /**
- Where the note's window goes in viewport px, [w] by [h]: above its markup and icon as the menu
- goes (below when there was no room above), centred on it but on screen, as it opened; from then
- on it moves with the markup. Null when the markup is not laid out.
     */
    fun notePeekRect(w: Int, h: Int): Rect? {
        val peek = notePeek ?: return null
        val now = markupAnchor(peek.page, peek.markup) ?: return null
        val open = peek.openedAt
        val gap = NOTE_PEEK_GAP_DP * state.devicePxPerDp
        val margin = NOTE_PEEK_MARGIN_DP * state.devicePxPerDp
        val above = open.top - gap - h >= margin
        val x = (open.centerX - w / 2.0).coerceIn(margin, maxOf(margin, peek.viewW - w - margin))
        val y = (if (above) open.top - gap - h else open.bottom + gap).coerceIn(margin, maxOf(margin, peek.viewH - h - margin))
        val dy = if (above) now.top - open.top else now.bottom - open.bottom
        return Rect(x + now.centerX - open.centerX, y + dy, w.toDouble(), h.toDouble())
    }

    /** Keeps the note's window with its markup as the view moves; it goes with the markup, or once out of view. */
    private fun followNotePeek() {
        val peek = notePeek ?: return
        val page = state.document.pages.getOrNull(peek.page)
        if (page == null || page.markups.none { it === peek.markup } || peek.page !in state.drawablePageRange()) {
            notePeek = null
            return
        }
        notePeekTick++
        val (w, h) = notePeekSize ?: return
        val r = notePeekRect(w, h)
        if (r == null || !r.intersects(Rect(0.0, 0.0, state.viewportW.toDouble(), state.viewportH.toDouble()))) notePeek = null
    }

    /** A tap anywhere at viewport [at]: the note on show goes unless the tap is on its markup. */
    private fun tapClosesNotePeek(at: Pt): Boolean {
        val peek = notePeek ?: return false
        if (markupHit(at)?.markup === peek.markup) return false
        notePeek = null
        return true
    }

    /** Puts [after] in the menu markup's place as one undo step, and closes the menu. */
    private fun replaceMenuMarkup(after: (TextMarkup) -> TextMarkup) {
        val menu = markupMenu ?: markupNote ?: return
        markupMenu = null
        val page = state.document.pages.getOrNull(menu.page) ?: return
        if (page.markups.none { it === menu.markup }) return
        applyMarkupEdit(ReplaceMarkup(page, menu.markup, after(menu.markup)))
    }

    /** Recolours the menu's markup; the toolbar's colour stays as it is. */
    fun recolorMarkup(color: Rgba) = replaceMenuMarkup { it.copy(color = color.withAlpha(255), modified = System.currentTimeMillis()) }

    fun retypeMarkup(type: MarkupType) = replaceMenuMarkup { it.copy(type = type, modified = System.currentTimeMillis()) }

    fun deleteMarkup() {
        val menu = markupMenu ?: return
        markupMenu = null
        val page = state.document.pages.getOrNull(menu.page) ?: return
        if (page.markups.none { it === menu.markup }) return
        applyMarkupEdit(RemoveMarkup(page, menu.markup))
    }

    /** Copies the text the menu's markup marks, as it was when marked. */
    fun copyMarkupText() {
        val menu = markupMenu ?: return
        markupMenu = null
        val cm = appContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText(appContext.getString(R.string.copy), menu.markup.text))
    }

    fun openMarkupLink() {
        val open = markupMenu?.openLink ?: return
        markupMenu = null
        open()
    }

    /** Opens the menu markup's note to read or write. */
    fun editMarkupNote() {
        markupNote = markupMenu ?: return
        markupMenu = null
    }

    /** Keeps [text] as the note being written (none when blank) and closes it. */
    fun saveMarkupNote(text: String) {
        val note = text.replace("
", "
").takeIf { it.isNotBlank() }
        if (note != markupNote?.markup?.note) replaceMenuMarkup { it.copy(note = note, modified = System.currentTimeMillis()) }
        markupNote = null
    }

    fun dismissMarkupNote() {
        markupNote = null
    }

    /** The PDF text of note [pages], read where the cache let it go, handed to [then] on the main thread once all is in. */
    private fun readPdfTexts(pages: IntRange, then: (Map<Int, com.xnotes.core.pdf.PageText>) -> Unit) {
        val got = HashMap<Int, com.xnotes.core.pdf.PageText>()
        val missing = ArrayList<Int>()
        for (p in pages) {
            val t = pdfTexts.peek(p)
            if (t != null) got[p] = t else if (state.document.pages.getOrNull(p)?.pdfPage != null) missing += p
        }
        if (missing.isEmpty()) return then(got)
        var left = missing.size
        for (p in missing) {
            pdfTexts.request(p) { t ->
                if (t != null) got[p] = t
                if (--left == 0) then(got)
            }
        }
    }

    private val searchTints = com.xnotes.canvas.SearchTints(
        state, pdfTexts, frame = { publishedFlow?.frame }, onViewChanged = { refreshView() }, requestRender = { onRender() },
    ).also { controller.searchTints = it }

    private val markupOverlay = com.xnotes.canvas.MarkupOverlay(state) { pdfPageFilter() }.also {
        controller.markupOverlay = it
        controller.pdfFilter = { pdfPageFilter() }
    }

    private val noteIcons = com.xnotes.canvas.NoteIcons(state).also { controller.noteIcons = it }

    /** Viewport bounds the PDF text selection's menu anchors to, or null when it is hidden. */
    var pdfTextMenu by mutableStateOf<Rect?>(null)
        private set

    /** Whether a pointer is on the canvas; the PDF text menu waits for none before it shows again. */
    private var canvasTouched = false

    private val showPdfTextMenu = Runnable {
        if (!canvasTouched && pdfText.selection != null) pdfTextMenu = pdfText.menuAnchor()
    }

    /** Hides the PDF text menu while the view moves under it, showing it again once it settles. */
    private fun settlePdfTextMenu() {
        if (pdfText.selection == null) return
        pdfTextMenu = null
        view.removeCallbacks(showPdfTextMenu)
        view.postDelayed(showPdfTextMenu, PDF_TEXT_MENU_SETTLE_MS)
    }

    fun dismissPdfTextMenu() {
        pdfTextMenu = null
    }

    /**
- Hands the PDF text selection to [use] on the main thread, as copied (see [TextSelection.text]).
- Pages whose text the cache let go are read again off the main thread first.
     */
    private fun withPdfSelectionText(use: (String) -> Unit) {
        val sel = pdfText.selection ?: return
        val src = pdfSource ?: return
        val pdfPages = (sel.start.page..sel.end.page).associateWith { state.document.pages.getOrNull(it)?.pdfKey }
        if (pdfPages.values.all { it == null || src.text.peek(it) != null }) {
            use(sel.text { page -> pdfPages[page]?.let { src.text.peek(it) } })
            return
        }
        autosaveScope.launch {
            val text = withContext(Dispatchers.IO) { sel.text { page -> pdfPages[page]?.let { src.text.get(it) } } }
            if (pdfSource === src) use(text)
        }
    }

    /** Copies the PDF text selection, raw: the PDF's own order, line breaks and hyphens. */
    fun copyPdfText() {
        withPdfSelectionText { text ->
            val cm = appContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                as? android.content.ClipboardManager ?: return@withPdfSelectionText
            runCatching { cm.setPrimaryClip(android.content.ClipData.newPlainText("xnotes text", text)) }
        }
        pdfText.clear()
    }

    /** The apps that act on selected text ("Translate", "Search" and the like): label and activity. */
    fun pdfTextActions(): List<Pair<String, android.content.ComponentName>> {
        val pm = appContext.packageManager
        val query = android.content.Intent(android.content.Intent.ACTION_PROCESS_TEXT).setType("text/plain")
        val found = if (android.os.Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(query, android.content.pm.PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(query, 0)
        }
        return found.map { it.loadLabel(pm).toString() to android.content.ComponentName(it.activityInfo.packageName, it.activityInfo.name) }
    }

    /** Hands the PDF text selection to [app] read-only, as a read-only text field would. */
    fun processPdfText(app: android.content.ComponentName) {
        withPdfSelectionText { text ->
            val intent = android.content.Intent(android.content.Intent.ACTION_PROCESS_TEXT)
                .setType("text/plain")
                .setComponent(app)
                .putExtra(android.content.Intent.EXTRA_PROCESS_TEXT, text.take(PROCESS_TEXT_MAX))
                .putExtra(android.content.Intent.EXTRA_PROCESS_TEXT_READONLY, true)
            runCatching { viewContext.startActivity(intent) }
        }
        pdfText.clear()
    }

    /** The clipboard's text content, or null. */
    private fun clipboardText(): String? {
        val cm = appContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
            as? android.content.ClipboardManager ?: return null
        val clip = cm.primaryClip?.takeIf { it.itemCount > 0 } ?: return null
        return clip.getItemAt(0).coerceToText(appContext)?.toString()?.takeIf { it.isNotEmpty() }
    }

    fun clipboardHasText(): Boolean = com.xnotes.platform.SystemClipboard.hasText(appContext)

    /** Viewport bounds the flow-editing action bar anchors to, or null when closed. */
    var flowContextMenu by mutableStateOf<Rect?>(null)
        private set

    fun dismissFlowContextMenu() {
        flowContextMenu = null
    }

    /** The flow selection's viewport bounds (the caret's rect when collapsed). */
    private fun flowMenuAnchor(fallback: Pt): Rect {
        val sel = flowText.selection.normalized()
        val surface = flowText.surface
        val rects = surface.frame?.let { f ->
            val local = if (sel.collapsed) listOfNotNull(f.caretRect(sel.end)) else f.selectionRects(sel)
            local.mapNotNull { (pi, r) -> surface.toContent(pi, r) }
        }.orEmpty()
        if (rects.isEmpty()) return Rect(fallback.x, fallback.y, 0.0, 0.0)
        val tl = state.contentToViewport(Pt(rects.minOf { it.left }, rects.minOf { it.top }))
        val br = state.contentToViewport(Pt(rects.maxOf { it.right }, rects.maxOf { it.bottom }))
        return Rect(tl.x, tl.y, br.x - tl.x, br.y - tl.y)
    }

    /** Paste the clipboard's text verbatim at the flow caret. */
    fun pastePlainAtCaret() {
        if (!flowText.active) return
        val text = clipboardText() ?: return
        flowText.replaceExternal(flowText.selection, text)
    }

    /** Parse the clipboard's text as markdown and paste it at the caret's font size. */
    fun pasteMarkdownAtCaret() {
        if (flowText.box != null) return pastePlainAtCaret() // tables, code and quotes have no place in a box
        if (!flowText.active) return
        val text = clipboardText() ?: return
        val caretSize = flowCaretStyle().sizePt
        val paras = com.xnotes.core.text.MarkdownParser.parse(text, newTableDefaults.style, toolbarInk())
        if (caretSize != null) {
            for (p in paras) {
                if (p.headingLevel > 0) continue // its level sizes it
                for (run in p.runs) {
                    if (run.style.sizePt == null) run.style = run.style.copy(sizePt = caretSize)
                }
            }
        }
        // Pasted tables arrive with their text, so their columns can be fitted up front.
        val frame = publishedFlow?.frame
        val page = frame?.caretRect(flowText.selection.end)?.first ?: 0
        frame?.pages?.getOrNull(page)?.contentRect?.w?.let { width ->
            val cells = CellIndex(paras)
            for (b in cells.tables) {
                b.table.widths = flowLayout.fitColumns(state.document.flow, b.grid(paras), b.table.style, width)
            }
        }
        insertFlowParagraphs(paras)
    }

    /** Paste the clipboard's text as a code block, at the caret's font size. */
    fun pasteAsCodeAtCaret() {
        if (flowText.box != null) return pastePlainAtCaret()
        if (!flowText.active) return
        val text = clipboardText() ?: return
        val lang = settings.prefs.defaultCodeLanguage.takeIf { it != "plain" } ?: ""
        val style = CharStyle(sizePt = flowCaretStyle().sizePt)
        insertFlowParagraphs(
            text.split('
').map { line ->
                Paragraph(
                    if (line.isEmpty()) mutableListOf() else mutableListOf(com.xnotes.core.text.Run(line, style)),
                    codeLang = lang,
                )
            },
        )
    }

    /**
- Splice ready-made paragraphs at the caret as one undo step (rich paste). Inside a
- table cell they join the cell as plain rich text (a pasted table flattens); in body
- text any pasted table gets the empty lines it needs around it.
     */
    private fun insertFlowParagraphs(input: List<Paragraph>) {
        if (input.isEmpty()) return
        flowText.flushBurst()
        val flow = state.document.flow
        val ed = FlowEditor(flow)
        val cmds = mutableListOf<Command>()
        val sel = flowText.selection.normalized()
        var p = sel.start
        if (!sel.collapsed) {
            val (c, np) = ed.replaceRange(sel, "")
            c?.let(cmds::add)
            p = np
        }
        val caretPara = flow.paragraphs.getOrNull(p.para)
        val cellTable = caretPara?.table
        var paras: List<Paragraph> = if (cellTable == null) input else input.onEach {
            it.table = cellTable
            it.cellStart = false
            it.list = ListKind.NONE
            it.checked = false
            it.codeLang = null
            it.indent = 0
            it.rule = false
            it.breakBefore = false
            it.listStart = null
            it.quote = null
        }
        val lastIndex: Int
        when {
            caretPara == null -> {
                paras = withTableSeparators(paras, null, null)
                cmds.add(ed.insertParagraphs(0, paras))
                lastIndex = paras.size - 1
            }
            cellTable != null && caretPara.length == 0 -> {
                paras.first().cellStart = caretPara.cellStart
                cmds.add(ed.replaceParagraphs(p.para, 1, paras))
                lastIndex = p.para + paras.size - 1
            }
            caretPara.length == 0 && caretPara.isDefaultStyle() -> {
                // Pasting on an empty plain line replaces it, so no stray blank stays above.
                paras = withTableSeparators(paras, flow.paragraphs.getOrNull(p.para - 1), flow.paragraphs.getOrNull(p.para + 1))
                cmds.add(ed.replaceParagraphs(p.para, 1, paras))
                lastIndex = p.para + paras.size - 1
            }
            else -> {
                val (c2, _) = ed.replaceRange(FlowRange.caret(p), "
")
                c2?.let(cmds::add)
                paras = withTableSeparators(paras, flow.paragraphs.getOrNull(p.para), flow.paragraphs.getOrNull(p.para + 1))
                cmds.add(ed.insertParagraphs(p.para + 1, paras))
                lastIndex = p.para + paras.size
            }
        }
        val cmd = if (cmds.size == 1) cmds[0] else CompositeCommand(cmds)
        val caretTo = FlowPos(lastIndex, flow.paragraphs.getOrNull(lastIndex)?.length ?: 0)
        flowText.commitEdit(cmd, caretTo)
    }

    /**
- A flow mutation landed. While the session is live the flow is lifted out of the
- caches, so keystrokes only republish the layout snapshot and repaint; everything
- else (checkbox taps, menu pastes, session-less edits) takes the full invalidate +
- refresh path so the baked layer and chrome follow.
     */
    private fun onFlowChanged(live: Boolean) {
        tableMenu = null
        state.document.dirty = true
        republishFlow(invalidate = !live)
        if (live) onRender() else refreshContent()
    }

    /** A burst landed. */
    private fun onFlowFlushed() {
        refreshContent()
    }

    private fun onFlowSessionChanged(active: Boolean) {
        flowEditingActive = active
        deadKeys.clear()
        if (active) {
            flowInput.startSession()
        } else {
            flowContextMenu = null
            flowInput.endSession()
            // A session ended from outside (Escape) while a box was being typed in ends that typing too.
            if (controller.editingItem != null) controller.commitTextEdit(select = true)
            refreshContent()
        }
        onRender()
    }

    /**
- A repaint was asked for. While the front buffer owns the stroke under the pen the canvas is not
- drawing that ink and keeps its last recording, but the window still posts a frame: some devices
- only composite the pad when another layer queues a buffer, and show nothing until pen up
- otherwise. Invalidating the container re-renders the canvas without calling its onDraw.
     */
    private fun onRender() {
        if (controller.frontInk?.live == true) surfaces.postInvalidateOnAnimation() else view.requestRender()
    }

    /** Formulas set off the main thread landing: a box moves the layout, a raster only repaints. */
    private val mathLanded = com.xnotes.platform.MathRendering.Listener { sized, idle -> onMathLanded(sized, idle) }

    /** Set when a side-panel thumbnail stood in for a formula, so they render again once it lands. */
    @Volatile private var thumbsAwaitMath = false

    init {
        com.xnotes.platform.MathRendering.addListener(mathLanded)
        if (pane == Pane.PRIMARY) reloadTemplateLibrary()
        view.input = { ev ->
            // Any fresh canvas touch quietly retires the flow action bar and still does its job.
            when (ev.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    flowContextMenu = null
                    tableMenu = null
                    pdfTextMenu = null
                    markupMenu = null
                    canvasTouched = true
                    onCanvasPress?.invoke()
                }
                android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                    canvasTouched = false
                    settlePdfTextMenu()
                }
            }
            controller.onTouch(ev)
        }
        view.onTwoFingerTap = { dispatchTapGesture(preferences.twoFingerTap) }
        view.onThreeFingerTap = { dispatchTapGesture(preferences.threeFingerTap) }
        view.onFourFingerTap = { dispatchTapGesture(preferences.fourFingerTap) }
        view.hover = { controller.onHover(it) }
        view.genericMotion = { controller.onGenericMotion(it) }
        view.drawOverlay = { renderer, _ -> controller.drawOverlay(renderer) }
        controller.frontInk = com.xnotes.canvas.FrontInk(state, view, pad)
        pad.onSurfaceLost = { controller.frontInk?.surfaceLost() }
        view.debugOverlay.frontHud = { controller.frontInk?.hud }
        view.debugOverlay.autoScrollHud = { if (autoScrollOn) autoScroll.secondsToEnd() else null }
        view.debugOverlay.tabsHud = { tabsHud() }
        view.afterLayout = { refreshView() }
        view.onScrollbarScrolled = { refreshView() }
        // The canvas starts at built-in defaults; push any non-default global View settings
        // (mode/rotation/scroll direction/scrollbar) into it before the first document lands.
        onViewSettingsChanged(com.xnotes.canvas.ViewSettings(), viewSettings)
        view.onKey = { e -> e.action == android.view.KeyEvent.ACTION_DOWN && handleKeyDown(e) }
        controller.clipboardHasImage = { com.xnotes.platform.SystemClipboard.hasImage(appContext) }
        controller.onMarkupTap = { at, withLink -> tapMarkup(at, withLink) }
        controller.onTap = { at -> tapClosesNotePeek(at) }
        controller.onBareTap = { onCanvasTap?.invoke() }
        controller.onBookmarkCorner = { toggleBookmark(it) }
        controller.onUserDraggedView = { onCanvasDrag?.invoke() }
        controller.onAudioTap = { pageIndex, local -> tapAudio(pageIndex, local) }
        controller.onUserMovedView = { AudioPlayback.userMoved(this) }
        // Whatever is added while this note records takes the recording's moment.
        history.onPush = { command -> AudioRecording.stamp(this, command.added()) }
        controller.onLinkTap = onLinkTap@{ pageIndex, pageLocal ->
            flowLinkAt(pageIndex, pageLocal)?.let {
                openUrl(it)
                return@onLinkTap true
            }
            val src = pdfSource ?: return@onLinkTap false
            val page = state.document.pages.getOrNull(pageIndex) ?: return@onLinkTap false
            val pdfIdx = page.pdfKey ?: return@onLinkTap false
            if (page.width <= 0.0 || page.height <= 0.0) return@onLinkTap false
            // Links lie on the page as it was before room was inserted, and room holds none.
            val at = page.sourcePoint(pageLocal) ?: return@onLinkTap false
            // Into PDF points, at the same dpi/72 the page renders with.
            val ptPerPx = 72.0 / state.document.dpi
            val x = (at.x * ptPerPx).toFloat()
            val y = (at.y * ptPerPx).toFloat()
            val slop = (AUTO_LINK_SLOP_DP * state.devicePxPerDp / state.zoom * ptPerPx).toFloat()
            if (src.hasLinks(pdfIdx)) {
                val link = src.linkAt(pdfIdx, x, y) ?: return@onLinkTap openAutoLink(src, pdfIdx, x, y, slop)
                followLink(link)
                true
            } else {
                // Not parsed yet: parse off the main thread, then open on the main thread. The tap
                // is not blocked or consumed; on the first tap of a page the link opens a moment later.
                src.requestLinks(pdfIdx) {
                    view.post {
                        if (pdfSource !== src) return@post
                        val link = src.linkAt(pdfIdx, x, y)
                        if (link != null) followLink(link) else openAutoLink(src, pdfIdx, x, y, slop)
                    }
                }
                false
            }
        }
        maybeAutoEnableFingerDraw()
        applySettings()
        rebuildPdfSource()
    }

    // --- audio ---

    /** The page that last held a pill the player asked about: the player asks about one pill, ten times a second. */
    private var audioPage: Page? = null

    private fun pageOfAudio(item: com.xnotes.core.model.AudioItem): Page? {
        audioPage?.takeIf { p -> p.items.any { it === item } }?.let { return it }
        return state.document.pages.firstOrNull { p -> p.items.any { it === item } }.also { audioPage = it }
    }

    override fun audioRepaint(item: com.xnotes.core.model.AudioItem) {
        val page = pageOfAudio(item) ?: return
        if (!state.repairRegion(page, item.paintBounds())) state.invalidatePage(page)
        view.requestRender()
    }

    override fun holdsAudio(item: com.xnotes.core.model.AudioItem): Boolean = pageOfAudio(item) != null

    override fun audioPositionKey(rid: Int): String? = state.document.path?.let { "${documentKey(it)}#$rid" }

    override fun audioFailed() {
        message = appContext.getString(R.string.err_audio_unplayable)
    }

    override fun audioBusy() {
        message = appContext.getString(R.string.audio_off_while_recording)
    }

    /** Start recording in this pane, on the canvas when one is open; the microphone is already granted. */
    fun startRecording() {
        if (canvasOpen) AudioRecording.start(infinite) else AudioRecording.start(this)
    }

    override fun freshRecordingId(): Int = com.xnotes.core.audio.RecordingIds.next(state.document.pages.flatMap { it.items })

    override fun placeRecording(audio: com.xnotes.core.model.AudioData, name: String, rid: Int) = placeAudio(audio, name, rid)

    override fun recordingMoved(item: com.xnotes.core.model.AudioItem, audio: com.xnotes.core.model.AudioData) {
        if (pageOfAudio(item) == null) return
        item.audio = audio
        state.document.dirty = true
        audioRepaint(item)
        refreshContent()
    }

    override val recordingKey: String get() = state.document.path?.let { "note|${documentKey(it)}" } ?: "note-session|$pane"

    /**
- Place recordings a crash left behind for the note now open, once it is laid out, so they land
- where the view is. [fromSession]: this is the session the app came back to, which a recording
- in an unsaved note can only be found by.
     */
    private fun recoverRecordings(fromSession: Boolean, tries: Int = 0) {
        view.postDelayed({
            if (!state.didInitialFit || state.viewportW <= 0) {
                if (tries < 40) recoverRecordings(fromSession, tries + 1)
                return@postDelayed
            }
            val keys = listOfNotNull(state.document.path?.let { "note|${documentKey(it)}" }, "note-session|$pane".takeIf { fromSession })
            AudioRecording.recover(this, keys)
        }, 250L)
    }

    override fun recordingMessage(text: String, action: Pair<String, () -> Unit>?) = say(text, action)

    override val recordingDir: java.io.File get() = imageDir

    override val recordingTitle: String get() = title

    /**
- A finger tap on a pill plays it (see [AudioPlayback.tap]); during playback a tap on ink written
- during that recording plays from a little before it. Anything else is left to links and markups.
     */
    private fun tapAudio(pageIndex: Int, local: com.xnotes.core.geometry.Pt): Boolean {
        val page = state.document.pages.getOrNull(pageIndex) ?: return false
        val item = page.items.lastOrNull { it is com.xnotes.core.model.AudioItem && it.contains(local) } as? com.xnotes.core.model.AudioItem
        if (item != null) {
            AudioPlayback.tap(this, item, local)
            return true
        }
        val s = AudioPlayback.session?.takeIf { it.owner === this } ?: return false
        val reach = INK_TAP_DP * state.devicePxPerDp / state.zoom
        val ink = page.items.lastOrNull { it.sync?.rid == s.item.rid && (it.contains(local) || it.intersectsCircle(local.x, local.y, reach)) }
            ?: return false
        AudioPlayback.playFromMoment(ink.sync!!.ms)
        return true
    }

    /** The playing recording's items in moment order, kept until the note changes. */
    private var syncIndex: com.xnotes.core.audio.SyncIndex<Page>? = null
    private var syncIndexVersion = -1

    private fun syncIndexFor(rid: Int): com.xnotes.core.audio.SyncIndex<Page> {
        syncIndex?.takeIf { it.rid == rid && syncIndexVersion == contentVersion }?.let { return it }
        val items = state.document.pages.flatMap { p -> p.items.filter { it.sync?.rid == rid }.map { p to it } }
        return com.xnotes.core.audio.SyncIndex(rid, items).also {
            syncIndex = it
            syncIndexVersion = contentVersion
        }
    }

    override fun audioPlayhead(rid: Int?, from: Int, to: Int) {
        val prev = state.fade
        val next = rid?.let { com.xnotes.core.audio.InkFade(it, to) }
        state.fade = next
        if (prev == null && next == null) return
        if (prev == null || next == null || prev.rid != next.rid) {
            // The fade came, went or moved to another recording: the ink it faded or fades now paints
            // again, rebuilt behind the pages still showing, so nothing blinks.
            val regions = HashMap<Page, Rect>()
            for (page in state.document.pages) for (item in page.items) {
                if (prev?.fades(item) != true && next?.fades(item) != true) continue
                val b = item.paintBounds()
                regions[page] = regions[page]?.union(b) ?: b
            }
            state.refreshInkRegions(regions)
            view.requestRender()
            return
        }
        if (from == to) return
        // Only what the playhead passed changes, either way: repaint just where it lies.
        val crossed = syncIndexFor(next.rid).between(minOf(from, to), maxOf(from, to))
        if (crossed.isEmpty()) return
        val wide = HashMap<Page, Rect>()
        for ((page, entries) in crossed.groupBy { it.place }) {
            val region = entries.map { it.item.paintBounds() }.reduce { a, b -> a.union(b) }
            if (entries.size > MANY_CROSSED) wide[page] = region
            else if (!state.repairRegion(page, region)) state.invalidatePage(page)
        }
        state.refreshInkRegions(wide)
        if (to > from && AudioPlayback.follow && AudioPlayback.session?.playing == true) crossed.last().let { followInk(it.place, it.item) }
        view.requestRender()
    }

    /** Bring ink the playback just reached into view, turning to its page if need be; nothing when it is on screen. */
    private fun followInk(page: Page, item: com.xnotes.core.model.CanvasItem) {
        val i = state.document.pages.indexOf(page)
        if (i < 0) return
        val bounds = state.fromPageSpaceRect(i, item.paintBounds())
        if (state.visibleContentRect().let { v -> v.contains(bounds.topLeft) && v.contains(com.xnotes.core.geometry.Pt(bounds.right, bounds.bottom)) }) return
        if (!state.verticalScroll || i !in state.drawablePageRange()) state.goToPage(i)
        state.scrollIntoView(bounds, FOLLOW_MARGIN_DP * state.devicePxPerDp)
        refreshView()
    }

    override fun selectedAudio(): com.xnotes.core.model.AudioItem? = controller.selectedItems().singleOrNull() as? com.xnotes.core.model.AudioItem

    override fun playSelectedAudio() {
        val item = selectedAudio() ?: return
        val s = AudioPlayback.session
        if (s != null && s.item === item) AudioPlayback.toggle() else AudioPlayback.open(this, item)
    }

    override fun renameSelectedAudio(name: String) {
        val item = selectedAudio() ?: return
        val next = name.trim()
        if (next.isEmpty() || next == item.name) return
        val command = com.xnotes.core.history.RenameAudio(item, item.name, next)
        command.redo()
        history.push(command)
        audioRepaint(item)
        state.document.dirty = true
        refreshContent()
    }

    override fun unlinkSelectedAudio() {
        val item = selectedAudio() ?: return
        val pages = ArrayList<Page>()
        val marks = ArrayList<Pair<com.xnotes.core.model.CanvasItem, com.xnotes.core.model.SyncMark>>()
        for (page in state.document.pages) {
            var any = false
            for (it in page.items) it.sync?.takeIf { m -> m.rid == item.rid }?.let { m -> marks.add(it to m); any = true }
            if (any) pages.add(page)
        }
        if (marks.isEmpty()) {
            message = appContext.getString(R.string.audio_nothing_linked)
            return
        }
        val command = com.xnotes.core.history.UnlinkSync(marks)
        command.redo()
        history.push(command)
        // A playback of it was fading that ink; it draws plain now.
        if (state.fade?.rid == item.rid) for (page in pages) state.invalidatePage(page)
        state.document.dirty = true
        refreshContent()
        view.requestRender()
        say(appContext.getString(R.string.audio_unlinked), appContext.getString(R.string.undo) to { undo() })
    }

    // --- selection menu / clipboard ---

    override val hasClipboardItems: Boolean get() = controller.hasClipboardItems()
    override val clipboardHasImage: Boolean get() = com.xnotes.platform.SystemClipboard.hasImage(appContext)

    override fun copySelection() = controller.copySelection()
    override fun cutSelection() = controller.cutSelection()
    override fun duplicateSelection() = controller.duplicateSelection()
    override fun lockSelection() = controller.lockSelection()
    override fun unlockItem(item: com.xnotes.core.model.CanvasItem) = controller.unlockItem(item)
    override fun dismissSelectionMenu() { selectionMenu = null }
    override fun dismissContextMenu() { contextMenu = null }
    fun dismissScreenshot() = controller.clearScreenshot()

    /** Render the screenshot tool's capture rectangle to a PNG and put it on the system clipboard. */
    fun copyScreenshotAsImage() {
        val rect = controller.screenshotRect ?: return
        val bmp = renderRegionBitmap(rect)
        val ok = bmp != null && com.xnotes.platform.SystemClipboard.putImage(appContext, bmp, "xnotes capture")
        controller.clearScreenshot()
        controller.switchBackAfterScreenshot() // return to the previous pen, like the eraser
        message = if (ok) appContext.getString(R.string.image_copied) else appContext.getString(R.string.err_copy_image)
    }

    /** The screenshot tool's capture placed beside it as a picture, selected, as one undo step. */
    fun duplicateScreenshot() {
        val rect = controller.screenshotRect ?: return
        val bmp = renderRegionBitmap(rect)
        val file = bmp?.let { b ->
            runCatching {
                java.io.File.createTempFile("img", ".png", imageDir).also { f ->
                    java.io.FileOutputStream(f).use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                }
            }.getOrNull()
        }
        controller.clearScreenshot()
        controller.switchBackAfterScreenshot()
        val index = state.pageIndexAtContent(rect.center) ?: state.currentPageIndex()
        val page = state.document.pages.getOrNull(index)
        if (file == null || bmp == null || page == null) {
            file?.delete()
            message = appContext.getString(R.string.err_copy_image)
            return
        }
        val cover = state.footprint(page)
        val scale = minOf(1.0, cover.w * 0.9 / rect.w, cover.h * 0.9 / rect.h)
        val w = rect.w * scale
        val h = rect.h * scale
        val at = state.toPageSpace(index, rect.topLeft)
        val gap = 24.0 // content px between the capture and its copy
        val x = when {
            at.x + rect.w + gap + w <= cover.right -> at.x + rect.w + gap
            at.x - gap - w >= cover.left -> at.x - gap - w
            else -> at.x
        }
        val y = if (x == at.x) at.y + rect.h + gap else at.y
        val placed = Rect(
            x.coerceIn(cover.left, (cover.right - w).coerceAtLeast(cover.left)),
            y.coerceIn(cover.top, (cover.bottom - h).coerceAtLeast(cover.top)),
            w, h,
        )
        val item = ImageItem(ImageData(file, bmp.width, bmp.height), placed)
        page.items.add(item)
        state.appendToCache(page, item)
        history.push(AddItem(page, item))
        state.document.dirty = true
        refreshContent()
        controller.selectPlaced(index, listOf(item))
        view.requestRender()
    }

    /** The screenshot tool's capture as a PNG for the share sheet, putting the capture away; null when it failed. */
    fun screenshotImageForShare(): java.io.File? {
        val rect = controller.screenshotRect ?: return null
        val file = renderRegionBitmap(rect)?.let { com.xnotes.platform.ShareFiles.png(appContext, it, state.document.title) }
        controller.clearScreenshot()
        controller.switchBackAfterScreenshot()
        if (file == null) message = appContext.getString(R.string.err_share_image)
        return file
    }

    // --- crop: a lone picture cut down to part of itself, for good ---

    override fun canCropSelection(): Boolean = controller.selectedItems().singleOrNull() is ImageItem

    override var cropFrame by mutableStateOf<CropFrame?>(null)
        private set

    /** The picture in crop mode, or null outside it. */
    private var cropping: ImageItem? = null

    override fun startCrop() {
        val item = controller.selectedItems().singleOrNull() as? ImageItem ?: return
        val index = itemPageLocator()(item)?.let { page -> state.document.pages.indexOfFirst { it === page } }?.takeIf { it >= 0 } ?: return
        controller.clearSelection()
        cropping = item
        val c = state.contentToViewport(state.fromPageSpace(index, item.rect.center))
        cropFrame = CropFrame(
            c.x.toFloat(), c.y.toFloat(), (item.rect.w * state.zoom).toFloat(), (item.rect.h * state.zoom).toFloat(),
            (Math.toDegrees(item.angle) + state.rotationDeg).toFloat(),
        )
    }

    override fun finishCrop(part: Rect?) {
        val item = cropping ?: return
        cropping = null
        cropFrame = null
        if (part == null || com.xnotes.core.model.ImageCrop.isWhole(part)) return
        val image = item.image
        val source = com.xnotes.core.model.ImageCrop.sourceRect(item, image.width, image.height, part)
        autosaveScope.launch {
            val cut = withContext(Dispatchers.IO) { com.xnotes.platform.ImageCropper.crop(image.file, image.width, image.height, source, imageDir) }
            if (cut == null || item.image !== image) {
                if (cut == null) message = appContext.getString(R.string.err_crop)
                return@launch
            }
            val cmd = com.xnotes.core.history.ReplaceImage(item, image to item.rect, cut to com.xnotes.core.model.ImageCrop.croppedRect(item, part))
            val was = touchedRegions(cmd)
            cmd.redo()
            history.push(cmd)
            state.document.dirty = true
            spanning(was, touchedRegions(cmd))?.let { state.repairInkRegions(it) } ?: state.refreshAllInk()
            refreshContent()
            view.requestRender()
        }
    }

    override fun copySelectionAsImage() {
        val bmp = renderSelectionBitmap()
        val ok = bmp != null && com.xnotes.platform.SystemClipboard.putImage(appContext, bmp, "xnotes selection")
        message = appContext.getString(if (ok) R.string.image_copied else R.string.err_copy_image)
    }

    override fun selectionImageForShare(): java.io.File? {
        val file = renderSelectionBitmap()?.let { com.xnotes.platform.ShareFiles.png(appContext, it, state.document.title) }
        if (file == null) message = appContext.getString(R.string.err_share_image)
        return file
    }

    /** The selected items alone over the pages beneath them, cut to their bounds; null with nothing selected. */
    private fun renderSelectionBitmap(): android.graphics.Bitmap? {
        val picked = controller.selectedItems()
        if (picked.isEmpty()) return null
        val locate = itemPageLocator()
        var bounds: com.xnotes.core.geometry.Rect? = null
        for (item in picked) {
            val page = locate(item) ?: continue
            val pr = state.pageRects.getOrNull(state.document.pages.indexOfFirst { it === page }) ?: continue
            val cover = state.footprint(page)
            val box = item.paintBounds().translate(pr.left - cover.left, pr.top - cover.top)
            bounds = bounds?.union(box) ?: box
        }
        return bounds?.let { renderRegionBitmap(it, HashSet(picked)) }
    }

    /** Render a content-space rectangle (whatever it overlaps: pages, backgrounds, ink, the gap)
-  into a bitmap, the screenshot tool's "what I see" capture. With [only], just those items
-  are drawn over the pages, and no typed text. */
    private fun renderRegionBitmap(
        content: com.xnotes.core.geometry.Rect,
        only: Set<com.xnotes.core.model.CanvasItem>? = null,
    ): android.graphics.Bitmap? {
        if (content.w <= 0.0 || content.h <= 0.0) return null
        // 2x content for crispness, but cap the longest side so a big capture can't blow up memory.
        val maxDim = 4096.0
        val res = minOf(2.0, maxDim / content.w, maxDim / content.h).coerceAtLeast(0.05)
        val w = kotlin.math.ceil(content.w * res).toInt().coerceIn(1, maxDim.toInt())
        val h = kotlin.math.ceil(content.h * res).toInt().coerceIn(1, maxDim.toInt())
        val surface = com.xnotes.platform.AndroidRasterSurface.create(w, h)
        surface.fill(state.palette.desk) // the canvas/gap colour shows through any off-page area
        val r = surface.renderer()
        r.scale(res, res)
        r.translate(-content.left, -content.top) // content (left, top) -> output (0, 0)
        for (i in state.document.pages.indices) {
            val pr = state.pageRects.getOrNull(i) ?: continue
            if (!pr.intersects(content)) continue
            val page = state.document.pages[i]
            r.withSave {
                r.clipRect(pr)
                val paper = state.paperColor(page)
                r.fillRect(pr, paper)
                val cover = state.footprint(page)
                r.translate(pr.left - cover.left, pr.top - cover.top) // into page space (past the margins)
                paintPaperStrips(r, page.paperStrips(state.document, paper))
                val local = com.xnotes.core.geometry.Rect.ltrb(
                    (content.left - pr.left).coerceAtLeast(0.0) + cover.left,
                    (content.top - pr.top).coerceAtLeast(0.0) + cover.top,
                    (content.right - pr.left).coerceAtMost(cover.w) + cover.left,
                    (content.bottom - pr.top).coerceAtMost(cover.h) + cover.top,
                )
                if (local.w > 0.0 && local.h > 0.0) {
                    // The user is waiting on this capture, so it skips ahead of other PDF renders.
                    com.xnotes.platform.PdfSource.withPriority(com.xnotes.platform.PdfPriority.INTERACTIVE) {
                        state.paintPageBackground?.invoke(page, r, res, local)
                    }
                }
                val showFlow = only == null && local.w > 0.0 && local.h > 0.0
                val items = itemsSnapshot(page).forExport().let { all -> if (only == null) all else all.filter { it in only } }
                PageLayers.paint(items, { if (showFlow) state.paintFlow?.invoke(page, r, local) }) { it.paint(r) }
            }
        }
        return surface.bitmap
    }

    override fun pasteItemsAt(content: com.xnotes.core.geometry.Pt) {
        controller.pasteItemsAt(content)
    }

    override fun pasteClipboardImageAt(content: com.xnotes.core.geometry.Pt) = pasteClipboardImage(content)

    /** Insert the clipboard's image at [at] (the current page when null), read off the main thread. */
    private fun pasteClipboardImage(at: com.xnotes.core.geometry.Pt?) {
        autosaveScope.launch {
            val bytes = withContext(Dispatchers.IO) { com.xnotes.platform.SystemClipboard.imageBytes(appContext) }
            if (bytes != null) insertImageAt(bytes, at) else message = appContext.getString(R.string.err_clipboard_no_image)
        }
    }

    private fun rebuildPdfSource() {
        pdfText.clear()
        // Opening never waits, and queued first it runs before the old document's close.
        val old = pdfSource
        pdfSource = state.document.pdfFile?.let { com.xnotes.platform.PdfSource.open(it) }
        old?.close()
        hasPdf = pdfSource != null
        // Asked for again: it rests on a note without a PDF, and wakes on the next one with a PDF.
        if (tool == Tool.MARKUP || (markupResting && tool == Tool.PAN)) selectTool(Tool.MARKUP)
        installPageBackground()
        installFlowPainter()
        installHighlighter()
        republishFlow(invalidate = false)
        state.invalidateAllCaches()
        refreshToc()
        if (search != null) {
            closeSearchSession()
            openSearchSession()
        }
    }

    /** Read the open PDF's outline off-thread, publishing it to the Contents tab when it lands. Clears
-  the TOC immediately so a non-PDF note or a document swap never shows the previous note's
-  outline; a read that finishes after another swap is dropped by the source-identity guard. */
    private fun refreshToc() {
        toc = emptyList()
        tocFolded = emptySet()
        tocVersion++
        val src = pdfSource ?: return
        autosaveScope.launch {
            val entries = withContext(Dispatchers.IO) { src.outline() }
            if (pdfSource === src) {
                toc = entries
                tocVersion++
            }
        }
    }

    /** The note page each outline entry opens, or -1: the page whose [Page.pdfPage] is the entry's
-  source PDF page, falling back to the nearest preceding imported page so an entry into a
-  trimmed import still lands somewhere. */
    fun tocTargets(): IntArray {
        val pages = state.document.pages
        val first = HashMap<Int, Int>()
        pages.forEachIndexed { i, p -> p.pdfPage?.let { first.putIfAbsent(it, i) } }
        return IntArray(toc.size) { k ->
            val dest = toc[k].destPage
            if (dest < 0) -1 else first[dest] ?: pages.indexOfLast { (it.pdfPage ?: -1) in 0..dest }
        }
    }

    /** The outline's entries with the note page each opens on, in outline order; one that leads nowhere is left out. */
    fun tableOfContentsPages(): List<Pair<com.xnotes.platform.PdfOutlineEntry, Int>> {
        val targets = tocTargets()
        return toc.indices.mapNotNull { k -> targets[k].takeIf { it >= 0 }?.let { toc[k] to it } }
    }

    /** Records [doc] as the open note for source-PDF temp-file lifetime: deletes the previously open
-  note's temp PDF (unless [doc] reuses the same file) and tracks [doc]'s. Call on every document
-  swap so a closed note's (possibly huge) cached PDF doesn't linger on disk. */
    private fun adoptOpenPdf(doc: Document) {
        val keep = doc.pdfFile
        // The outgoing note's flush is still streaming this file into its bundle, so the delete waits
        // that write out rather than pulling the source out from under it.
        val pending = noteWriteJob
        openPdfTemp?.let { old ->
            if (old != keep) autosaveScope.launch { pending?.join(); old.delete() }
        }
        openPdfTemp = keep
    }

    /**
- Installs the page-background painter: the source-PDF raster (when the page links one) plus the
- page-style ruling (lines/dots/grid) on top. Always non-null — so plain notes get rulings too —
- and reads [pdfSource] live, so a single install survives document swaps; [CanvasState.hasPageBackground]
- gates which pages actually allocate a background surface (a plain colour page allocates none).
- Text markups go into the PDF raster, under its colour filter; a page without a PDF draws them last.
     */
    private fun installPageBackground() {
        state.paintPageBackground = { page, renderer, res, region -> paintBackground(page, renderer, res, region) }
        state.paintRoomPaper = { view, renderer -> paintRoomPaper(view, renderer) }
    }

    /**
- The paper [view]'s old layers leave bare on its page, ruled as the page will be: the room
- opening on a PDF page, ruled as its margins are, or the page a plain page grew by. Closing
- room leaves nothing bare.
     */
    private fun paintRoomPaper(view: com.xnotes.canvas.RoomView, r: Renderer) {
        if (view.shift <= 0.0 || view.sideways) return
        val page = view.page
        // While the pen drags the page has not grown yet, so it is ruled as it will be.
        val shown = state.shownPage(page)
        val cover = state.footprint(shown)
        val region = if (page.pdfPage != null) {
            Rect(cover.left, view.split, cover.w, view.shift)
        } else {
            Rect(cover.left, view.cover.bottom, cover.w, cover.bottom - view.cover.bottom)
        }
        if (region.h <= 0.0) return
        r.withSave {
            r.clipRect(region)
            TemplateLibrary.paint(r, state.document, shown, cover, region)
        }
    }

    /** The open note's page background over [region] at [res]; [minLine] is the template's thinnest line in content px. */
    private fun paintBackground(page: Page, renderer: Renderer, res: Double, region: Rect, minLine: Double = 0.0) {
        val src = pdfSource
        val pi = page.pdfKey
        val markups = page.markups
        if (src != null && pi != null) {
            // The raster covers the page's content box only; a margin is paper beside it. With room
            // in it, the content box is the page as it was, rendered once and drawn in bands.
            val banded = page.rooms.isNotEmpty()
            val sw = page.sourceWidth
            val sh = page.sourceHeight
            val need = if (banded) com.xnotes.core.model.Rooms.sourceOf(region, page.rooms, sw, sh) else region
            val slice = need?.let { clampToContent(it, sw, sh) }
            if (slice != null) {
                val rx = (slice.left * res).toInt()
                val ry = (slice.top * res).toInt()
                val rw = kotlin.math.ceil(slice.right * res).toInt() - rx
                val rh = kotlin.math.ceil(slice.bottom * res).toInt() - ry
                // A point is dpi/72 content px, not a fit to the paper: older imports stored whole
                // points, so their PDF runs past the paper by under a point, cropped as before.
                val pxPerPt = res * state.document.dpi / 72.0
                src.renderRegion(pi, pxPerPt, rx, ry, rw, rh, pdfPageFilter(), markups)?.let { bg ->
                    // Where those whole pixels lie: drawn there, two slices of a page meet with no seam.
                    val at = Rect(rx / res, ry / res, rw / res, rh / res)
                    if (banded) {
                        com.xnotes.core.model.Rooms.drawBanded(renderer, bg, at, page.rooms, sw, sh)
                    } else {
                        renderer.save()
                        renderer.clipRect(slice)
                        renderer.drawRaster(bg, at)
                        renderer.restore()
                    }
                    bg.recycle()
                }
            }
        }
        // A template covers a blank note page whole; on an imported PDF page it rules the
        // margins only, so the page itself is never drawn over.
        TemplateLibrary.paint(renderer, state.document, page, state.footprint(page), region, minLine)
        if (pi == null) MarkupPainter.paint(renderer, markups, state.document.dpi / 72.0)
    }

    /** [region] cropped to a [w] by [h] content box, a page's own size before any room, or null when it misses it. */
    private fun clampToContent(region: com.xnotes.core.geometry.Rect, w: Double, h: Double): com.xnotes.core.geometry.Rect? {
        val l = region.left.coerceAtLeast(0.0)
        val t = region.top.coerceAtLeast(0.0)
        val r = region.right.coerceAtMost(w)
        val b = region.bottom.coerceAtMost(h)
        return if (r > l && b > t) com.xnotes.core.geometry.Rect(l, t, r - l, b - t) else null
    }

    /**
- Installs the flow-text painter: it draws the PUBLISHED layout snapshot for the page
- (never the live model — cache threads call this), under the ink and over the page
- background via [CanvasState.paintFlow]. A page unknown to the snapshot paints nothing.
- Formulas go through [CanvasState.paintMath] instead, painted live rather than cached.
     */
    private fun installFlowPainter() {
        state.paintFlow = { page, renderer, region ->
            val pf = publishedFlow
            val idx = pf?.indexOf?.get(page)
            if (pf != null && idx != null) FlowPainter.paintPage(renderer, pf.frame, idx, region, math = false, chrome = true)
        }
        state.paintMath = { page, renderer, region ->
            val pf = publishedFlow
            val idx = pf?.indexOf?.get(page)
            if (pf != null && idx != null) FlowPainter.paintMath(renderer, pf.frame, idx, region)
        }
        state.prefetchMath = prefetch@{ page, scale ->
            val frame = publishedFlow?.frame ?: return@prefetch
            val idx = publishedFlow?.indexOf?.get(page) ?: return@prefetch
            for (line in frame.pages.getOrNull(idx)?.lines.orEmpty()) {
                if (line.mathStarts.isEmpty()) continue
                for (seg in line.segs) {
                    if (!seg.math) continue
                    val color = seg.style.color ?: frame.defaultColor
                    com.xnotes.platform.MathRendering.prefetch(seg.text, seg.font.pointSize, seg.style.mathDisplay, color, scale.toFloat())
                }
            }
        }
    }

    private fun onMathLanded(sized: Boolean, idle: Boolean) {
        if (sized && publishedFlow?.frame?.hasPendingMath == true) republishForMath()
        if (idle && thumbsAwaitMath) {
            thumbsAwaitMath = false
            synchronized(pageThumbs) { pageThumbs.evictAll() }
            pdfThumbTick++
        }
        onRender()
    }

    /**
- Formula boxes landed: lay the flow out again and rebuild just the pages whose text moved,
- their old surfaces still up meanwhile, so nothing blinks while a note's maths settles.
     */
    private fun republishForMath() {
        val old = publishedFlow?.frame
        val oldPages = publishedPageList
        republishFlow(invalidate = false)
        if (state.flowLifted) return
        val new = publishedFlow?.frame ?: return
        val moved = HashSet<Page>()
        for (i in 0 until maxOf(old?.pages?.size ?: 0, new.pages.size)) {
            if (old?.textSignature(i) == new.textSignature(i)) continue
            oldPages.getOrNull(i)?.let(moved::add)
            publishedPageList.getOrNull(i)?.let(moved::add)
        }
        if (moved.isNotEmpty()) state.refreshInk(moved)
    }

    /** Feed the layout derived highlight colours (published on the main thread only). */
    private fun installHighlighter() {
        flowLayout.codeSpans = spans@{ para ->
            val (rev, spans) = highlightCache[para] ?: return@spans null
            if (rev != para.rev) return@spans null
            val theme = activeCodeTheme()
            spans.mapNotNull { s ->
                theme.colorFor(s.capture)?.let { com.xnotes.core.text.CodeSpan(s.start, s.end, it) }
            }
        }
        flowLayout.codeBackground = { activeCodeTheme().background }
        flowLayout.autoColor = { defaultTextColor() }
        flowLayout.accentColor = { palette.accent }
        flowLayout.ruleColor = { tableRuleColor() }
        flowLayout.revealedMath = { revealedMathIn(it) }
        flowLayout.pageBreakLabel = appContext.getString(R.string.page_break)
        val callouts = com.xnotes.core.text.CalloutKind.entries.associateWith { appContext.getString(calloutLabelRes(it)) }
        flowLayout.calloutLabel = { callouts.getValue(it) }
    }

    /**
- Debounced async highlighting: snapshot the dirty contiguous same-language code
- blocks on the main thread, parse each block as ONE text off-thread (so
- multi-line strings/comments highlight right), then publish spans per paragraph
- only when its revision still matches, and republish the layout.
     */
    private fun scheduleHighlight() {
        val hl = highlighter ?: return
        highlightJob?.cancel()
        highlightJob = autosaveScope.launch {
            kotlinx.coroutines.delay(150)
            val flow = state.document.flow
            highlightCache.keys.retainAll(flow.paragraphs.toHashSet())
            class Block(val paras: List<Paragraph>, val revs: IntArray, val text: String, val lang: String)
            val blocks = mutableListOf<Block>()
            var i = 0
            while (i < flow.paragraphs.size) {
                val lang = flow.paragraphs[i].codeLang
                if (lang.isNullOrEmpty() || !hl.supports(lang)) {
                    i++
                    continue
                }
                val start = i
                while (i < flow.paragraphs.size && flow.paragraphs[i].codeLang == lang) i++
                val paras = flow.paragraphs.subList(start, i).toList()
                if (paras.any { highlightCache[it]?.first != it.rev }) {
                    val revs = IntArray(paras.size) { paras[it].rev }
                    blocks.add(Block(paras, revs, paras.joinToString("
") { it.plainText() }, lang))
                }
            }
            if (blocks.isEmpty()) return@launch
            val results = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                blocks.map { it to hl.highlight(it.text, it.lang) }
            }
            var changed = false
            for ((block, spans) in results) {
                if (spans == null) continue
                if (block.paras.withIndex().any { (k, p) -> p.rev != block.revs[k] }) continue
                val sorted = spans.sortedBy { it.start }
                var offset = 0
                for (p in block.paras) {
                    val len = p.length
                    val mine = sorted.mapNotNull { s ->
                        val a = (s.start - offset).coerceAtLeast(0)
                        val b = (s.end - offset).coerceAtMost(len)
                        if (b > a) com.xnotes.core.text.HighlightSpan(a, b, s.capture) else null
                    }
                    highlightCache[p] = p.rev to mine
                    offset += len + 1
                    changed = true
                }
            }
            if (changed) {
                republishFlow(invalidate = !flowText.active)
                onRender()
            }
        }
    }

    /** A cheap content fingerprint of the flow (structure + every paragraph revision). */
    private fun flowStamp(): Long {
        val flow = state.document.flow
        var s = flow.rev.toLong()
        for (p in flow.paragraphs) s = s * 31 + p.rev
        return s
    }

    /**
- Recompute and publish the flow layout for the current document. With [invalidate]
- the pages the flow covered before or after the change drop their ink caches, so
- the baked layer follows the text; the undo path instead repaints in place.
     */
    private fun republishFlow(invalidate: Boolean) {
        val doc = state.document
        val oldFlow = publishedFlow
        val oldPages = publishedPageList
        val (addedW, addedH) = doc.blankPageSize(doc.pages.lastOrNull())
        val frame = flowLayout.layout(
            doc.flow, doc.pages.map { PageBox(it.sourceWidth, it.sourceHeight) }, doc.dpi,
            firstPage = flowStart(doc), addedPage = PageBox(addedW, addedH),
        )
        // What this frame actually shows, not what the caller meant it to: an edit
        // republishes before it moves the caret, so a frame can be laid out against
        // a caret the edit has already invalidated. Recording the intent instead
        // let that stale frame stand, because the next check saw nothing new.
        revealedMath = revealedMathKey()
        val index = HashMap<Page, Int>(doc.pages.size * 2)
        doc.pages.forEachIndexed { i, p -> index[p] = i }
        publishedFlow = PublishedFlow(frame, index)
        publishedFlowStamp = flowStamp()
        if (editingTable != null || tableMenu != null) tableChromeTick++
        publishedPageList = doc.pages.toList()
        scheduleHighlight()
        if (invalidate) {
            val stale = HashSet<Page>()
            oldFlow?.frame?.pagesWithLines()?.forEach { i -> oldPages.getOrNull(i)?.let(stale::add) }
            frame.pagesWithLines().forEach { i -> publishedPageList.getOrNull(i)?.let(stale::add) }
            stale.forEach { if (index.containsKey(it)) state.invalidatePage(it) }
        }
    }

    /** Republish the flow when its content or the page list moved (cheap no-op otherwise). */
    private fun republishFlowIfStale() {
        if (publishedFlowStamp == flowStamp() && publishedPageList == state.document.pages) return
        republishFlow(invalidate = true)
    }

    /** Act on a tapped PDF link: open a web/mail URL externally, or jump to an internal destination
-  page (mapped from the source-PDF page index to whichever document page carries it). */
    private fun followLink(link: com.xnotes.platform.PdfLink) {
        val url = link.url
        if (url != null) {
            openUrl(url)
            return
        }
        val dest = link.destPage ?: return
        val docPage = state.document.pages.indexOfFirst { it.pdfPage == dest }
        if (docPage >= 0) goToPage(docPage)
    }

    /**
- Opens the address written out in the text of [src]'s page [pdfIdx] at ([x], [y]) in points,
- where no link annotation is. True when it opened at once; a page whose text is not held yet is
- read first and its link opens a moment later, as an annotation's does on a page's first tap.
     */
    private fun openAutoLink(src: com.xnotes.platform.PdfSource, pdfIdx: Int, x: Float, y: Float, slop: Float): Boolean {
        val text = src.text.peek(pdfIdx)
        if (text != null) {
            val link = com.xnotes.core.pdf.PageLinks.at(text, x, y, slop) ?: return false
            openUrl(link.uri)
            return true
        }
        src.text.request(pdfIdx) { t ->
            view.post { if (pdfSource === src && t != null) com.xnotes.core.pdf.PageLinks.at(t, x, y, slop)?.let { openUrl(it.uri) } }
        }
        return false
    }

    /** The address of a link in the text at [pageLocal] on page [pageIndex], within a finger's reach. */
    private fun flowLinkAt(pageIndex: Int, pageLocal: Pt): String? {
        val slop = AUTO_LINK_SLOP_DP * state.devicePxPerDp / state.zoom
        val page = state.document.pages.getOrNull(pageIndex) ?: return null
        // A text box lies over the note's own text, and its links are its own.
        (page.items.lastOrNull { it is TextItem && it.contains(pageLocal) } as? TextItem)?.let { box ->
            box.content.frame.linkAt(0, Pt(pageLocal.x - box.pos.x, pageLocal.y - box.pos.y), slop)?.let { return it }
        }
        val pf = publishedFlow ?: return null
        val idx = pf.indexOf[page] ?: return null
        return pf.frame.linkAt(idx, pageLocal, slop)
    }

    /** Open an external web/mail URL in the system handler. Restricted to safe schemes; never throws. */
    private fun openUrl(url: String) {
        val u = url.trim()
        val ok = u.startsWith("http://", ignoreCase = true) ||
            u.startsWith("https://", ignoreCase = true) ||
            u.startsWith("mailto:", ignoreCase = true)
        if (!ok) return
        runCatching {
            appContext.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun insertImage(bytes: ByteArray) = insertImageAt(bytes, null)

    /** Insert an image, centred on [atContent] (or on the current page when null). */
    fun insertImageAt(bytes: ByteArray, atContent: com.xnotes.core.geometry.Pt?) {
        val file = runCatching {
            java.io.File.createTempFile("img", null, imageDir).apply { writeBytes(bytes) }
        }.getOrNull()
        val size = file?.let { imageCodec.probeFile(it.path) }
        if (file == null || size == null || size.width <= 0 || size.height <= 0) {
            file?.delete()
            message = appContext.getString(R.string.err_read_image)
            return
        }
        val index = (atContent?.let { state.pageIndexAtContent(it) } ?: state.currentPageIndex())
            .coerceIn(0, state.document.pages.lastIndex)
        val page = state.document.pages[index]
        val pr = state.pageRects.getOrNull(index)
        // A photo stands the way its camera's EXIF data says, turned in place rather than re-encoded.
        val turn = com.xnotes.platform.ImageDecoder.exifTurn(file.path)
        val (iw, ih) = if (turn % 180 != 0) size.height to size.width else size.width to size.height
        val maxW = page.width * 0.6
        val maxH = page.height * 0.6
        val scale = minOf(1.0, maxW / iw, maxH / ih)
        val w = iw * scale
        val h = ih * scale
        // Placed anywhere on the paper, margins included, but never hanging off it.
        val cover = state.footprint(page)
        val rect = if (atContent != null && pr != null) {
            Rect(
                (atContent.x - pr.left - w / 2 + cover.left).coerceIn(cover.left, cover.right - w),
                (atContent.y - pr.top - h / 2 + cover.top).coerceIn(cover.top, cover.bottom - h),
                w, h,
            )
        } else {
            Rect((page.width - w) / 2.0, (page.height - h) / 2.0, w, h)
        }
        val item = ImageItem(ImageData(file, size.width, size.height), rect, orientation = turn)
        page.items.add(item)
        state.appendToCache(page, item)
        history.push(AddItem(page, item))
        state.document.dirty = true
        refreshContent()
        view.requestRender()
    }

    /**
- Attach the audio file at [uri] as a pill where the view is, on the canvas when one is open.
- The file is copied and checked off the main thread, and its waveform is read after it lands.
     */
    fun attachAudio(uri: android.net.Uri) {
        autosaveScope.launch {
            val result = withContext(Dispatchers.IO) { com.xnotes.platform.AudioFiles.attach(appContext, uri, imageDir) }
            when (result) {
                is com.xnotes.platform.AudioFiles.Result.Ok -> {
                    val data = com.xnotes.core.model.AudioData(result.file, result.ext, result.durationMs, ByteArray(0))
                    val name = result.name.ifBlank { appContext.getString(R.string.insert_group_audio) }
                    val item = if (canvasOpen) infinite.placeAudio(data, name) else placeAudio(data, name)
                    readPeaks(item)
                }
                com.xnotes.platform.AudioFiles.Result.TooBig -> message = appContext.getString(R.string.err_audio_too_big)
                com.xnotes.platform.AudioFiles.Result.Unplayable -> message = appContext.getString(R.string.err_audio_unplayable)
                com.xnotes.platform.AudioFiles.Result.Unreadable -> message = appContext.getString(R.string.err_read_audio)
            }
        }
    }

    /** Place [audio] as a pill on the page in view, centred where the view is, selected so it can be dragged at once. */
    fun placeAudio(audio: com.xnotes.core.model.AudioData, name: String, rid: Int? = null): com.xnotes.core.model.AudioItem {
        val doc = state.document
        val centre = state.viewportToContent(com.xnotes.core.geometry.Pt(state.viewportW / 2.0, state.viewportH / 2.0))
        val index = (state.pageIndexAtContent(centre) ?: state.currentPageIndex()).coerceIn(0, doc.pages.lastIndex)
        val page = doc.pages[index]
        val cover = state.footprint(page)
        val local = state.toPageSpace(index, centre)
        val box = com.xnotes.core.model.AudioItem.boxAt(local, doc.dpi)
        // Anywhere on the paper, margins included, but never hanging off it.
        val rect = Rect(
            box.x.coerceIn(cover.left, (cover.right - box.w).coerceAtLeast(cover.left)),
            box.y.coerceIn(cover.top, (cover.bottom - box.h).coerceAtLeast(cover.top)),
            box.w, box.h,
        )
        // A recording keeps its own id, so the ink written during it stays tied, unless a pill took it meanwhile.
        val taken = rid != null && doc.pages.any { p -> p.items.any { it is com.xnotes.core.model.AudioItem && it.rid == rid } }
        val item = com.xnotes.core.model.AudioItem(audio, rect, name, rid?.takeUnless { taken } ?: freshRecordingId(), textMeasurer)
        page.items.add(item)
        state.appendToCache(page, item)
        history.push(AddItem(page, item))
        doc.dirty = true
        refreshContent()
        controller.selectPlaced(index, listOf(item))
        view.requestRender()
        return item
    }

    /** Read [item]'s waveform in the background, then show it and keep it with the note. */
    private fun readPeaks(item: com.xnotes.core.model.AudioItem) {
        val audio = item.audio
        com.xnotes.platform.AudioPeaks.readLater(audio.file, audio.durationMs) { peaks ->
            view.post {
                if (item.audio !== audio) return@post
                // A file nothing could decode still plays; a flat line stands in for its shape.
                item.audio = audio.withPeaks(peaks ?: ByteArray(com.xnotes.core.model.AudioData.PEAK_BINS) { 40 })
                if (canvasOpen && infiniteOrNull?.document?.items?.any { it === item } == true) {
                    infinite.audioChanged(item)
                    return@post
                }
                val page = state.document.pages.firstOrNull { p -> p.items.any { it === item } } ?: return@post
                if (!state.repairRegion(page, item.paintBounds())) state.invalidatePage(page)
                state.document.dirty = true
                refreshContent()
                view.requestRender()
            }
        }
    }

    /** Save an encoded image into the on-disk sticker library (validated by a probe decode). */
    fun addSticker(bytes: ByteArray) {
        val file = runCatching {
            java.io.File.createTempFile("stamp-${System.currentTimeMillis()}-", null, stickerDir)
                .apply { writeBytes(bytes) }
        }.getOrNull()
        val size = file?.let { imageCodec.probeFile(it.path) }
        if (file == null || size == null || size.width <= 0 || size.height <= 0) {
            file?.delete()
            message = appContext.getString(R.string.err_read_image)
            return
        }
        refreshStickers()
    }

    fun removeSticker(file: java.io.File) {
        file.delete()
        refreshStickers()
    }

    /** Insert a sticker as a fresh copy, so the note never references the library file itself. */
    fun insertSticker(file: java.io.File) {
        val bytes = runCatching { file.takeIf { it.isFile }?.readBytes() }.getOrNull()
        if (bytes == null) {
            message = appContext.getString(R.string.err_read_sticker)
            refreshStickers()
            return
        }
        insertImage(bytes)
    }

    fun pasteImage() = pasteClipboardImage(null)

    /**
- A [FlowLayout] carrying the active code theme, for transient layout passes (PDF
- export, explorer tiles). The async [highlightCache] only feeds the live published
- layout, so [flow]'s code blocks are parsed synchronously here — cheap (blocks are
- small) and safe off-thread (the highlighter is stateless per call).
     */
    private fun themedFlowLayout(flow: com.xnotes.core.text.TextFlow): FlowLayout {
        val layout = FlowLayout(textMeasurer, com.xnotes.platform.MathRendering.Blocking)
        val theme = activeCodeTheme()
        layout.codeBackground = { theme.background }
        layout.autoColor = { defaultTextColor() }
        val accent = palette.accent
        layout.accentColor = { accent }
        val rule = tableRuleColor()
        layout.ruleColor = { rule }
        val hl = highlighter ?: return layout
        val spans = HashMap<Paragraph, List<com.xnotes.core.text.CodeSpan>>()
        var i = 0
        while (i < flow.paragraphs.size) {
            val lang = flow.paragraphs[i].codeLang
            if (lang.isNullOrEmpty() || !hl.supports(lang)) {
                i++
                continue
            }
            val start = i
            while (i < flow.paragraphs.size && flow.paragraphs[i].codeLang == lang) i++
            val paras = flow.paragraphs.subList(start, i)
            // Contiguous same-language paragraphs parse as ONE text, like [scheduleHighlight].
            val sorted = hl.highlight(paras.joinToString("
") { it.plainText() }, lang)
                ?.sortedBy { it.start } ?: continue
            var offset = 0
            for (p in paras) {
                val len = p.length
                spans[p] = sorted.mapNotNull { s ->
                    val a = (s.start - offset).coerceAtLeast(0)
                    val b = (s.end - offset).coerceAtMost(len)
                    if (b > a) theme.colorFor(s.capture)?.let { com.xnotes.core.text.CodeSpan(a, b, it) } else null
                }
                offset += len + 1
            }
        }
        layout.codeSpans = { spans[it] }
        return layout
    }

    /**
- The flow layer for a PDF export of [doc]: a private layout pass over its own pages
- (exports run off-thread and may target transient/subset documents, so the published
- on-screen snapshot is never reused). Pages foreign to [doc] carry no flow.
     */
    private fun flowExportHooks(doc: Document): com.xnotes.platform.PdfExporter.FlowExport {
        if (doc.flow.isEmpty) return com.xnotes.platform.PdfExporter.FlowExport.NONE
        val frame = themedFlowLayout(doc.flow)
            .layout(doc.flow, doc.pages.map { PageBox(it.sourceWidth, it.sourceHeight) }, doc.dpi, firstPage = flowStart(doc))
        val index = HashMap<Page, Int>(doc.pages.size * 2)
        doc.pages.forEachIndexed { i, p -> index[p] = i }
        return com.xnotes.platform.PdfExporter.FlowExport(doc.flow, frame) { index[it] }
    }

    /**
- Flatten the open note to a PDF written to [out], reporting per-page progress and
- polling [isCancelled] so a long export can show a dialog and be aborted. The caller
- runs this off the main thread; it throws on failure (no message side-effects) so the
- caller can tell success / failure / cancel apart.
     */
    fun exportPdf(
        out: OutputStream,
        onProgress: (Int, Int) -> Unit = { _, _ -> },
        isCancelled: () -> Boolean = { false },
    ) {
        // A private PdfSource, not the live [pdfSource], which a note switch mid-export would
        // close. A plain note has no PDF and renders identically.
        val src = state.document.pdfFile?.let { com.xnotes.platform.PdfSource.create(it) }
        try {
            com.xnotes.platform.PdfExporter.export(
                appContext, state.document, src, out,
                { exportPaper(state.document, it) },
                { page, r -> paintExportRuling(state.document, page, r) },
                onProgress, isCancelled,
                flow = flowExportHooks(state.document),
                title = title,
                headingBookmarks = settings.prefs.pdfHeadingBookmarks,
            )
        } finally {
            src?.close()
        }
    }

    val preferences: Preferences get() = settings.prefs

    /**
- First-run only: a device with no stylus/pen cannot draw at all under the default
- finger-pans behaviour, so turn finger-draw on automatically. Runs once per install
- (guarded by [Settings.fingerDrawAutoChecked]); only ever flips the default off→on,
- never on a device that has a pen — so a stylus tablet keeps finger-pans and any
- later choice in the Preferences dialog is preserved.
     */
    private fun maybeAutoEnableFingerDraw() {
        if (settings.fingerDrawAutoChecked) return
        var prefs = settings.prefs
        if (!prefs.fingerDraws && !com.xnotes.platform.DeviceCapabilities.hasStylus(appContext)) {
            prefs = prefs.copy(fingerDraws = true)
        }
        settings = settings.copy(prefs = prefs, fingerDrawAutoChecked = true)
        settingsRepo.save(settings)
    }

    private fun applySettings() {
        swatchesDark = resolvedAppearance(settings.prefs) != "light"
        toolbarColors = settings.toolbarColors(swatchesDark)
        otherSwatches = settings.toolbarColors(!swatchesDark)
        toolbarColorCount = settings.toolbarColorCount
        toolbarLayout = settings.toolbarLayout
        canvasToolbarLayout = settings.canvasToolbarLayout
        activeColorIndex = settings.activeColor.coerceIn(0, toolbarColorCount - 1)
        // Render always at 1x (the DPI/supersampling control was removed).
        renderScale = 1.0
        state.renderScale = 1.0
        sidebarVisible = settings.sidebarVisible
        shapeConfig = settings.shapeConfig
        controller.shapeConfig = settings.shapeConfig
        for (t in ToolDefaults.persistedTools) controller.setToolConfig(t, settings.configFor(t))
        controller.inkColor = toolbarColors[activeColorIndex]
        selectTool(settings.lastTool)
        pushToolsToCanvas()
        applyPagePrefsToState(settings.prefs)
    }

    /** The appearance mode to render: "system" follows the OS dark/light state. */
    private fun resolvedAppearance(p: Preferences): String =
        if (p.uiAppearance == "system") (if (systemInDarkMode) "dark" else "light") else p.uiAppearance

    /** The chrome palette for [p]: the system scheme (default-seeded below Android 12) or a custom seed. */
    private fun buildPalette(p: Preferences): Palette {
        val appearance = resolvedAppearance(p)
        val dark = appearance != "light"
        val m = when (p.materialMode) {
            MaterialColourMode.CUSTOM -> MaterialColors.seeded(p.materialAccent, dark, p.materialStyle, p.materialSurface, p.materialContrast)
            MaterialColourMode.SYSTEM -> dynamicMaterialColors(appContext, dark = dark)
                ?: MaterialColors.seeded(Preferences.DEFAULT_MATERIAL_ACCENT, dark, surfaceSeed = Preferences.DEFAULT_MATERIAL_SURFACE)
        }
        return Palette.material(appearance, m)
    }

    /** The OS dark/light state flipped (uiMode arrives via onConfigurationChanged, no activity
-  recreation): under the "system" appearance, rebuild the chrome and themed content live. */
    fun onSystemDarkModeChanged(dark: Boolean) {
        secondary?.onSystemDarkModeChanged(dark) // the other pane rethemes with this one
        if (systemInDarkMode == dark) return
        systemInDarkMode = dark
        if (settings.prefs.uiAppearance != "system") return
        applyPagePrefsToState(settings.prefs)
        republishFlow(invalidate = true)
        state.invalidateAllCaches()
        refreshView()
        prefsVersion++
        view.requestRender()
    }

    /** Thumbnails render with the theme, the page colour and the View defaults: a change to any starts a fresh cache. */
    private fun useThumbnailTheme() {
        val theme = "$palette|${state.pageColorOverride}|$viewDefaults"
        if (thumbnailTheme == theme) return
        thumbnailTheme = theme
        thumbnailGeneration = thumbCache.useTheme(theme)
        synchronized(noteThumbs) { noteThumbs.evictAll() }
        synchronized(pageThumbs) { pageThumbs.evictAll() }
        thumbnailVersion++
    }

    private fun penButtonTool(id: String, fallback: Tool): Tool? = if (id == "none") null else Tool.fromId(id) ?: fallback

    private fun applyPagePrefsToState(p: Preferences) {
        palette = buildPalette(p)
        com.xnotes.platform.AppNightMode.follow(appContext, p.uiAppearance)
        useSwatchesFor(dark = resolvedAppearance(p) != "light")
        cornerStyle = p.cornerStyle
        toolbarLook = p.toolbarLook
        glassLook = com.xnotes.ui.glass.GlassLook.of(p)
        state.palette = palette
        textMeasurer.autoTextColor = { defaultTextColor() }
        // Boxes following the theme take its text colour afresh.
        for (page in state.document.pages) for (item in page.items) if (item is TextItem) item.reflow()
        com.xnotes.core.model.AudioLook.current = palette.audioLook()
        infiniteOrNull?.applyPalette(palette)
        infiniteOrNull?.applyInputPrefs(
            p.fingerDraws,
            penButtonTool(p.penButtonTool, Tool.ERASER),
            penButtonTool(p.penButton2Tool, Tool.PAN),
            p.zoomLockPan,
            p.detectShapes,
            p.scrollMomentum,
        )
        infiniteOrNull?.applyZoomRange(p.canvasMinZoomPercent, p.canvasMaxZoomPercent)
        // Both surfaces' pads: the switch is about the device, not about one of them.
        pad.frontBuffering = !p.disableFrontBuffering
        infiniteOrNull?.pad?.frontBuffering = !p.disableFrontBuffering
        state.pageColorOverride = if (p.defaultTemplate == "color") p.pageColor else null
        useViewDefaultsFor(dark = resolvedAppearance(p) != "light")
        useThumbnailTheme()
        controller.fingerDraws = p.fingerDraws
        controller.zoomLockPan = p.zoomLockPan
        controller.flingEnabled = p.scrollMomentum
        controller.detectShapes = p.detectShapes
        flowText.markdownInput = p.markdownInput
        flowText.slashCommands = p.slashCommands
        flowText.highlight = { toolbarInk() }
        controller.penButtonTool = penButtonTool(p.penButtonTool, Tool.ERASER)
        controller.penButton2Tool = penButtonTool(p.penButton2Tool, Tool.PAN)
        controller.penButtonHover = p.penButtonHover
        state.sideMargin = p.sideMargin
        state.pageBorders = !p.hidePageBorders
        cacheMemoryMb = p.cacheMemoryMb
        state.cacheLimit = { cacheBudget() }
        state.minZoom = if (p.minZoomEnabled) p.minZoomPercent / 100.0 else CanvasState.MIN_ZOOM
        state.maxZoom = (if (p.maxZoomEnabled) p.maxZoomPercent / 100.0 else CanvasState.MAX_ZOOM)
            .coerceAtLeast(state.minZoom)
        state.clampZoomToLimits()
        state.relayout()
    }

    private var cacheMemoryMb = settings.prefs.cacheMemoryMb

    /** What an automatic page-cache budget comes to in this window, in bytes. */
    fun automaticCacheBudget(): Long {
        val m = viewContext.resources.displayMetrics
        val ram = com.xnotes.platform.DeviceMemory.total(viewContext)
        return com.xnotes.canvas.CacheBudget.automatic(m.widthPixels, m.heightPixels, com.xnotes.canvas.CacheBudget.ceiling(ram))
    }

    /** The HUD's tab row: parked tabs and what they hold against the budget, unloaded ones beside; null with one tab. */
    private fun tabsHud(): String? {
        val tabs = app.tabsOrNull ?: return null
        if (tabs.strip.order.size < 2) return null
        return "%d parked %.0f / %.0f MB  %d unloaded".format(
            tabs.parkedCount, tabs.parkedBytes / 1048576.0, tabBudget() / 1048576.0, tabs.unloadedCount,
        )
    }

    /** What an automatic tab memory budget comes to, in bytes. */
    fun automaticTabBudget(): Long = com.xnotes.core.tabs.TabBudget.automatic(Runtime.getRuntime().maxMemory())

    /** The most tab memory a user may set, in MB. */
    fun maxTabMemoryMb(): Int = com.xnotes.core.tabs.TabBudget.maxMb(Runtime.getRuntime().maxMemory())

    /** The memory the tabs off screen may hold, in bytes: the user's figure or the automatic one. */
    fun tabBudget(): Long = settings.prefs.tabMemoryMb.let { if (it > 0) it.toLong() shl 20 else automaticTabBudget() }

    /** The text of string [id], for chrome that has no resources of its own. */
    internal fun string(id: Int, vararg args: Any): String = appContext.getString(id, *args)

    /** The most cache memory a user may set on this device, in MB. */
    fun maxCacheMemoryMb(): Int = com.xnotes.canvas.CacheBudget.maxMb(com.xnotes.platform.DeviceMemory.total(viewContext))

    /** This pane's page-cache budget in bytes: the user's figure or the automatic one, halved while two panes show. */
    private fun cacheBudget(): Long {
        val whole = if (cacheMemoryMb > 0) cacheMemoryMb.toLong() shl 20 else automaticCacheBudget()
        return if (noteOpen && sibling?.noteOpen == true) whole / 2 else whole
    }

    /** Whether typed markdown markers convert; the text tool's config popup toggles it. */
    var markdownInput by mutableStateOf(settings.prefs.markdownInput)
        private set

    /** Set the Markdown shortcuts preference, applying it to both panes and persisting it. */
    fun setMarkdownInputPref(on: Boolean) {
        settings = settings.copy(prefs = settings.prefs.copy(markdownInput = on))
        settingsRepo.save(settings)
        for (editor in listOfNotNull(this, sibling)) {
            editor.markdownInput = on
            editor.flowText.markdownInput = on
        }
    }

    /** Whether "/" opens the command menu; the text tool's config popup toggles it. */
    var slashCommands by mutableStateOf(settings.prefs.slashCommands)
        private set

    /** Set the Slash commands preference, applying it to both panes and persisting it. */
    fun setSlashCommandsPref(on: Boolean) {
        settings = settings.copy(prefs = settings.prefs.copy(slashCommands = on))
        settingsRepo.save(settings)
        for (editor in listOfNotNull(this, sibling)) {
            editor.slashCommands = on
            editor.flowText.slashCommands = on
            if (!on) editor.slashDismissed = null
        }
    }

    /** Set fullscreen and persist it as an explicit choice (used by the toolbar, F11, and the
-  Preferences toggle); lightweight, no canvas refresh. */
    fun setFullscreenPref(v: Boolean) {
        fullscreen = v
        settings = settings.copy(prefs = settings.prefs.copy(startFullscreen = v))
        settingsRepo.save(settings)
        // An open Preferences pane holds its own copy, which would write the old value back.
        prefsVersion++
    }

    fun toggleFullscreen() = setFullscreenPref(!fullscreen)

    /** Apply edited preferences live and persist (used by the Preferences dialog). */
    fun applyPreferences(p: Preferences) {
        val marginChanged = p.sideMargin != settings.prefs.sideMargin
        settings = settings.copy(prefs = p)
        for (editor in listOfNotNull(this, sibling)) {
            editor.fullscreen = p.startFullscreen ?: !editor.deviceHasDisplayCutout
            editor.applyPagePrefsToState(p)
            editor.republishFlow(invalidate = true)
            editor.state.invalidateAllCaches()
            if (marginChanged) {
                if (editor.state.fitHeightActive) editor.state.fitHeight() else editor.state.fitWidth()
            }
            editor.refreshView()
            editor.prefsVersion++
            editor.view.requestRender()
        }
        settingsRepo.save(settings)
        tabsOrNull?.let { tabs ->
            tabs.budgetChanged()
            tabs.turn(settings.prefs.openInTabs)
        }
    }

    /** Apply preferences only the home screen reads, without the canvas refresh [applyPreferences] does. */
    fun applyHomePreferences(p: Preferences) {
        settings = settings.copy(prefs = p)
        cornerStyle = p.cornerStyle
        toolbarLook = p.toolbarLook
        glassLook = com.xnotes.ui.glass.GlassLook.of(p)
        saveSettingsSoon()
        prefsVersion++
    }

    /** Put the toolbar on [position], floating or docked there, as a carry of the bar chose. */
    fun placeToolbar(position: com.xnotes.settings.ToolbarPosition, floating: Boolean) {
        val look = toolbarLook.copy(position = position, floating = floating)
        if (look != toolbarLook) applyHomePreferences(preferences.copy(toolbarLook = look))
    }

    /** Apply an edited toolbar layout live and persist (used by the toolbar customiser). */
    fun applyToolbarLayout(layout: ToolbarLayout) {
        toolbarLayout = layout
        settings = settings.copy(toolbarLayout = layout)
        settingsRepo.save(settings)
    }

    /** The same, for the infinite canvas's bar. */
    fun applyCanvasToolbarLayout(layout: ToolbarLayout) {
        canvasToolbarLayout = layout
        infiniteOrNull?.toolbarLayout = layout
        settings = settings.copy(canvasToolbarLayout = layout)
        settingsRepo.save(settings)
    }

    /** Set how many colour swatches the toolbar shows (1-15) and persist. */
    fun applyToolbarColorCount(count: Int) {
        val c = count.coerceIn(1, InkPalette.MAX_SWATCHES)
        toolbarColorCount = c
        infiniteOrNull?.toolbarColorCount = c
        if (activeColorIndex >= c) pickColor(c - 1)
        settings = settings.copy(toolbarColorCount = c)
        settingsRepo.save(settings)
    }

    /**
- Hand the canvas the same persisted pen styles, shape style and ink the paged editor uses, so
- a pen tuned on one surface is that pen on the other rather than a second one that happens to
- look similar.
     */
    private fun pushToolsToCanvas() {
        val canvas = infiniteOrNull ?: return
        for (t in ToolDefaults.persistedTools) canvas.setToolConfig(t, settings.configFor(t))
        canvas.armShapeConfig(settings.shapeConfig)
        canvas.toolbarColors = toolbarColors
        canvas.recentColors = settings.recentColors
        canvas.toolbarColorCount = toolbarColorCount
        canvas.toolbarLayout = canvasToolbarLayout
        canvas.pickColor(activeColorIndex)
    }

    /** Snapshot live state into settings and save (call on pause/stop). */
    fun persist() {
        // A style tuned on the canvas is the same style, so whichever surface was last used wins.
        val fromCanvas = infiniteOrNull
        if (fromCanvas != null && canvasOpen) {
            for (t in ToolDefaults.persistedTools) controller.setToolConfig(t, fromCanvas.toolConfig(t))
            controller.shapeConfig = fromCanvas.shapeConfig
            shapeConfig = fromCanvas.shapeConfig
            activeColorIndex = fromCanvas.activeColorIndex
        }
        // Both panes of a split hold their own live tool state, so only the primary snapshots it
        // back into settings; otherwise the second pane's pens would overwrite the first pane's.
        if (pane == Pane.PRIMARY) {
            val tools = ToolDefaults.persistedTools.associateWith { controller.configFor(it) }
            settings = settings.copy(
                tools = tools,
                shapeConfig = controller.shapeConfig,
                toolbarColorsDark = if (swatchesDark) toolbarColors else otherSwatches,
                toolbarColorsLight = if (swatchesDark) otherSwatches else toolbarColors,
                toolbarColorCount = toolbarColorCount,
                activeColor = activeColorIndex,
                lastTool = tool,
                sidebarVisible = sidebarVisible,
                renderScale = renderScale,
            )
        }
        if (noteOpen) saveViewState() // remember this folder note's view for next time
        settingsRepo.save(settings)
        // The note + session writes are heavy for a big note; run them off the main thread so pressing
        // Home never freezes the UI. The process survives to finish them; the debounced autosave during
        // editing bounds any loss on an immediate hard kill.
        flushThen(showOverlay = false) {}
        flushCanvasAutosave()
        saveSession()
        saveCanvasSession()
        secondary?.persist() // the other pane's note has to be flushed on pause too
        if (pane == Pane.PRIMARY) {
            tabsOrNull?.persist()
            trayOrNull?.persist()
        }
    }

    /**
- The activity that owned this editor is gone. Its background work, the save and the session
- write from its pause among it, is handed to [RetiredEditors]: the next activity lets it run
- to its end, closes it to anything new, and only then builds its own editor.
     */
    fun retire() {
        secondary?.retire()
        com.xnotes.platform.PdfExports.forget(pdfReplaced)
        RetiredEditors.inProcess.add(background)
    }

    /** Persist the open canvas, or clear the stored one when a canvas is not what is open. */
    private fun saveCanvasSession() {
        val canvas = infiniteOrNull
        if (!canvasOpen || canvas == null) {
            canvasSession.clear()
            return
        }
        canvasSession.save(canvas.document, writeDocument = true)
    }

    /** Persist the working session (open document + zoom/scroll) so the next launch
-  reopens this note where the user left off, unsaved edits included. */
    private fun saveSession() {
        if (!sessionLoaded) return // don't overwrite the saved note before restore has applied
        if (!noteOpen || canvasOpen) { session.clear(); return } // nothing paged on top: wipe any stale session
        val contentChanged = contentVersion != lastSessionContentVersion
        lastSessionContentVersion = contentVersion
        // Snapshot on the main thread, then write the session off-thread, so saving a big note's
        // session never freezes the UI. Unconditionally, even for a view-state-only refresh: the
        // store re-encodes whatever it is handed when the session file is missing, and handing it
        // the live document would put the writer back on the mutating model.
        val snapshot = state.document.snapshot()
        val zoom = state.zoom
        val sx = state.scrollX
        val sy = state.scrollY
        val locked = zoomLocked
        val vo = noteViewOverrides
        autosaveScope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                session.save(snapshot, zoom, sx, sy, locked, vo, writeDocument = contentChanged)
            }
        }
    }

    /** What the last run left on screen, as its session's sidecar tells it, and the files that hold it. */
    private class LeftSession(val uri: String?, val name: String?, val dirty: Boolean, val files: List<String>)

    /**
- At launch: the document the last run left on screen. Only its session's sidecar is read. One
- holding edits its file lacks moves to the tab session of the tab [adopt] names, to wake from
- there; any other is let go, its file holding all of it.
     */
    suspend fun adoptLaunchSession(adopt: (uri: String?, name: String?) -> Long) {
        val left = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            fun read(sidecar: String, nameKey: String, files: List<String>): LeftSession {
                val m = com.xnotes.platform.JsonStore(java.io.File(sessionDir, sidecar)).read()
                return LeftSession(m.optString("path").ifEmpty { null }, m.optString(nameKey).ifEmpty { null }, m.optBoolean("dirty", false), files)
            }
            when {
                java.io.File(sessionDir, "canvas.xcanvas").exists() ->
                    read("canvas-session.json", "display_name", listOf("canvas.xcanvas", "canvas-session.json"))
                java.io.File(sessionDir, "document.xnote").exists() ->
                    read("session.json", "displayName", listOf("document.xnote", "session.json"))
                else -> null
            }
        }
        val into = left?.takeIf { it.dirty }?.let { tabSessionDir(adopt(it.uri, it.name)) }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (into != null && left != null) {
                into.deleteRecursively()
                into.mkdirs()
                for (f in left.files) {
                    val from = java.io.File(sessionDir, f)
                    val to = java.io.File(into, f)
                    if (from.exists() && !from.renameTo(to)) runCatching { from.copyTo(to, overwrite = true) }
                }
            }
            session.clear()
            canvasSession.clear()
        }
        sessionLoaded = true
    }

    private fun refreshView() {
        if (editingTable != null || tableMenu != null) tableChromeTick++
        followNotePeek()
        if (!canvasTouched) settlePdfTextMenu()
        zoomPercent = (state.zoom * 100).roundToInt()
        zoomFit = when {
            state.fitWidthActive -> R.string.fit_width_short
            state.fitHeightActive -> R.string.fit_height_short
            else -> null
        }
        pageIndex = state.currentPageIndex()
        warmVisibleLinks(pageIndex)
        if (controller.isEditingText) editingField = controller.editingField()
        refreshTextBar()
    }

    /** Proactively parse the current page's PDF links off-thread (coalesce + cancel-stale) so a tap
-  lands on a warm cache. Cheap and idempotent; a fast scroll keeps moving the target, so only the
-  page it settles on is parsed, never a backlog. The on-tap parse stays as a fallback. */
    private fun warmVisibleLinks(pageIndex: Int) {
        val src = pdfSource ?: return
        val pdfIdx = state.document.pages.getOrNull(pageIndex)?.pdfKey ?: return
        src.warmLinks(pdfIdx)
    }

    /** Recompute the floating text style bar's anchor + values (it follows pan/zoom/selection). */
    private fun refreshTextBar() {
        textBar = controller.computeTextBar()
    }

    /** Set the active text box's font family (and the family new boxes are created with). */
    override fun setTextFace(face: FontFace) {
        controller.setTextFace(face)
        refreshTextBar()
    }

    /** Set the active text box's point size (and the size new boxes are created with). */
    override fun setTextPointSize(size: Double) {
        controller.setTextPointSize(size)
        refreshTextBar()
    }

    override fun updateEditingText(text: String) {
        controller.updateEditingText(text)
    }

    override fun commitText(text: String?) {
        controller.commitTextEdit(text, select = true)
    }

    /** A one-finger drag over the editor scrolls the page (edit stays open), not the box's own text. */
    override fun panWhileEditing(dxFinger: Float, dyFinger: Float) {
        controller.panWhileEditing(dxFinger.toDouble(), dyFinger.toDouble())
    }

    // --- page styles (paper colour + ruling): document-wide ("All Pages") and per-page ---

    /** The document-wide style override; per-page styles layer on top (see [PageStyle]). */
    val documentStyle: PageStyle get() = state.document.style

    /** The page in view, or null when there is none. */
    val currentPage: Page? get() = state.document.pages.getOrNull(state.currentPageIndex())

    /** The current page's own style override (an empty [PageStyle] when there is no page). */
    val currentPageStyle: PageStyle
        get() = currentPage?.style ?: PageStyle()

    /** The saved All Pages style stamped onto newly created notes (empty ⇒ app built-ins). */
    var newNoteStyle by mutableStateOf(settings.newNoteStyle)
        private set

    /** Save (or, passing an empty style, forget) the All Pages style new notes start with. */
    fun saveNewNoteStyle(style: PageStyle) {
        if (newNoteStyle == style) return
        // New notes copy their template from the library, so adopt one only this note carries.
        style.template?.let { if (TemplateLibrary.entry(it) == null) keepNoteTemplate(it) }
        newNoteStyle = style
        settings = settings.copy(newNoteStyle = style)
        settingsRepo.save(settings)
    }

    /** The flow defaults stamped onto newly created notes: the saved ones, else [factoryFlow]. */
    var newNoteFlow by mutableStateOf(settings.newNoteFlow ?: factoryFlow)
        private set

    /** Save (or, passing [factoryFlow], forget) the flow defaults new notes start with. */
    /** What a new text box starts as before anyone sets it: the note text's own font and size, bare. */
    val factoryBox: com.xnotes.core.model.BoxDefaults get() = com.xnotes.core.model.BoxDefaults(factoryFlow.face, factoryFlow.sizePt)

    /** What a new text box starts as: the Text box tool's popup. App-wide. */
    var boxDefaults by mutableStateOf(settings.textBox ?: factoryBox)
        private set

    init {
        controller.boxDefaults = boxDefaults
    }

    fun saveBoxDefaults(defaults: com.xnotes.core.model.BoxDefaults) {
        if (boxDefaults == defaults) return
        boxDefaults = defaults
        controller.boxDefaults = defaults
        settings = settings.copy(textBox = defaults.takeIf { it != factoryBox })
        settingsRepo.save(settings)
    }

    override fun selectedTextBox(): TextItem? = if (hasSelection) controller.selectedItems().singleOrNull() as? TextItem else null

    override fun editSelectedTextBox() {
        selectionMenu = null
        controller.editSelectedText()
    }

    override fun setSelectedBoxStyle(style: com.xnotes.core.model.BoxStyle, preview: Boolean) = controller.restyleSelectedBox(style, preview)

    fun saveNewNoteFlow(defaults: FlowDefaults) {
        if (newNoteFlow == defaults) return
        newNoteFlow = defaults
        settings = settings.copy(newNoteFlow = defaults.takeIf { it != factoryFlow })
        settingsRepo.save(settings)
    }

    /** The saved background stamped onto newly created canvases (null ⇒ app built-ins). */
    var newCanvasBackground by mutableStateOf(settings.newCanvasBackground)
        private set

    /** Save (or, passing null, forget) the background new canvases start with. */
    fun saveNewCanvasBackground(background: com.xnotes.core.infinite.CanvasBackground?) {
        if (newCanvasBackground == background) return
        newCanvasBackground = background
        settings = settings.copy(newCanvasBackground = background)
        settingsRepo.save(settings)
    }

    override fun swatches(role: SwatchRole): List<Rgba> = settings.swatchesFor(role)

    /** Recolour one circle; notes keep the colours they already use. */
    override fun setSwatch(role: SwatchRole, index: Int, color: Rgba) {
        settings = settings.withSwatch(role, index, color)
        saveSettingsSoon()
    }

    /** A blank document at the user's default page size, custom dimensions included. */
    private fun blankDocument(): Document {
        val (w, h) = settings.prefs.newPagePixels()
        return Document.blankPixels(Document.DEFAULT_NEW_PAGES, w, h).also { it.created = System.currentTimeMillis() }
    }

    /** Stamp the saved new-note defaults (page style + flow config) onto a fresh [doc]. */
    private fun stampNewNoteDefaults(doc: Document): Document {
        doc.style = settings.newNoteStyle
        TemplateLibrary.embed(doc, doc.style.template, imageDir)
        // A default whose template left the library falls back to the built-in ruling.
        doc.style.template?.let { key ->
            if (key != PageTemplates.NONE && !PageTemplates.isBuiltIn(key) && key !in doc.templates && key !in doc.templatePackages) {
                doc.style = doc.style.withTemplate(null, PageTemplates.NONE)
            }
        }
        (settings.newNoteFlow ?: factoryFlow).applyTo(doc.flow)
        return doc
    }

    /** Replace the document-wide ("All Pages") style override, and with it the own styles in [pages]. */
    fun setDocumentStyle(style: PageStyle, pages: Map<Page, PageStyle> = emptyMap()) {
        val prev = state.document.style
        if (prev == style && pages.isEmpty()) return
        TemplateLibrary.embed(state.document, style.template, imageDir)
        state.document.style = style
        for ((page, own) in pages) {
            page.style = own
            state.invalidateBackground(page)
        }
        applyStyleChange(prev, style, state.document.pages.toList())
    }

    /** Set the All Pages template to [key]; [memory] keeps what the note and the pages following it had for the one left. */
    fun setDocumentTemplate(key: String, memory: TemplateMemory) {
        val change = memory.pickForNote(state.document, key)
        setDocumentStyle(change.style, change.pages)
    }

    /** All Pages back to Default: [memory] forgets everything, and the pages following the note lose their settings. */
    fun resetDocumentStyle(memory: TemplateMemory) {
        val change = memory.resetNote(state.document)
        setDocumentStyle(change.style, change.pages)
    }

    /** Set the current page's template to [key] (null follows All Pages); [memory] keeps what it had for the one left. */
    fun setCurrentPageTemplate(key: String?, memory: TemplateMemory) {
        val page = currentPage ?: return
        setCurrentPageStyle(memory.pickForPage(state.document, page, key))
    }

    /** Replace the current page's style override. */
    fun setCurrentPageStyle(style: PageStyle) {
        val page = currentPage ?: return
        val prev = page.style
        if (prev == style) return
        TemplateLibrary.embed(state.document, style.template, imageDir)
        page.style = style
        applyStyleChange(prev, style, listOf(page))
    }

    // --- page margins (extra paper on any edge): document-wide ("All Pages") and per-page ---

    /** The document-wide margin override; per-page margins layer on top (see [PageMargins]). */
    val documentMargins: PageMargins get() = state.document.margins

    /** The current page's own margin override (an empty [PageMargins] when there is no page). */
    val currentPageMargins: PageMargins
        get() = state.document.pages.getOrNull(state.currentPageIndex())?.margins ?: PageMargins()

    /** Replace the document-wide ("All Pages") margin override. */
    fun setDocumentMargins(margins: PageMargins) {
        if (state.document.margins == margins) return
        state.document.margins = margins
        applyMarginChange()
    }

    /** Replace the current page's margin override. */
    fun setCurrentPageMargins(margins: PageMargins) {
        val page = state.document.pages.getOrNull(state.currentPageIndex()) ?: return
        if (page.margins == margins) return
        page.margins = margins
        applyMarginChange()
    }

    /**
- Apply a margin change and persist it (dirty -> autosave) — deliberately **not** onto the undo
- stack, like a style change. A margin resizes the paper, so every cached surface is now the
- wrong shape: they are dropped rather than repaired, and the document is laid out again.
     */
    private fun applyMarginChange() {
        state.invalidatePageGeometry()
        state.relayout()
        state.document.dirty = true
        refreshContent()
        view.requestRender()
    }

    /** The size pages added to the note take, or null when each takes the size of the page before it. */
    val newPageSize: PageSizeChoice? get() = state.document.newPageSize

    /** Replace [newPageSize]; saved with the note but, like a style change, not an undo step. */
    fun setNewPageSize(size: PageSizeChoice?) {
        if (state.document.newPageSize == size) return
        state.document.newPageSize = size
        state.document.dirty = true
        refreshContent()
    }

    /**
- Apply a style change to the caches and persist it (dirty -> autosave) — deliberately **not**
- onto the undo stack. The paper colour is filled live each frame, so a colour-only change just
- repaints; a ruling change ([pages] are the pages it may affect) rebuilds their background caches.
     */
    private fun applyStyleChange(prev: PageStyle, next: PageStyle, pages: List<Page>) {
        val rulingChanged = prev.template != next.template ||
            prev.patternColor != next.patternColor ||
            prev.spacing != next.spacing ||
            prev.accentColor != next.accentColor ||
            prev.params != next.params ||
            prev.colors != next.colors
        if (rulingChanged) {
            if (pages.size == 1) state.invalidateBackground(pages[0]) else state.invalidateAllBackgrounds()
        } else {
            state.invalidatePaper()
        }
        state.document.dirty = true
        refreshContent()
        view.requestRender()
    }

    // --- export-time style resolution: resolved against the document being exported (which may be a
    //     closed note loaded by URI, or a page subset), not necessarily the open one ---

    private fun exportPaper(doc: Document, page: Page): Rgba =
        page.resolvedPageColor(doc, state.pageColorOverride) ?: state.palette.paper

    private fun paintExportRuling(doc: Document, page: Page, r: Renderer) {
        val cover = exportFootprint(doc, page)
        paintPaperStrips(r, page.paperStrips(doc, exportPaper(doc, page)))
        TemplateLibrary.paint(r, doc, page, cover, cover)
    }

    /** [page]'s whole paper in page space, margins included, resolved against [doc] (export/thumbnails). */
    private fun exportFootprint(doc: Document, page: Page): com.xnotes.core.geometry.Rect {
        val i = page.insets(doc)
        return com.xnotes.core.geometry.Rect(-i.left, -i.top, i.left + page.width + i.right, i.top + page.height + i.bottom)
    }

    private fun refreshContent() {
        republishFlowIfStale()
        canUndo = history.canUndo
        canRedo = history.canRedo
        pageCount = state.document.pages.size
        dirty = state.document.dirty
        title = state.document.title
        contentVersion++
        AudioPlayback.closeIfGone(this)
        refreshView()
        refreshSearch()
        if (autosaveUri != null && state.document.dirty) scheduleAutosave()
    }

    // --- side panel ---

    /** A live snapshot of the document's pages, for the side panel (recompose keyed on [contentVersion]). */
    fun pagesSnapshot(): List<Page> = state.document.pages.toList()

    fun pageAt(index: Int): Page? = state.document.pages.getOrNull(index)

    /** The side panel's tab; the panel's own button opens it on Pages. */
    var sidePanelTab by mutableStateOf(SidePanelTab.PAGES)

    /** Bumped to send focus to the search field, its tab open already or not. */
    var searchFocusTick by mutableStateOf(0)
        private set

    /** The tab the panel goes back to when search closes. */
    private var tabBeforeSearch = SidePanelTab.PAGES

    /** Whether the side panel is showing search instead of its tabs. */
    val searchOpen: Boolean get() = sidebarVisible && sidePanelTab == SidePanelTab.SEARCH

    /** Shows the side panel's search with its field focused (Ctrl+F, the toolbar's Search). */
    fun openSearch() {
        if (sidePanelTab != SidePanelTab.SEARCH) tabBeforeSearch = if (sidebarVisible) sidePanelTab else SidePanelTab.PAGES
        sidePanelTab = SidePanelTab.SEARCH
        sidebarVisible = true
        searchFocusTick++
    }

    /** Search gives the panel back to its tabs, where it was before. */
    fun closeSearch() {
        if (sidePanelTab == SidePanelTab.SEARCH) sidePanelTab = tabBeforeSearch
    }

    /** The toolbar's Search: opens search, or puts the panel away when search is what it shows. */
    fun toggleSearch() {
        if (searchOpen) {
            sidebarVisible = false
            sidePanelTab = tabBeforeSearch
        } else {
            openSearch()
        }
    }

    // --- search (the side panel's Search tab) ---

    var searchQuery by mutableStateOf("")
        private set
    var searchMatchCase by mutableStateOf(false)
        private set
    var searchWholeWords by mutableStateOf(false)
        private set

    /** The open search's matches so far; null while the tab is closed or the query empty. */
    var searchResults by mutableStateOf<SearchResults?>(null)
        private set

    /** The match prev and next step from, tinted stronger on its page. */
    var searchCurrent by mutableStateOf<SearchHit?>(null)
        private set

    private var search: SearchSession? = null

    /** The page a scan started from, which its first match is picked after. */
    private var searchFrom = 0

    /** The match to stay on when a scan reruns because the note changed. */
    private var searchKeep: SearchHit? = null
    private var searchStampSeen = 0L

    /** A fresh query's first match is brought into view once it is known (an edit's rerun stays put). */
    private var searchReveal = false

    private val searchUi = object : com.xnotes.core.search.UiThread {
        private val handler = android.os.Handler(android.os.Looper.getMainLooper())

        override fun post(r: Runnable) {
            handler.post(r)
        }

        override fun postDelayed(r: Runnable, delayMs: Long) {
            handler.postDelayed(r, delayMs)
        }

        override fun cancel(r: Runnable) {
            handler.removeCallbacks(r)
        }
    }

    /** What a search of this note reads: [src] for the PDF, the live model for the rest. */
    private fun searchCorpus(src: com.xnotes.platform.PdfSource?) = object : SearchCorpus {
        override fun pdfPages(): IntArray = state.document.pages.let { ps -> IntArray(ps.size) { ps[it].pdfKey ?: -1 } }

        override fun typedTexts(): List<TypedText> {
            republishFlowIfStale()
            return TypedTexts.of(state.document.pages, state.document.flow, publishedFlow?.frame)
        }

        override fun pdfText(index: Int): SearchText? = src?.searchText(index)
    }

    /** The Search tab came into view: a session starts, looking for the query it last had. */
    fun openSearchSession() {
        if (search != null) return
        search = SearchSession(searchCorpus(pdfSource), searchUi, searchWorker).also { it.onResults = ::onSearchResults }
        searchStampSeen = searchStamp()
        runSearch(now = true)
    }

    /** The Search tab went away: the session ends, letting go of the texts it read and its tints. */
    fun closeSearchSession() {
        search?.close()
        search = null
        searchResults = null
        searchCurrent = null
        searchKeep = null
        searchTints.show(null, null)
    }

    fun searchFor(text: String) {
        if (text == searchQuery) return
        searchQuery = text
        runSearch(now = false)
    }

    fun toggleSearchMatchCase() {
        searchMatchCase = !searchMatchCase
        runSearch(now = true)
    }

    fun toggleSearchWholeWords() {
        searchWholeWords = !searchWholeWords
        runSearch(now = true)
    }

    /** Steps to the next match, or back to the one before, round the ends. */
    fun searchStep(forward: Boolean) {
        val r = searchResults ?: return
        if (r.count == 0) return
        val i = searchCurrent?.let(r::indexOf)?.takeIf { it >= 0 }
        val next = when {
            i == null -> r.firstFrom(state.currentPageIndex())?.takeIf { it >= 0 } ?: 0
            forward -> (i + 1) % r.count
            else -> (i - 1 + r.count) % r.count
        }
        showSearchHit(r.hit(next))
    }

    /** Makes [hit] the current match and brings it into view. */
    fun showSearchHit(hit: SearchHit) {
        searchCurrent = hit
        searchReveal = false
        searchTints.show(searchResults, hit)
        searchTints.reveal(hit)
    }

    private fun runSearch(now: Boolean, keep: SearchHit? = null) {
        val s = search ?: return
        searchKeep = keep
        searchReveal = keep == null
        searchFrom = keep?.page ?: state.currentPageIndex()
        s.search(SearchQuery(searchQuery, searchMatchCase, searchWholeWords), searchFrom, now)
    }

    private fun onSearchResults(r: SearchResults?) {
        searchResults = r
        val was = searchCurrent
        if (r == null) {
            searchCurrent = null
        } else if (was == null || r.indexOf(was) < 0) {
            val keep = searchKeep
            val kept = keep?.let { k -> r.hitsOn(k.page).firstOrNull { it.target == k.target && it.sourceStart == k.sourceStart } }
            val i = if (kept != null) r.indexOf(kept) else r.firstFrom(searchFrom)
            searchCurrent = if (i != null && i >= 0) r.hit(i) else null
            if (searchCurrent != null) searchKeep = null
        }
        val current = searchCurrent
        searchTints.show(r, current)
        if (searchReveal && current != null) {
            searchReveal = false
            searchTints.reveal(current)
        }
    }

    /** Changes whenever what a search reads does: the flow, the page list, a text box. */
    private fun searchStamp(): Long {
        var stamp = flowStamp()
        for (p in state.document.pages) {
            stamp = stamp * 31 + System.identityHashCode(p) + (p.pdfKey ?: -1)
            for (item in p.items) {
                if (item is com.xnotes.core.model.TextItem) stamp = stamp * 31 + System.identityHashCode(item) + item.text.hashCode()
            }
        }
        return stamp
    }

    /** Looks again when an edit changed what the open search reads, staying on the match it was on. */
    private fun refreshSearch() {
        if (search == null) return
        val stamp = searchStamp()
        if (stamp == searchStampSeen) return
        searchStampSeen = stamp
        runSearch(now = false, keep = searchCurrent)
    }

    /**
- A page's display height/width ratio (rotation-aware). The side panel reserves each thumbnail
- row's height from this so rows don't grow when their bitmap finishes loading — that resizing
- was what made the scrollbar thumb wobble while scrolling (its size is derived from the
- visible rows' heights).
     */
    fun pageAspectRatio(page: Page): Float = (state.displayH(page) / state.displayW(page)).toFloat()

    /**
- Renders a page to a thumbnail bitmap (paper + PDF/template background + items). [active] is
- polled before the costly steps (PDF background, each item) so a render abandoned mid-flight —
- the side-panel row scrolled out of view — bails out instead of burning CPU the scroll needs.
- [lineFloor] is the template's thinnest line in output px.
     */
    fun renderThumbnail(page: Page, widthPx: Int, active: () -> Boolean = { true }, forExport: Boolean = false, lineFloor: Double = 0.0): android.graphics.Bitmap? {
        val cover = state.footprint(page)
        val scale = widthPx / cover.w
        val w = widthPx.coerceAtLeast(1)
        val h = (cover.h * scale).toInt().coerceAtLeast(1)
        val surface = com.xnotes.platform.AndroidRasterSurface.create(w, h)
        val paper = state.paperColor(page)
        surface.fill(paper)
        val r = surface.renderer()
        r.scale(scale, scale)
        r.translate(-cover.left, -cover.top)
        paintPaperStrips(r, page.paperStrips(state.document, paper))
        if (!active()) return null
        // Paints the PDF page too, not just the ruling.
        com.xnotes.platform.PdfSource.withPriority(com.xnotes.platform.PdfPriority.THUMBNAIL) {
            paintBackground(page, r, scale, cover, lineFloor / scale)
        }
        val items = itemsSnapshot(page).let { if (forExport) it.forExport() else it }
        val under = PageLayers.underText(items)
        for (i in 0 until under) items[i].paint(r)
        state.paintFlow?.invoke(page, r, cover)
        (r as? com.xnotes.platform.AndroidRenderer)?.let { ar ->
            ar.mathPace = com.xnotes.platform.MathRendering.Pace.STILL
            state.paintMath?.invoke(page, ar, cover)
            if (ar.standIns > 0) thumbsAwaitMath = true
        }
        for (i in under until items.size) {
            if (!active()) return null
            items[i].paint(r)
        }
        // Painting built this page's ribbons, and the grid renders pages nowhere near the viewport.
        // Register it so the frame loop's sweep reclaims them like any other off-band page.
        state.noteGeometryBuilt(page)
        return surface.bitmap
    }

    /**
- A defensive copy of a page's items: thumbnails render off the main thread, so iterating
- [Page.items] directly can race a main-thread edit and throw [ConcurrentModificationException].
- Retries a few times (an edit is momentary), then gives up rather than crash — a dropped frame
- re-renders on the next [contentVersion] bump.
     */
    private fun itemsSnapshot(page: Page): List<CanvasItem> {
        repeat(8) {
            try {
                return ArrayList(page.items)
            } catch (_: java.util.ConcurrentModificationException) {
                // a main-thread edit landed mid-copy; retry
            }
        }
        return emptyList()
    }

    /** An already-rendered side-panel thumbnail for [page] at the current content, or null. */
    fun cachedPageThumbnail(page: Page): ImageBitmap? = synchronized(pageThumbs) {
        if (pageThumbsVersion != contentVersion) {
            pageThumbs.evictAll()
            pageThumbsVersion = contentVersion
        }
        pageThumbs.get(page)
    }

    /**
- The side-panel thumbnail for [page], rendered off the main thread and cached so scrolling the
- panel reuses bitmaps instead of re-rendering each page on every pass — that re-render churn
- (heap allocation + GC) was what made the panel scroll janky. Keyed by page identity, so a
- reorder keeps it; dropped wholesale when [contentVersion] moves (see [cachedPageThumbnail]).
     */
    suspend fun pageThumbnail(page: Page, widthPx: Int): ImageBitmap? {
        val generation = thumbnailGeneration
        val version = contentVersion
        cachedPageThumbnail(page)?.let { return it }
        return withContext(Dispatchers.Default) {
            cachedPageThumbnail(page)?.let { return@withContext it }
            // Render in page space sized so the rotated result lands at [widthPx] wide.
            val renderW = (state.outerW(page) * (widthPx / state.displayW(page))).roundToInt().coerceAtLeast(1)
            val bmp = renderThumbnail(page, renderW, active = { isActive && isCurrentThumbnail(generation) }, lineFloor = 1.0)
                ?.let { rotateForView(it) } ?: return@withContext null
            synchronized(pageThumbs) {
                if (!isActive || !isCurrentThumbnail(generation) || version != contentVersion) {
                    bmp.recycle()
                    null
                } else {
                    bmp.asImageBitmap().also { pageThumbs.put(page, it) }
                }
            }
        }
    }

    /** Rotate a page-space bitmap by the view rotation, for thumbnails that mirror the canvas. */
    private fun rotateForView(bmp: android.graphics.Bitmap): android.graphics.Bitmap {
        val deg = viewSettings.rotation
        if (deg == 0) return bmp
        val m = android.graphics.Matrix().apply { postRotate(deg.toFloat()) }
        return android.graphics.Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    fun addBookmark(label: String) {
        state.document.bookmarks.add(Bookmark(state.currentPageIndex(), label))
        bookmarksChanged()
    }

    /** Bookmark page [index], or take its bookmarks off, with Undo, when it has some. */
    fun toggleBookmark(index: Int) {
        val marks = state.document.bookmarks
        val taken = marks.withIndex().filter { it.value.page == index }
        if (taken.isEmpty()) {
            marks.add(Bookmark(index, appContext.getString(R.string.page_n, index + 1)))
        } else {
            for ((slot, _) in taken.asReversed()) marks.removeAt(slot)
            say(appContext.getString(R.string.bookmark_removed), appContext.getString(R.string.undo) to {
                for ((slot, mark) in taken) marks.add(slot.coerceAtMost(marks.size), mark)
                bookmarksChanged()
            })
        }
        bookmarksChanged()
    }

    private fun bookmarksChanged() {
        state.document.dirty = true
        bookmarkVersion++
        dirty = true
        view.requestRender()
    }

    fun renameBookmark(mark: Bookmark, label: String) {
        val found = state.document.bookmarks.firstOrNull { it === mark } ?: return
        if (label.isBlank() || label == found.label) return
        found.label = label
        state.document.dirty = true
        bookmarkVersion++
        dirty = true
    }

    fun removeBookmark(mark: Bookmark) {
        val i = state.document.bookmarks.indexOfFirst { it === mark }
        if (i < 0) return
        state.document.bookmarks.removeAt(i)
        bookmarksChanged()
    }

    // --- file operations (SAF streams provided by the activity) ---

    /**
- Open the note at [uri], driving the "Opening note…" dialog via [opening]. The heavy part is
- [DocumentCodec.read] streaming a (possibly large) embedded PDF out to a temp file; on the main
- thread that would freeze the UI and stall the spinner, so only the read runs on IO and the
- document swap ([replaceDocument], which only invalidates caches and requests an off-thread
- render) stays on the caller's main thread. A mid-read Cancel ([cancelOpenInProgress]) discards
- the loaded note and leaves the explorer as it was. A second tap while one open is in flight is
- ignored, so two reads never race to swap in a document.
     */
    suspend fun openAsync(uri: String, name: String? = null) =
        openFrom(uri, name) { timing -> readStoredNote(uri, name, timing, ask = true) }

    /**
- [openAsync]'s work, with the note read by [read]. [unsaved] opens it as holding changes its
- file does not have yet, so the next save writes them.
     */
    private suspend fun openFrom(
        uri: String,
        name: String?,
        unsaved: Boolean = false,
        read: (com.xnotes.format.DocumentCodec.ReadTiming) -> Document?,
    ) {
        if (opening) return
        openCancelled.set(false)
        opening = true
        val t0 = System.nanoTime()
        var readMs = -1L
        var opened = false
        var holding: String? = null
        try {
            val readStart = System.nanoTime()
            var fileBytes = -1L
            val timing = com.xnotes.format.DocumentCodec.ReadTiming()
            val pdf = DocumentKind.ofName(name.orEmpty()) == DocumentKind.PDF
            // On screen from here: an export of this file that is running is dropped, and none starts.
            if (pdf) com.xnotes.platform.PdfExports.hold(uri)
            opened = false
            holding = uri.takeIf { pdf }
            val doc = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                fileBytes = fileSizeOf(uri)
                read(timing)?.also {
                    it.created = settleCreated(uri, it.created)
                    // Pages already behind their note, from another session or device, are drawn when this one closes.
                    if (pdf && pagesBehind(uri)) com.xnotes.platform.PdfExports.stale(uri, name.orEmpty())
                }
            }
            readMs = (System.nanoTime() - readStart) / 1_000_000
            state.lastOpenInflateMs = timing.inflateMs
            state.lastOpenParseMs = timing.parseMs
            state.lastOpenAssetsMs = timing.assetsMs
            state.lastOpenCompactMs = timing.compactMs
            android.util.Log.i(
                "xnotes.save",
                "open read ${readMs}ms = inflate ${timing.inflateMs} + parse ${timing.parseMs}" +
                    " + assets ${timing.assetsMs} + compact ${timing.compactMs}, $fileBytes bytes",
            )
            if (doc == null) { message = appContext.getString(R.string.err_open_that_note); return }
            if (openCancelled.get()) { doc.pdfFile?.delete(); deleteImageTemps(doc); return } // tapped Cancel mid-read; stay put
            doc.path = uri
            doc.displayName = name
            doc.dirty = false
            replaceDocument(doc)
            state.openFileBytes = fileBytes
            state.lastSaveBytes = fileBytes // the on-disk size, until the first autosave rewrites it
            maybeBindAutosave(uri) // resume autosaving if this note lives in the granted folder
            noteOpen = true // push the editor on top of backstage (only on a successful open)
            nowShowing()
            opened = true
            rememberOpened(uri, name)
            if (unsaved) {
                state.document.dirty = true
                refreshContent() // which starts the save, for a note that autosaves
            }
        } catch (e: PdfChangedElsewhere) {
            // Not opened yet: which version it opens as is the user's to say.
            pdfConflict = PdfConflict(uri, name, e.staged)
        } catch (e: XNoteFormatException) {
            message = appContext.getString(R.string.err_not_xnotes)
        } catch (e: PdfUnreadable) {
            val locked = e.error == com.xnotes.platform.PdfOpenError.PASSWORD
            message = appContext.getString(if (locked) R.string.err_pdf_password else R.string.err_open_note)
        } catch (e: Exception) {
            message = appContext.getString(R.string.err_open_note)
        } finally {
            // Record the timings for the debug overlay, so a genuinely fast open (read < 160ms, no
            // spinner) can be told apart from a bug where the spinner is wrongly skipped.
            state.lastOpenReadMs = readMs
            state.lastOpenTotalMs = (System.nanoTime() - t0) / 1_000_000
            opening = false
            // An open that did not put the note on screen lets its file go again.
            if (!opened) holding?.let { com.xnotes.platform.PdfExports.release(it) }
        }
    }

    /** Aborts an in-flight open (the dialog's Cancel) so the loaded note is discarded, not shown. */
    fun cancelOpenInProgress() { openCancelled.set(true) }

    /** Whether the last open was cancelled rather than failing. */
    val openWasCancelled: Boolean get() = openCancelled.get()

    /** A stored PDF that PDFium would not open, and why. */
    private class PdfUnreadable(val error: com.xnotes.platform.PdfOpenError?) : Exception()

    /**
- The note the stored file at [uri] holds; [name] is the file's, when the caller has it. A
- `.pdf` gives the note inside it when it is an xnotes PDF, and otherwise a note of its pages
- with nothing on them yet. Every reader of a stored note comes through here, so none of them
- can take a PDF for a bundle. The document's files are temps the caller owns. IO.
     *
- With [ask], a PDF that another app has written to since xnotes last did is not read at all:
- [PdfChangedElsewhere] is thrown, for the user to be asked which version to keep.
     */
    private fun readStoredNote(uri: String, name: String? = null, timing: DocumentCodec.ReadTiming? = null, ask: Boolean = false): Document? {
        val u = android.net.Uri.parse(uri)
        if (DocumentKind.ofName(name ?: queryDisplayName(u).orEmpty()) != DocumentKind.PDF) {
            return appContext.contentResolver.openInputStream(u)?.use { codec.read(it, pdfDir, imageDir, timing) }
        }
        // Under the file's lock, so a read never meets an export being copied over the file.
        return com.xnotes.platform.PdfExports.locked(uri) {
            // Another app's bytes after ours. An open asks which to keep; a tile or an export takes ours.
            if (ask && inspectPdf(uri) is XnotesPdf.Inspection.Appended) throw PdfChangedElsewhere(null)
            withNoteInside(u) { note ->
                val input = java.io.BufferedInputStream(java.nio.channels.Channels.newInputStream(note), 64 * 1024)
                codec.read(input, pdfDir, imageDir, timing)
            } ?: pagesOfPdf(u, ask)
        }
    }

    /**
- Hand [read] the note inside the PDF at [uri], as a window of the open file; null when it holds
- none of ours. A PDF another app has appended to still holds ours underneath, and gives that.
     */
    private fun <T> withNoteInside(uri: android.net.Uri, read: (FileWindow) -> T): T? =
        appContext.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            // As in [entriesOf], the stream built on the descriptor is never closed.
            val ch = java.io.FileInputStream(pfd.fileDescriptor).channel
            val note = when (val found = XnotesPdf.inspect(ch)) {
                is XnotesPdf.Inspection.Ours -> XnotesPdf.embedded(ch, found)
                is XnotesPdf.Inspection.Appended -> XnotesPdf.embedded(FileWindow(ch, 0L, found.ownLength), found.own)
                // A save that never finished: the note as it was before that save is whole underneath.
                is XnotesPdf.Inspection.Torn -> XnotesPdf.embedded(FileWindow(ch, 0L, found.ownLength), found.own)
                XnotesPdf.Inspection.Plain, XnotesPdf.Inspection.Unreadable -> null
            }
            note?.let(read)
        }

    /** Whether the pages of the PDF at [uri] are behind the note inside it. IO. */
    private fun pagesBehind(uri: String): Boolean = when (val found = inspectPdf(uri)) {
        is XnotesPdf.Inspection.Ours -> found.stale
        is XnotesPdf.Inspection.Torn -> true
        else -> false
    }

    /**
- Bring the pages of the PDF at [uri] level with its note, when they are behind, before the
- file is handed to another app. True when they are level; false when the export was
- cancelled or failed. IO.
     */
    fun freshenPdf(uri: String, onProgress: (Float) -> Unit = {}, isCancelled: () -> Boolean = { false }): Boolean {
        if (!pagesBehind(uri)) return true
        val name = queryDisplayName(android.net.Uri.parse(uri)) ?: return false
        return com.xnotes.platform.PdfExports.exportNow(uri, name, onProgress, isCancelled)
    }

    /** Whether the stored file at [uri] is a PDF whose pages are behind its note. IO. */
    fun pdfNeedsExport(uri: String): Boolean = isPdfFile(uri) && pagesBehind(uri)

    /** Whether the PDF at [uri] holds a note of ours. IO. */
    private fun holdsNote(uri: String): Boolean =
        runCatching { withNoteInside(android.net.Uri.parse(uri)) { true } }.getOrNull() == true

    /**
- A note of the plain PDF at [uri]: its pages, on the new-note defaults, with nothing drawn yet.
- PDFium opens a path, not a provider's file, so the pages are read from a private copy, which
- becomes the note's [Document.pdfFile]. The user's file is only read.
     */
    private fun pagesOfPdf(uri: android.net.Uri, ask: Boolean = false): Document? {
        val staged = java.io.File.createTempFile("src", ".pdf", pdfDir)
        var kept = false
        try {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                java.io.FileOutputStream(staged).use { input.copyTo(it, 64 * 1024) }
            } ?: return null
            val source = com.xnotes.platform.PdfSource.open(staged)
            try {
                if (source.pageCount == 0) throw PdfUnreadable(source.openError)
                // A note of ours attached to a PDF that does not read as ours: another app wrote the file whole.
                if (ask && source.attachmentNames().any { com.xnotes.platform.PdfNote.isNote(it) }) {
                    kept = true
                    throw PdfChangedElsewhere(staged)
                }
                val doc = stampNewNoteDefaults(com.xnotes.platform.PdfImporter.import(source))
                kept = true
                return doc
            } finally {
                source.close()
            }
        } finally {
            if (!kept) staged.delete()
        }
    }

    /** A PDF another app has written to since xnotes last did; [staged] is the private copy made of it, when finding out took one. */
    private class PdfChangedElsewhere(val staged: java.io.File?) : Exception()

    /** A PDF that was changed in another app, waiting for the user to say which version to keep. */
    class PdfConflict internal constructor(val uri: String, val name: String?, internal val staged: java.io.File?)

    /** Set when an open met a PDF changed in another app; the activity asks, and answers through one of the three below. */
    var pdfConflict by mutableStateOf<PdfConflict?>(null)
        private set

    /** Cancel: back to the explorer, the file untouched. */
    fun leavePdfConflict() {
        pdfConflict?.staged?.delete()
        pdfConflict = null
    }

    /**
- Keep editing in xnotes: the note of ours inside the PDF opens, as holding changes the file
- does not have, so the next save writes the PDF whole and the other app's changes go with it.
     */
    suspend fun keepOurPdf() {
        val conflict = pdfConflict ?: return
        pdfConflict = null
        try {
            openFrom(conflict.uri, conflict.name, unsaved = true) { timing ->
                val staged = conflict.staged
                // Appended to: our file is whole underneath. Rewritten: the note is wherever that app put it, and PdfBox reads it out.
                if (staged == null) return@openFrom readStoredNote(conflict.uri, conflict.name, timing)
                val note = java.io.File.createTempFile("ours", ".xnote", saveTmpDir)
                try {
                    if (!com.xnotes.platform.PdfNote.extract(staged, note, exportMemory())) return@openFrom null
                    java.io.FileInputStream(note).use { codec.read(it, pdfDir, imageDir, timing) }
                } finally {
                    note.delete()
                }
            }
        } finally {
            conflict.staged?.delete()
        }
    }

    /**
- Keep the other app's changes: the PDF as it stands, without our note, becomes a plain PDF
- again and opens as one. The ink of ours it shows is part of its pages from here on.
     */
    suspend fun keepTheirPdf() {
        val conflict = pdfConflict ?: return
        pdfConflict = null
        opening = true
        val plain = try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    com.xnotes.platform.PdfExports.locked(conflict.uri) {
                        val current = conflict.staged ?: java.io.File.createTempFile("theirs", ".pdf", saveTmpDir).also { copy ->
                            appContext.contentResolver.openInputStream(android.net.Uri.parse(conflict.uri))!!.use { input ->
                                java.io.FileOutputStream(copy).use { input.copyTo(it, 64 * 1024) }
                            }
                        }
                        val stripped = java.io.File.createTempFile("plain", ".pdf", saveTmpDir)
                        try {
                            com.xnotes.platform.PdfNote.strip(current, stripped, exportMemory())
                            val name = conflict.name ?: queryDisplayName(android.net.Uri.parse(conflict.uri)).orEmpty()
                            com.xnotes.platform.PdfExports.replace(conflict.uri, name, stripped).also {
                                if (it) com.xnotes.platform.PdfExports.fresh(conflict.uri)
                            }
                        } finally {
                            stripped.delete()
                            current.delete()
                        }
                    }
                }.getOrDefault(false)
            }
        } finally {
            opening = false
        }
        if (plain) openAsync(conflict.uri, conflict.name) else message = appContext.getString(R.string.err_open_note)
    }

    /** A note being made of a PDF changed in another app, waiting for the user to say which version; [several] in a batch. */
    class PdfVersionQuestion internal constructor(val several: Boolean, internal val reply: kotlinx.coroutines.CompletableDeferred<PdfVersion?>)

    /** Set while Make a note or Convert to note waits on that answer; the activity asks, and answers through [answerPdfVersion]. */
    var pdfVersionQuestion by mutableStateOf<PdfVersionQuestion?>(null)
        private set

    /** The user's answer; null is Cancel, which makes no note. */
    fun answerPdfVersion(version: PdfVersion?) {
        pdfVersionQuestion?.reply?.complete(version)
    }

    /**
- The version notes are made from in one job. The user is asked the first time a PDF changed in
- another app is met ([PdfChangedElsewhere]), and the answer stands for the rest of the job.
     */
    private inner class VersionPick(private val several: Boolean) {
        private var picked: PdfVersion? = null

        /** Runs [work] with the pick. Null when it makes nothing, or the user cancels, which cancels the job. */
        suspend fun <T> make(work: (PdfVersion?) -> T?): T? = try {
            work(picked)
        } catch (e: PdfChangedElsewhere) {
            val reply = kotlinx.coroutines.CompletableDeferred<PdfVersion?>()
            pdfVersionQuestion = PdfVersionQuestion(several, reply)
            picked = try {
                reply.await()
            } finally {
                pdfVersionQuestion = null
            }
            if (picked == null) {
                importCancelled.set(true)
                null
            } else {
                work(picked)
            }
        }
    }

    /** PdfBox's working memory for reading a whole PDF: a few tens of MB, then temp files. */
    private fun exportMemory(): com.tom_roush.pdfbox.io.MemoryUsageSetting =
        com.tom_roush.pdfbox.io.MemoryUsageSetting.setupMixed(32L * 1024 * 1024).setTempDir(appContext.cacheDir)

    fun save(output: OutputStream, uri: String, name: String? = null) {
        try {
            synchronized(saveLock) { codec.write(state.document, output) }
            state.document.path = uri
            if (name != null) state.document.displayName = name
            state.document.dirty = false
            maybeBindAutosave(uri) // saving into the folder makes it autosave thereafter
            refreshContent()
            invalidateThumb(uri) // content changed; re-render its tile next time it's shown
        } catch (e: Throwable) {
            // Throwable, not Exception: an OutOfMemoryError mid-encode must surface a message, not crash.
            message = appContext.getString(R.string.err_save_note)
        }
    }

    /**
- Save the current document over its existing SAF file at [uri] via [writeNoteSafely], so a
- failed encode never truncates the note, then run [onDone] on the main thread with whether the
- bytes landed. A failure shows a message, and lets the caller fall back to a Save-As picker.
     *
- The write goes out on [autosaveScope] + IO like every other save here. Doing it inline was an
- ANR: an explicit save targets whatever the system picker handed over, and openOutputStream on
- a cloud provider is an untimed binder call into that provider's process.
     */
    fun saveToThen(uri: String, onDone: (Boolean) -> Unit) {
        noteDebounceJob?.cancel() // this write supersedes a pending debounce
        val doc = state.document
        val startNs = System.nanoTime()
        // Pointers, on the main thread: the writer gets its own page lists over the live items.
        val snapshot = doc.snapshot()
        state.lastSaveSnapshotMs = msSince(startNs)
        // Clean from here, not once the bytes land; see [startNoteWrite] for why.
        val wasDirty = doc.dirty
        doc.dirty = false
        dirty = false
        savingNote = true
        val pending = noteWriteJob // captured, so the join below is on the previous write, not itself
        noteWriteJob = autosaveScope.launch {
            pending?.join() // a write already going out finishes first rather than racing this one
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                writeNoteSafely(uri, snapshot)
            }
            savingNote = false
            if (ok) {
                // The note may have been switched while the bytes were going out; only the document
                // this save belongs to may have its path and autosave binding touched.
                if (state.document === doc) {
                    doc.path = uri
                    maybeBindAutosave(uri)
                    refreshContent()
                }
                invalidateThumb(uri)
            } else {
                if (wasDirty && state.document === doc) { doc.dirty = true; dirty = true }
                message = appContext.getString(R.string.err_save_note)
            }
            state.lastSaveTotalMs = msSince(startNs)
            onDone(ok)
        }
    }

    /** Whether the open note's file is a `.pdf`. */
    val openIsPdf: Boolean get() = DocumentKind.ofName(state.document.displayName.orEmpty()) == DocumentKind.PDF

    /** The open note's file, when it is a PDF, is off the screen: its export may run. */
    private fun releaseOpenPdf(afterMs: Long = 0L) {
        val uri = state.document.path ?: return
        if (openIsPdf) com.xnotes.platform.PdfExports.release(uri, afterMs)
    }

    /**
- The app has left the screen. A PDF open here may have its pages drawn again, after a moment:
- a system picker over the app looks the same as leaving it, and is gone again in seconds.
- Called from the activity's `onStop`, the last point at which Android lets the export's
- service start.
     */
    fun leftApp() {
        tabsOrNull?.foreground = false
        secondary?.leftApp()
        setAutoScroll(false)
        val uri = state.document.path ?: return
        if (!noteOpen || canvasOpen || !openIsPdf) return
        releaseOpenPdf(com.xnotes.platform.PdfExports.LEAVE_HOLD_MS)
        // The save the pause began may still be on its way to leaving the pages behind.
        val saving = state.document.dirty || noteWriteJob?.isActive == true
        if (saving || com.xnotes.platform.PdfExports.isWaiting(uri)) com.xnotes.platform.PdfExports.kick(expecting = true)
    }

    /** The app is back on screen, and with it the PDF open here: an export of it that is running is dropped. */
    fun returnedToApp() {
        tabsOrNull?.foreground = true
        secondary?.returnedToApp()
        val uri = state.document.path ?: return
        if (noteOpen && !canvasOpen && openIsPdf) com.xnotes.platform.PdfExports.hold(uri)
    }

    /** Set once, by the first save into a PDF: the activity then asks whether saving PDFs may show a notification. */
    var askPdfNotifications by mutableStateOf(false)
        private set

    /** The question [askPdfNotifications] stands for has been put, or needed no putting. */
    fun pdfNotificationsAsked() {
        askPdfNotifications = false
        if (!settings.pdfNotificationsAsked) settings = settings.copy(pdfNotificationsAsked = true)
    }

    /**
- Save as, for a note whose file is a PDF: the copy at [uri], named [name], is an xnotes PDF
- too, written whole, and the open note follows it there. [onDone] gets whether it landed.
     */
    fun savePdfAs(uri: String, name: String?, onDone: (Boolean) -> Unit = {}) {
        noteDebounceJob?.cancel()
        val doc = state.document
        val snapshot = doc.snapshot() // main thread: its own page lists over the live items
        val wasDirty = doc.dirty
        doc.dirty = false
        dirty = false
        savingNote = true
        val pending = noteWriteJob
        noteWriteJob = autosaveScope.launch {
            pending?.join()
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                synchronized(saveLock) {
                    com.xnotes.platform.PdfExports.locked(uri) { runCatching { writePdfWhole(uri, snapshot, name) }.getOrDefault(false) }
                }
            }
            savingNote = false
            if (ok) {
                if (state.document === doc) {
                    doc.path = uri
                    if (name != null) doc.displayName = name
                    maybeBindAutosave(uri)
                    refreshContent()
                }
            } else {
                if (wasDirty && state.document === doc) { doc.dirty = true; dirty = true }
                message = appContext.getString(R.string.err_save_note)
            }
            onDone(ok)
        }
    }

    // --- explorer thumbnails & document identity ---

    /**
- Canonical identity of a document — provider authority + document id — so the same file
- reached as a tree URI (the in-app explorer / a folder note) and as a plain document URI
- (the system "Open…" picker) maps to one key. Shared by the per-note view state ([viewKey])
- and the creation-time store. Falls back to the raw string for non-document URIs.
     */
    private fun documentKey(uri: String): String = com.xnotes.platform.PdfExports.keyOf(uri)

    /** The storage display name for a document/tree URI (no extension stripped), or null. */
    private fun queryDisplayName(uri: android.net.Uri): String? = runCatching {
        appContext.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (i >= 0) c.getString(i) else null
            } else null
        }
    }.getOrNull()

    /** The first page of a loaded document rendered to a [sidePx]×[sidePx] tile, cropped to the page
-  top (the square surface clips the overflow). Uses [itemsSnapshot] because the close-hook renders
-  the live document off-thread, which a main-thread edit can mutate underneath it. [filter] and
-  [rotation] are the note's own View settings resolved against the global defaults. */
    private fun renderDocThumbnailSquare(doc: Document, sidePx: Int, filter: com.xnotes.canvas.PdfPageFilter, rotation: Int = 0): android.graphics.Bitmap? {
        val page = doc.pages.firstOrNull() ?: return null
        val side = sidePx.coerceAtLeast(1)
        val cover = exportFootprint(doc, page)
        val turned = rotation == 90 || rotation == 270
        val shownW = if (turned) cover.h else cover.w
        val shownH = if (turned) cover.w else cover.h
        // An upright page shows its top across the whole tile.
        if (!turned && shownW <= shownH) return paintDocPage(doc, 0, side, side, side.toDouble() / cover.w, rotation, filter)
        // Otherwise the page as shown spans the tile's width: centred top to bottom when it's wider than tall.
        val whole = renderDocPage(doc, 0, (side * shownH / shownW).roundToInt().coerceAtLeast(1), filter, rotation) ?: return null
        val tile = com.xnotes.platform.AndroidRasterSurface.create(side, side)
        tile.fill(page.resolvedPageColor(doc, state.pageColorOverride) ?: state.palette.paper)
        android.graphics.Canvas(tile.bitmap).drawBitmap(whole, 0f, if (shownW > shownH) (side - whole.height) / 2f else 0f, null)
        whole.recycle()
        return tile.bitmap
    }

    /** Page [index] whole, [heightPx] tall once turned by [rotation], at the page's own shape. */
    private fun renderDocPage(doc: Document, index: Int, heightPx: Int, filter: com.xnotes.canvas.PdfPageFilter, rotation: Int = 0): android.graphics.Bitmap? {
        val page = doc.pages.getOrNull(index) ?: return null
        val cover = exportFootprint(doc, page)
        val turned = rotation == 90 || rotation == 270
        val scale = heightPx.coerceAtLeast(1) / (if (turned) cover.w else cover.h)
        val w = (cover.w * scale).roundToInt().coerceAtLeast(1)
        val h = (cover.h * scale).roundToInt().coerceAtLeast(1)
        return paintDocPage(doc, index, w, h, scale, rotation, filter)
    }

    /** Page [index] painted from its top-left corner at [scale] onto a [w]×[h] surface, then turned by [rotation]. */
    private fun paintDocPage(
        doc: Document, index: Int, w: Int, h: Int, scale: Double, rotation: Int, filter: com.xnotes.canvas.PdfPageFilter,
    ): android.graphics.Bitmap? {
        val page = doc.pages.getOrNull(index) ?: return null
        val cover = exportFootprint(doc, page)
        val surface = com.xnotes.platform.AndroidRasterSurface.create(w, h)
        // Resolve the paper colour against this note's own document/page style (not the open note's).
        val paper = page.resolvedPageColor(doc, state.pageColorOverride) ?: state.palette.paper
        surface.fill(paper)
        val r = surface.renderer()
        r.scale(scale, scale)
        r.translate(-cover.left, -cover.top)
        paintPaperStrips(r, page.paperStrips(doc, paper))
        // A pixel per 300 px of tile, so the ruling survives the disk cache's half-size decode.
        TemplateLibrary.paint(r, doc, page, cover, cover, maxOf(1.0, maxOf(w, h) / 300.0) / scale)
        doc.pdfFile?.let { file ->
            runCatching {
                com.xnotes.platform.PdfSource.create(file)?.let { src ->
                    page.pdfKey?.let { pi ->
                        // The page as it was, before any room: drawn in bands through the room inserted since.
                        val sw = page.sourceWidth
                        val sh = page.sourceHeight
                        val pw = (sw * scale).toInt().coerceAtLeast(1)
                        val ph = (sh * scale).toInt().coerceAtLeast(1)
                        com.xnotes.platform.PdfSource.withPriority(com.xnotes.platform.PdfPriority.THUMBNAIL) {
                            src.renderPage(pi, pw, ph, filter, page.markups)
                        }?.let { bg ->
                            com.xnotes.core.model.Rooms.drawBanded(r, bg, Rect(0.0, 0.0, sw, sh), page.rooms, sw, sh)
                            bg.recycle()
                        }
                    }
                    src.close()
                }
            }
        }
        if (page.pdfPage == null) MarkupPainter.paint(r, page.markups, doc.dpi / 72.0)
        // A closed note's flow is laid out locally (the published snapshot serves the open note only),
        // and only as far as this page, so a tile never sets the formulas further on.
        PageLayers.paint(itemsSnapshot(page), {
            if (!doc.flow.isEmpty) {
                val frame = themedFlowLayout(doc.flow)
                    .layout(doc.flow, doc.pages.map { PageBox(it.sourceWidth, it.sourceHeight) }, doc.dpi, throughPage = index, firstPage = flowStart(doc))
                FlowPainter.paintPage(r, frame, index, Rect(0.0, 0.0, page.width, page.height))
            }
        }) { it.paint(r) }
        val bmp = surface.bitmap
        if (rotation == 0) return bmp
        val m = android.graphics.Matrix().apply { postRotate(rotation.toFloat()) }
        return android.graphics.Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    }

    /**
- The square tile for an infinite canvas: its content framed with a little margin, drawn with
- the ordinary CPU renderer rather than through GL. The items are the same [CanvasItem]s the
- paged note holds, so they paint themselves, and doing it here keeps thumbnails off the render
- thread entirely, with no readback and nothing that needs a live EGL context.
     */
    private fun renderCanvasThumbnailSquare(
        doc: com.xnotes.core.infinite.InfiniteDocument,
        sidePx: Int,
    ): android.graphics.Bitmap? = renderCanvasThumbnail(doc, sidePx, sidePx)

    /** A canvas's content framed with a little margin in a [wPx]×[hPx] tile. */
    private fun renderCanvasThumbnail(
        doc: com.xnotes.core.infinite.InfiniteDocument,
        wPx: Int,
        hPx: Int,
    ): android.graphics.Bitmap? {
        val w = wPx.coerceAtLeast(1)
        val h = hPx.coerceAtLeast(1)
        val surface = com.xnotes.platform.AndroidRasterSurface.create(w, h)
        surface.fill(doc.background.paperColor ?: state.palette.paper)
        val bounds = doc.contentBounds()
        if (bounds != null && bounds.w > 0.0 && bounds.h > 0.0) {
            val r = surface.renderer()
            val margin = minOf(w, h) * 0.06
            val scale = minOf((w - 2 * margin) / bounds.w, (h - 2 * margin) / bounds.h).coerceAtMost(1.0)
            // Centre the content in the tile, whichever way round it is.
            r.translate(
                margin + (w - 2 * margin - bounds.w * scale) / 2.0,
                margin + (h - 2 * margin - bounds.h * scale) / 2.0,
            )
            r.scale(scale, scale)
            r.translate(-bounds.left, -bounds.top)
            for (item in doc.items.toList()) item.paint(r)
        }
        return surface.bitmap
    }

    /** The square thumbnail for the canvas at [uri]; null when it is not a readable canvas. */
    suspend fun canvasTileThumbnail(uri: String): ImageBitmap? {
        val generation = thumbnailGeneration
        synchronized(noteThumbs) { noteThumbs.get(uri)?.let { return it } }
        return withContext(thumbDispatcher) {
            delay(150)
            if (!isActive || !isCurrentThumbnail(generation)) return@withContext null
            synchronized(noteThumbs) { noteThumbs.get(uri)?.let { return@withContext it } }
            val bmp = thumbCache.load(uri, generation) ?: run {
                val doc = runCatching {
                    appContext.contentResolver.openInputStream(android.net.Uri.parse(uri))?.use {
                        canvasCodec.read(it, imageDir)
                    }
                }.getOrNull() ?: return@withContext null
                doc.created?.let { createdStore.put(documentKey(uri), it) }
                try {
                    renderCanvasThumbnailSquare(doc, tilePx)?.also { thumbCache.store(uri, it, generation) }
                        ?: return@withContext null
                } finally {
                    deleteCanvasImageTemps(doc)
                }
            }
            publishThumbnail(uri, bmp, generation)
        }
    }

    private fun isCurrentThumbnail(generation: Long): Boolean =
        generation == thumbnailGeneration && thumbCache.isCurrent(generation)

    private fun publishThumbnail(key: String, bitmap: android.graphics.Bitmap, generation: Long): ImageBitmap? =
        synchronized(noteThumbs) {
            if (!isCurrentThumbnail(generation)) {
                bitmap.recycle()
                null
            } else {
                bitmap.asImageBitmap().also { noteThumbs.put(key, it) }
            }
        }

    /** The square tile for the document at [uri], whichever kind it is; [modified] is its file's, as listed. */
    suspend fun tileThumbnail(uri: String, name: String, modified: Long): ImageBitmap? =
        if (com.xnotes.core.util.DocumentKind.ofName(name) == com.xnotes.core.util.DocumentKind.CANVAS) {
            canvasTileThumbnail(uri)
        } else {
            noteTileThumbnail(uri, name, modified)
        }

    /**
- What the tile of the file at [uri] is cached under. A PDF's carries the modified time of the
- file it was drawn from: other apps write PDFs, and a tile must not outlive the pages it shows.
     */
    private fun thumbKey(uri: String, name: String?, modified: Long): String =
        if (DocumentKind.ofName(name.orEmpty()) == DocumentKind.PDF) "$uri@$modified" else uri

    /** The square side (px) explorer tiles render at — fixed so rotation/column changes don't re-render. */
    private val tilePx = 600

    /** The height (px) whole-page thumbnails render at. */
    private val pageThumbPx = 600

    /** An already-loaded tile for [uri] at its current content, to seed the grid instantly. */
    fun cachedNoteTile(uri: String, name: String, modified: Long): ImageBitmap? =
        synchronized(noteThumbs) { noteThumbs.get(thumbKey(uri, name, modified)) }

    /**
- The square thumbnail for the note at [uri], for the explorer grid. Returns a cached hit
- (memory, then disk) as-is; otherwise renders off the main thread on the single low-priority
- [thumbDispatcher] (one note at a time) so a folder of many notes fills in gradually without
- stalling the UI. The cache is authoritative — a cached tile is shown unconditionally; a content
- change drops it ([invalidateThumb]) so it re-renders, and closing a note regenerates it.
     */
    private suspend fun noteTileThumbnail(uri: String, name: String, modified: Long): ImageBitmap? {
        val generation = thumbnailGeneration
        val key = thumbKey(uri, name, modified)
        synchronized(noteThumbs) { noteThumbs.get(key)?.let { return it } }
        return withContext(thumbDispatcher) {
            delay(150) // let a quick scroll-past cancel this before any heavy work begins
            if (!isActive || !isCurrentThumbnail(generation)) return@withContext null
            synchronized(noteThumbs) { noteThumbs.get(key)?.let { return@withContext it } }
            val bmp = thumbCache.load(key, generation) ?: run {
                val doc = runCatching { readStoredNote(uri, name) }.getOrNull() ?: return@withContext null
                doc.created?.let { createdStore.put(documentKey(uri), it) }
                if (key != uri) countPages(uri, doc, modified)
                try {
                    val vs = viewSettingsFor(uri)
                    renderDocThumbnailSquare(doc, tilePx, pdfPageFilterFor(vs), vs.rotation)?.also { thumbCache.store(key, it, generation) } ?: return@withContext null
                } finally {
                    doc.pdfFile?.delete() // transient doc loaded just for a thumbnail; drop its extracts
                    deleteImageTemps(doc)
                }
            }
            publishThumbnail(key, bmp, generation)
        }
    }

    /**
- An export draws the same first page the tile already shows, under a new modified time: the
- cached tile is carried over to it, where drawing it again would mean reading the whole note.
     */
    private fun carryTile(uri: String, name: String, before: Long, after: Long) {
        if (before < 0L || after < 0L || before == after) return
        val generation = thumbnailGeneration
        val old = thumbKey(uri, name, before)
        val new = thumbKey(uri, name, after)
        if (old == new) return
        for ((from, to) in listOf(old to new, pageThumbKey(old) to pageThumbKey(new))) {
            val bmp = runCatching { thumbCache.load(from, generation) }.getOrNull() ?: continue
            thumbCache.store(to, bmp, generation)
            publishThumbnail(to, bmp, generation)
        }
    }

    /** A converted file shows the first page it showed before: its cached tile goes with it to the new file. */
    private fun carryTileAcross(oldUri: String, oldName: String, oldModified: Long, newUri: String, newName: String) {
        val generation = thumbnailGeneration
        val newModified = stampOf(newUri)?.modified ?: return
        val old = thumbKey(oldUri, oldName, oldModified)
        val new = thumbKey(newUri, newName, newModified)
        for ((from, to) in listOf(old to new, pageThumbKey(old) to pageThumbKey(new))) {
            val bmp = runCatching { thumbCache.load(from, generation) }.getOrNull() ?: continue
            thumbCache.store(to, bmp, generation)
            publishThumbnail(to, bmp, generation)
        }
    }

    /** The key a document's whole-page thumbnail is cached under, beside its square tile's, [tile]. */
    private fun pageThumbKey(tile: String): String = "$tile#page"

    /** An already-rendered whole-page thumbnail for [uri], to seed a tile instantly. */
    fun cachedPageThumb(uri: String, name: String, modified: Long): ImageBitmap? =
        synchronized(noteThumbs) { noteThumbs.get(pageThumbKey(thumbKey(uri, name, modified))) }

    /**
- The first page whole, for Gallery and the "Whole page" tiles: [pageThumbPx] tall at the page's own shape,
- or for a canvas its content in a landscape frame of the same size. Cached like the square tiles, and dropped
- with them when the document changes.
     */
    suspend fun pageThumbnail(uri: String, name: String, modified: Long): ImageBitmap? {
        val generation = thumbnailGeneration
        val key = pageThumbKey(thumbKey(uri, name, modified))
        synchronized(noteThumbs) { noteThumbs.get(key)?.let { return it } }
        return withContext(thumbDispatcher) {
            delay(150)
            if (!isActive || !isCurrentThumbnail(generation)) return@withContext null
            synchronized(noteThumbs) { noteThumbs.get(key)?.let { return@withContext it } }
            val bmp = thumbCache.load(key, generation) ?: run {
                val u = android.net.Uri.parse(uri)
                val rendered = if (DocumentKind.ofName(name) == DocumentKind.CANVAS) {
                    val doc = runCatching { appContext.contentResolver.openInputStream(u)?.use { canvasCodec.read(it, imageDir) } }.getOrNull()
                        ?: return@withContext null
                    try {
                        renderCanvasThumbnail(doc, (pageThumbPx * 1.414).roundToInt(), pageThumbPx)
                    } finally {
                        deleteCanvasImageTemps(doc)
                    }
                } else {
                    val doc = runCatching { readStoredNote(uri, name) }.getOrNull() ?: return@withContext null
                    try {
                        val vs = viewSettingsFor(uri)
                        renderDocPage(doc, 0, pageThumbPx, pdfPageFilterFor(vs), vs.rotation)
                    } finally {
                        doc.pdfFile?.delete()
                        deleteImageTemps(doc)
                    }
                } ?: return@withContext null
                rendered.also { thumbCache.store(key, it, generation) }
            }
            publishThumbnail(key, bmp, generation)
        }
    }

    /** The first [max] pages of the note at [uri], each [heightPx] tall, for a preview's page strip; empty for a canvas. */
    suspend fun pageStrip(uri: String, name: String, max: Int, heightPx: Int): List<ImageBitmap> {
        val generation = thumbnailGeneration
        if (DocumentKind.ofName(name) == DocumentKind.CANVAS) return emptyList()
        return withContext(thumbDispatcher) {
            val doc = runCatching { readStoredNote(uri, name) }.getOrNull() ?: return@withContext emptyList()
            try {
                val vs = viewSettingsFor(uri)
                val filter = pdfPageFilterFor(vs)
                (0 until minOf(max, doc.pages.size)).mapNotNull { i ->
                    if (!isActive || !isCurrentThumbnail(generation)) return@withContext emptyList()
                    runCatching { renderDocPage(doc, i, heightPx, filter, vs.rotation) }.getOrNull()?.asImageBitmap()
                }.takeIf { isActive && isCurrentThumbnail(generation) } ?: emptyList()
            } finally {
                doc.pdfFile?.delete()
                deleteImageTemps(doc)
            }
        }
    }

    /** Delete the temp image files backing a transient document (thumbnail/export/cancelled open), so
-  they don't pile up in [imageDir] until the next launch purge. Never called on the open note. */
    private fun deleteImageTemps(doc: Document) {
        for (page in doc.pages) for (item in page.items) {
            if (item is ImageItem) runCatching { item.image.file.delete() }
            if (item is com.xnotes.core.model.AudioItem) runCatching { item.audio.file.delete() }
        }
        for (file in doc.templatePackages.values) runCatching { file.delete() }
    }

    /** [deleteImageTemps] for a canvas, whose items are one flat list rather than per page. */
    private fun deleteCanvasImageTemps(doc: com.xnotes.core.infinite.InfiniteDocument) {
        for (item in doc.items) {
            if (item is ImageItem) runCatching { item.image.file.delete() }
            if (item is com.xnotes.core.model.AudioItem) runCatching { item.audio.file.delete() }
        }
    }

    /** Drop a note's cached tile (memory + disk) so it re-renders with fresh content next time it's shown. */
    private fun invalidateThumb(uri: String) {
        synchronized(noteThumbs) { noteThumbs.remove(uri); noteThumbs.remove(pageThumbKey(uri)) }
        thumbCache.remove(uri)
        thumbCache.remove(pageThumbKey(uri))
    }

    /**
- Render the just-closed note's tile from the in-memory document and cache it (memory + disk), so
- the grid shows it instantly and current. Runs on the low-priority [thumbDispatcher]; identity-
- guarded so that if the user has already opened another note (state.document changed) it bails
- rather than caching the wrong pixels. Called from [goHome] — never during editing.
     */
    private suspend fun regenerateClosedNoteThumb(uri: String) {
        val generation = thumbnailGeneration
        val doc = state.document
        // A PDF's tile is asked for by the file's modified time, which the save just made has set.
        val key = thumbKey(uri, doc.displayName, knownStamps[uri]?.modified ?: -1L)
        // The closing note's own filter + rotation, captured before any swap.
        val filter = pdfPageFilter()
        val rotation = viewSettings.rotation
        withContext(thumbDispatcher) {
            if (state.document !== doc) return@withContext // a new note was opened; don't cache stale pixels
            val bmp = runCatching { renderDocThumbnailSquare(doc, tilePx, filter, rotation) }.getOrNull() ?: return@withContext
            thumbCache.store(key, bmp, generation)
            // The whole-page tile is drawn again the next time it's shown.
            synchronized(noteThumbs) { noteThumbs.remove(pageThumbKey(key)) }
            thumbCache.remove(pageThumbKey(key))
            publishThumbnail(key, bmp, generation)
        }
    }

    /** Whether the next launch should open the home screen (true) or the last-open note (false). */
    val startOnHome: Boolean get() = settings.startOnHome

    /** Record whether the home screen is the current surface, so relaunch returns to it. */
    fun setStartOnHome(home: Boolean) {
        if (settings.startOnHome != home) {
            settings = settings.copy(startOnHome = home)
            settingsRepo.save(settings)
        }
    }

    // --- in-app file explorer (a user-granted SAF tree) ---

    fun updateBrowseRoot(treeUri: String) {
        colorNames = emptyMap()
        browseRoot = treeUri
        settings = settings.copy(browseRoot = treeUri)
        settingsRepo.save(settings)
        browseCache.clear()
        rootNameCache.clear()
        reloadTemplateLibrary()
    }

    /** Browse the app's own private storage instead of a granted folder; no SAF grant needed. */
    fun useInternalStorage() {
        updateBrowseRoot(com.xnotes.platform.AppStorageDocumentsProvider.treeUri(appContext).toString())
    }

    /** The pins under the current explorer root; the rest wait for their folder to be the root again. */
    val sidebarPins: List<com.xnotes.settings.PinnedFolder>
        get() = browseRoot?.let { root -> pinnedFolders.filter { isUnderTree(it.uri, root) } }.orEmpty()

    fun isPinned(uri: String): Boolean {
        val key = documentKey(uri)
        return pinnedFolders.any { documentKey(it.uri) == key }
    }

    fun pinFolder(uri: String, name: String) {
        if (!isPinned(uri)) savePins(pinnedFolders + com.xnotes.settings.PinnedFolder(uri, name))
    }

    fun unpinFolder(uri: String) {
        val key = documentKey(uri)
        savePins(pinnedFolders.filterNot { documentKey(it.uri) == key })
    }

    private fun savePins(pins: List<com.xnotes.settings.PinnedFolder>) {
        if (pins == pinnedFolders) return
        pinnedFolders = pins
        settings = settings.copy(pinnedFolders = pins)
        settingsRepo.save(settings)
    }

    /** The explorer's (doc id, name) stack from [treeUri]'s root down to [folderUri], or null when it can't be reached. IO. */
    fun folderChain(treeUri: String, folderUri: String): List<Pair<String, String>>? {
        val tree = android.net.Uri.parse(treeUri)
        val rootId = browseRootDocId(treeUri)
        val path = runCatching {
            android.provider.DocumentsContract.findDocumentPath(appContext.contentResolver, android.net.Uri.parse(folderUri))?.path
        }.getOrNull()
        // A provider that can't walk the path still lets us jump straight in, one level under the root.
        val ids = path?.indexOf(rootId)?.takeIf { it >= 0 }?.let { path.drop(it + 1) } ?: listOf(browseDocId(folderUri))
        return ids.map { id ->
            val name = queryDisplayName(android.provider.DocumentsContract.buildDocumentUriUsingTree(tree, id)) ?: return null
            id to name
        }
    }

    /** On wide screens, whether the home sidebar is collapsed to its icon rail. */
    var backstageRail by mutableStateOf(settings.backstageRail)
        private set

    fun showRail(rail: Boolean) {
        if (settings.backstageRail == rail) return
        backstageRail = rail
        settings = settings.copy(backstageRail = rail)
        // Written after the fold settles: serializing every setting on the tap stalled the fold's first frame.
        saveSettingsSoon()
    }

    private var settingsSaveJob: kotlinx.coroutines.Job? = null

    /** Persist [settings] a moment after the tap that changed them; changes in between share the one write. */
    private fun saveSettingsSoon() {
        settingsSaveJob?.cancel()
        settingsSaveJob = autosaveScope.launch { delay(SETTINGS_SAVE_DELAY_MS); settingsRepo.save(settings) }
    }

    /** Notes and canvases opened on this device, newest first. */
    val recentDocs: List<com.xnotes.settings.RecentDoc>
        get() = sharedRecents.value ?: settings.recentDocs.also { sharedRecents.value = it }

    private fun setRecents(list: List<com.xnotes.settings.RecentDoc>) {
        if (list == recentDocs) return
        sharedRecents.value = list
        settings = settings.copy(recentDocs = list)
        saveSettingsSoon()
    }

    /** Put [uri] at the front of Recent. Main thread. */
    private fun rememberOpened(uri: String, name: String?) {
        val key = documentKey(uri)
        val entry = com.xnotes.settings.RecentDoc(uri, name ?: uri.substringAfterLast('/'), System.currentTimeMillis())
        setRecents((listOf(entry) + recentDocs.filterNot { documentKey(it.uri) == key }).take(RECENT_MAX))
    }

    /** Forget everything in Recent. */
    fun clearRecents() = setRecents(emptyList())

    /** Drop from Recent everything at or under [docUri], a deleted or trashed document. */
    private fun dropRecentsWithin(docUri: String) {
        val key = documentKey(docUri)
        autosaveScope.launch { setRecents(recentDocs.filterNot { com.xnotes.core.util.DocKeys.within(documentKey(it.uri), key) }) }
    }

    /**
- What Recent shows under [treeUri]: each document as it is now, when it was opened and the folder it's in.
- A document that has gone is dropped from Recent. One query per document; IO.
     */
    fun recentEntries(treeUri: String): List<RecentEntry> {
        val tree = android.net.Uri.parse(treeUri)
        val colors = HashMap<String, Map<String, Rgba>>()
        val folders = HashMap<String, String?>()
        val gone = ArrayList<String>()
        val out = recentDocs.filter { isUnderTree(it.uri, treeUri) }.mapNotNull { r ->
            val docId = runCatching { android.provider.DocumentsContract.getDocumentId(android.net.Uri.parse(r.uri)) }.getOrNull() ?: return@mapNotNull null
            val uri = android.provider.DocumentsContract.buildDocumentUriUsingTree(tree, docId)
            val stamp = stampOf(uri.toString()) ?: run { gone.add(r.uri); return@mapNotNull null }
            val name = queryDisplayName(uri) ?: r.name
            val parent = parentDocIdOf(uri.toString())
            val color = parent?.let { p ->
                colors.getOrPut(p) { findChildDocId(tree, p, SIDECAR_DIR, dir = true)?.let { readSidecarColors(tree, it) }.orEmpty() }[name]
            }
            val where = parent?.let { p -> folders.getOrPut(p) { queryDisplayName(android.provider.DocumentsContract.buildDocumentUriUsingTree(tree, p)) } }
            val entry = BrowseEntry(
                name, uri.toString(), false, stamp.size.coerceAtLeast(0), stamp.modified.coerceAtLeast(0),
                createdStore.get(documentKey(uri.toString())) ?: 0, parent.orEmpty(), color,
            )
            RecentEntry(entry, r.opened, where)
        }
        if (gone.isNotEmpty()) autosaveScope.launch { setRecents(recentDocs.filterNot { it.uri in gone }) }
        return out.distinctBy { it.entry.documentUri }
    }

    /** The folder the explorer last showed, for Home to open on again. */
    val lastFolder: String? get() = settings.lastFolder

    fun setLastFolder(uri: String?) {
        if (settings.lastFolder == uri) return
        settings = settings.copy(lastFolder = uri)
        saveSettingsSoon()
    }

    /** The key a folder's own view is kept under: the same identity [documentKey] gives its document uri. */
    fun folderKey(treeUri: String, docId: String): String = "${android.net.Uri.parse(treeUri).authority}|$docId"

    /** The view folder [key] shows in. */
    fun viewFor(key: String?): ExplorerView =
        if (settings.prefs.perFolderViews && key != null) folderViews[key] ?: explorerView else explorerView

    /** Changes folder [key]'s view, or every folder's while views are shared; a null [view] resets it. */
    fun setView(key: String?, view: ExplorerView?) {
        if (settings.prefs.perFolderViews && key != null) {
            folderViews = if (view == null) folderViews - key else folderViews + (key to view)
            settings = settings.copy(folderViews = folderViews)
        } else {
            explorerView = view ?: ExplorerView()
            settings = settings.copy(explorerView = explorerView)
        }
        saveSettingsSoon()
    }

    /** Sets the layout every folder without a view of its own opens in (Preferences' default layout). */
    fun setDefaultLayout(layout: com.xnotes.settings.ExplorerLayout) {
        explorerView = explorerView.copy(layout = layout)
        settings = settings.copy(explorerView = explorerView)
        saveSettingsSoon()
    }

    /** Forget the granted folder: release its SAF permission and clear the root. */
    fun clearBrowseRoot() {
        browseRoot?.let { old ->
            runCatching {
                appContext.contentResolver.releasePersistableUriPermission(
                    android.net.Uri.parse(old),
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
        }
        browseRoot?.let { old -> savePins(pinnedFolders.filterNot { isUnderTree(it.uri, old) }) }
        colorNames = emptyMap()
        browseRoot = null
        settings = settings.copy(browseRoot = null)
        settingsRepo.save(settings)
        browseCache.clear()
        rootNameCache.clear()
        viewStates.clear() // forget every remembered per-note view for the released folder
        createdStore.clear() // and every tracked creation time — the keys only meant anything for that folder
        docMeta.clear()
        synchronized(noteThumbs) { noteThumbs.evictAll() }
        thumbCache.prune(emptySet()) // every cached tile belonged to the released folder
    }

    /** The granted root folder's display name (e.g. "Documents"), or null. */
    fun browseRootName(treeUri: String): String? {
        val tree = android.net.Uri.parse(treeUri)
        val root = android.provider.DocumentsContract.buildDocumentUriUsingTree(
            tree, android.provider.DocumentsContract.getTreeDocumentId(tree),
        )
        return queryDisplayName(root)?.also { rootNameCache[treeUri] = it }
    }

    /** Cached root-folder name, to seed the breadcrumb instantly before the refresh. */
    fun cachedRootName(treeUri: String): String? = rootNameCache[treeUri]

    /** Creates a subfolder [name] under [parentDocId] in tree [treeUri]; IO, call off-thread. */
    fun createFolder(treeUri: String, parentDocId: String, name: String): Boolean = runCatching {
        val parent = android.provider.DocumentsContract.buildDocumentUriUsingTree(android.net.Uri.parse(treeUri), parentDocId)
        android.provider.DocumentsContract.createDocument(
            appContext.contentResolver, parent, android.provider.DocumentsContract.Document.MIME_TYPE_DIR, name,
        ) != null
    }.getOrDefault(false)

    /**
- The stem a new note gets from the filename template, expanded against the current moment.
- A template carrying `#` advances its number past every name in [takenLower] (lowercased,
- with extension); one that doesn't is returned as-is, for the caller to de-duplicate.
     */
    fun newNoteStem(takenLower: Set<String>): String {
        val template = settings.prefs.newNoteNameTemplate
        val c = java.util.Calendar.getInstance()
        val stem = NameTemplate.expand(
            template,
            c.get(java.util.Calendar.YEAR),
            c.get(java.util.Calendar.MONTH) + 1,
            c.get(java.util.Calendar.DAY_OF_MONTH),
            c.get(java.util.Calendar.HOUR_OF_DAY),
            c.get(java.util.Calendar.MINUTE),
            c.get(java.util.Calendar.SECOND),
        )
        if (!NameTemplate.hasSequence(template)) return stem
        var n = 1
        while (DocumentKind.entries.any { "${NameTemplate.withSequence(stem, n).lowercase()}${it.suffix}" in takenLower }) n++
        return NameTemplate.withSequence(stem, n)
    }

    /** Resolves a document file name: blank -> the filename template; else ensures the extension
-  for [kind] and avoids conflicts with a "_N" suffix. */
    private fun uniqueDocumentName(
        treeUri: String,
        parentDocId: String,
        raw: String,
        kind: com.xnotes.core.util.DocumentKind,
    ): String {
        val ext = kind.suffix
        val taken = browseChildren(treeUri, parentDocId).map { it.name.lowercase() }.toSet()
        val base = com.xnotes.core.util.DocumentKind.stripSuffix(raw.trim()).trim()
        if (base.isEmpty()) {
            val stem = newNoteStem(taken)
            if ("${stem.lowercase()}$ext" !in taken) return "$stem$ext"
            var n = 1
            while ("${stem.lowercase()}_$n$ext" in taken) n++
            return "${stem}_$n$ext"
        }
        if ("${base.lowercase()}$ext" !in taken) return "$base$ext"
        var n = 1
        while ("${base.lowercase()}_$n$ext" in taken) n++
        return "${base}_$n$ext"
    }

    /** Creates a new `.xnote` named [name] under [parentDocId], written by [write]; returns its URI, or null.
-  If [write] throws (an IO error, or a cancelled import), the half-written file is deleted so a failed
-  import never leaves an empty/partial note behind. */
    private fun createNoteFile(
        treeUri: String,
        parentDocId: String,
        name: String,
        mime: String = "application/octet-stream",
        write: (OutputStream) -> Unit,
    ): String? {
        val parent = android.provider.DocumentsContract.buildDocumentUriUsingTree(android.net.Uri.parse(treeUri), parentDocId)
        val uri = runCatching {
            android.provider.DocumentsContract.createDocument(appContext.contentResolver, parent, mime, name)
        }.getOrNull() ?: return null
        return runCatching {
            appContext.contentResolver.openOutputStream(uri, "wt")?.use { write(it) }
            uri.toString()
        }.getOrElse {
            runCatching { android.provider.DocumentsContract.deleteDocument(appContext.contentResolver, uri) }
            null
        }
    }

    /** Creates a blank `.xcanvas` under [parentDocId]; returns its URI, or null. IO — call off-thread. */
    fun createBlankCanvasFile(treeUri: String, parentDocId: String, rawName: String): String? {
        val name = uniqueDocumentName(treeUri, parentDocId, rawName, com.xnotes.core.util.DocumentKind.CANVAS)
        return createNoteFile(treeUri, parentDocId, name) {
            val doc = com.xnotes.core.infinite.InfiniteDocument(created = System.currentTimeMillis())
            settings.newCanvasBackground?.let { bg -> doc.background = bg }
            canvasCodec.write(doc, it)
        }
    }

    /** Creates a blank `.xnote` under [parentDocId]; returns its URI, or null. IO — call off-thread. */
    fun createBlankNoteFile(treeUri: String, parentDocId: String, rawName: String): String? {
        val name = uniqueDocumentName(treeUri, parentDocId, rawName, com.xnotes.core.util.DocumentKind.NOTE)
        val blank = blankDocument().also { stampNewNoteDefaults(it) }
        return createNoteFile(treeUri, parentDocId, name) { codec.write(blank, it) }
    }

    /** What the New note screen chose: the page size in mm, every page's style, and the cover's when there is one. */
    class NewNoteSetup(val widthMm: Double, val heightMm: Double, val style: PageStyle, val cover: PageStyle?)

    /** Creates a `.xnote` under [parentDocId] as [setup] describes, a cover first when it has one; returns its URI, or null. IO. */
    fun createNoteFile(treeUri: String, parentDocId: String, rawName: String, setup: NewNoteSetup): String? {
        val name = uniqueDocumentName(treeUri, parentDocId, rawName, com.xnotes.core.util.DocumentKind.NOTE)
        val dpi = PageSize.DEFAULT_DPI
        val w = PageSize.mmToPx(setup.widthMm, dpi)
        val h = PageSize.mmToPx(setup.heightMm, dpi)
        val doc = Document.blankPixels(Document.DEFAULT_NEW_PAGES, w, h, dpi).also { it.created = System.currentTimeMillis() }
        doc.style = setup.style
        TemplateLibrary.embed(doc, setup.style.template, imageDir)
        (settings.newNoteFlow ?: factoryFlow).applyTo(doc.flow)
        setup.cover?.let { style ->
            // The cover's design runs to the paper's edge, whatever margins the pages get later.
            val cover = Page(w, h, style = style, margins = PageMargins(0.0, 0.0, 0.0, 0.0)).also { it.cover = true }
            TemplateLibrary.embed(doc, style.template, imageDir)
            doc.pages.add(0, cover)
        }
        return createNoteFile(treeUri, parentDocId, name) { codec.write(doc, it) }
    }

    /** Imports the PDF at [pdfFile] into a new `.xnote` under [parentDocId] (named after [rawName]);
-  returns its URI, or null. The PDF is streamed straight into the bundle, never held in RAM.
-  [version] is as for [noteToMake], which throws for the user to be asked. IO. */
    fun createPdfNoteFile(treeUri: String, parentDocId: String, rawName: String, pdfFile: java.io.File, version: PdfVersion? = null): String? {
        val source = com.xnotes.platform.PdfSource.open(pdfFile)
        lastImportError = source.openError
        if (source.pageCount == 0) {
            source.close()
            return null
        }
        // An xnotes PDF made into a note is the note inside it, ink still editable, not its pages with the ink baked in.
        if (source.attachmentNames().any { com.xnotes.platform.PdfNote.isNote(it) }) {
            source.close()
            noteToMake(pdfFile, version)?.let { note ->
                try {
                    val name = uniqueDocumentName(treeUri, parentDocId, rawName, com.xnotes.core.util.DocumentKind.NOTE)
                    return createNoteFile(treeUri, parentDocId, name) { out -> java.io.FileInputStream(note).use { it.copyTo(out, copyBuffer) } }
                } finally {
                    note.delete()
                }
            }
            // The pages are taken instead, without the note riding along inside them.
            val plain = java.io.File.createTempFile("plain", ".pdf", pdfDir)
            try {
                com.xnotes.platform.PdfNote.strip(pdfFile, plain, exportMemory())
                return createPdfNoteFile(treeUri, parentDocId, rawName, plain)
            } catch (e: Exception) {
                return null
            } finally {
                plain.delete()
            }
        }
        val doc = com.xnotes.platform.PdfImporter.import(source, state.document.dpi) // doc.pdfFile = pdfFile
        stampNewNoteDefaults(doc)
        doc.created = System.currentTimeMillis()
        val name = uniqueDocumentName(treeUri, parentDocId, rawName, com.xnotes.core.util.DocumentKind.NOTE)
        val uri = createNoteFile(treeUri, parentDocId, name) { codec.write(doc, it) { importCancelled.get() } }
        source.close()
        return uri
    }

    /**
- The note to make of the PDF in [pdf], which lists a note of ours: the one it carries, as
- [noteCarriedBy] gives it, or null when the note is to be made of its pages. That is when it
- carries none that reads, and when another app has changed it and [version] says theirs.
- Changed, with no [version] yet, it throws [PdfChangedElsewhere] for the user to be asked.
     */
    private fun noteToMake(pdf: java.io.File, version: PdfVersion?): java.io.File? {
        val changed = changedElsewhere(pdf)
        if (changed && version == PdfVersion.THEIRS) return null
        val note = noteCarriedBy(pdf) ?: return null
        if (changed && version == null) {
            note.delete()
            throw PdfChangedElsewhere(null)
        }
        return note
    }

    /** Whether another app has written to the PDF in [pdf], which lists a note of ours, since xnotes last did. */
    private fun changedElsewhere(pdf: java.io.File): Boolean = runCatching {
        java.io.RandomAccessFile(pdf, "r").use { raf ->
            when (XnotesPdf.inspect(raf.channel)) {
                is XnotesPdf.Inspection.Ours, is XnotesPdf.Inspection.Torn -> false
                // Bytes after ours, or an end that is not ours on a file that still lists our note.
                else -> true
            }
        }
    }.getOrDefault(false)

    /**
- The note the PDF in [pdf] carries, as a bundle in a temp file the caller deletes; null when it
- carries none that reads as one. A PDF that is ours, or ours underneath, gives it straight from
- its bytes; one another app wrote out whole gives it through PdfBox.
     */
    private fun noteCarriedBy(pdf: java.io.File): java.io.File? {
        val note = java.io.File.createTempFile("carried", ".xnote", saveTmpDir)
        val found = runCatching {
            val direct = java.io.RandomAccessFile(pdf, "r").use { raf ->
                val ch = raf.channel
                val inside = when (val seen = XnotesPdf.inspect(ch)) {
                    is XnotesPdf.Inspection.Ours -> XnotesPdf.embedded(ch, seen)
                    is XnotesPdf.Inspection.Appended -> XnotesPdf.embedded(FileWindow(ch, 0L, seen.ownLength), seen.own)
                    is XnotesPdf.Inspection.Torn -> XnotesPdf.embedded(FileWindow(ch, 0L, seen.ownLength), seen.own)
                    else -> null
                } ?: return@use false
                java.io.FileOutputStream(note).use { out ->
                    var at = 0L
                    while (at < inside.size()) at += inside.transferTo(at, inside.size() - at, out.channel).also { if (it <= 0L) throw java.io.IOException("short read") }
                }
                true
            }
            (direct || com.xnotes.platform.PdfNote.extract(pdf, note, exportMemory())) &&
                java.io.FileInputStream(note).use { codec.peek(it.channel) } != null
        }.getOrDefault(false)
        if (!found) note.delete()
        return note.takeIf { found }
    }

    /**
- Keeps the PDF in [pdfFile] as a PDF: a copy named after [rawName] under [parentDocId].
- Returns its URI, or null, with [lastImportError] saying why when the PDF would not open.
     */
    fun createPdfCopy(treeUri: String, parentDocId: String, rawName: String, pdfFile: java.io.File): String? {
        val source = com.xnotes.platform.PdfSource.open(pdfFile)
        lastImportError = source.openError
        val opens = source.pageCount > 0
        source.close()
        if (!opens) return null
        val name = uniqueDocumentName(treeUri, parentDocId, rawName, DocumentKind.PDF)
        return createNoteFile(treeUri, parentDocId, name, PDF_MIME) { out ->
            java.io.FileInputStream(pdfFile).use { copyStream(it, out) { importCancelled.get() } }
        }
    }

    /**
- Creates a `.xnote` under [parentDocId] whose text is [markdown], read the way Paste as
- Markdown reads it, on the new-note defaults with as many pages as the text fills; returns
- its URI, or null. IO.
     */
    fun createMarkdownNoteFile(treeUri: String, parentDocId: String, rawName: String, markdown: String): String? {
        val doc = blankDocument().also { stampNewNoteDefaults(it) }
        doc.flow.paragraphs.addAll(
            com.xnotes.core.text.MarkdownParser.parse(markdown, newTableDefaults.style, toolbarInk()),
        )
        val layout = themedFlowLayout(doc.flow)
        fun frame() = layout.layout(doc.flow, doc.pages.map { PageBox(it.sourceWidth, it.sourceHeight) }, doc.dpi, firstPage = flowStart(doc))
        frame().pages.firstOrNull()?.contentRect?.w?.let { width ->
            for (b in CellIndex(doc.flow.paragraphs).tables) b.table.widths = layout.fitColumns(doc.flow, b.table, width)
        }
        var extra = frame().extraPagesNeeded
        var passes = 0
        while (extra > 0 && passes++ < MARKDOWN_PAGE_PASSES) {
            repeat(extra) {
                val (w, h) = doc.blankPageSize(doc.pages.lastOrNull())
                doc.pages.add(Page(w, h))
            }
            extra = frame().extraPagesNeeded
        }
        val name = uniqueDocumentName(treeUri, parentDocId, rawName, com.xnotes.core.util.DocumentKind.NOTE)
        return createNoteFile(treeUri, parentDocId, name) { codec.write(doc, it) { importCancelled.get() } }
    }

    /**
- Creates a `.xnote` under [parentDocId] from a Samsung Notes `.sdocx` file at [uri]: reads its
- handwriting with [com.xnotes.format.sdocx.SdocxReader], converts it to a native [Document] with
- [com.xnotes.format.sdocx.SdocxImporter], and writes it out exactly as [createMarkdownNoteFile]
- does. Returns the new note's URI, or null if the file can't be read or isn't a Samsung Notes
- package. The original `.sdocx` is never touched. IO — call off the main thread.
     */
    fun createSdocxNoteFile(treeUri: String, parentDocId: String, rawName: String, uri: String): String? {
        lastSdocxError = null
        val bytes = runCatching {
            appContext.contentResolver.openInputStream(android.net.Uri.parse(uri))?.use { it.readBytes() }
        }.onFailure { lastSdocxError = "leitura: ${it.javaClass.simpleName}: ${it.message}" }.getOrNull()
        if (bytes == null) {
            if (lastSdocxError == null) lastSdocxError = "não foi possível abrir o arquivo"
            return null
        }

        val sdocx = runCatching { com.xnotes.format.sdocx.SdocxReader.read(bytes) }
            .onFailure { lastSdocxError = "formato (${bytes.size} bytes): ${it.javaClass.simpleName}: ${it.message}" }
            .getOrNull() ?: return null

        val stagedPdf: java.io.File? = sdocx.embeddedPdfBytes?.let { pdfBytes ->
            runCatching {
                java.io.File.createTempFile("sdocx_bg_", ".pdf", pdfDir).apply { writeBytes(pdfBytes) }
            }.getOrNull()
        }

        var keptTempPdf = false
        try {
            val made = runCatching {
                val strokeDoc = com.xnotes.format.sdocx.SdocxImporter.toDocument(sdocx)
                val doc: Document = if (stagedPdf != null) {
                    val source = com.xnotes.platform.PdfSource.open(stagedPdf)
                    lastImportError = source.openError
                    try {
                        if (source.pageCount > 0) {
                            val pdfDoc = com.xnotes.platform.PdfImporter.import(source, state.document.dpi)
                            stampNewNoteDefaults(pdfDoc)
                            pdfDoc.created = strokeDoc.created
                            val limit = minOf(pdfDoc.pages.size, strokeDoc.pages.size)
                            for (i in 0 until limit) {
                                val targetPage = pdfDoc.pages[i]
                                val srcPage = strokeDoc.pages[i]
                                val sx = if (srcPage.width > 0f && targetPage.width > 0.0) targetPage.width / srcPage.width.toDouble() else 1.0
                                val sy = if (srcPage.height > 0f && targetPage.height > 0.0) targetPage.height / srcPage.height.toDouble() else 1.0
                                for (stroke in srcPage.strokes) {
                                    if (stroke.points.isEmpty()) continue
                                    val tool = if (stroke.isHighlighter) Tool.HIGHLIGHTER else Tool.PEN
                                    val base = ToolDefaults.configFor(tool)
                                    val cfg = base.copy(
                                        baseWidth = (stroke.width.toDouble() * ((sx + sy) * 0.5)).takeIf { it > 0.0 } ?: base.baseWidth,
                                        rgba = Rgba.fromArgb(stroke.argbColor),
                                    )
                                    val n = stroke.points.size
                                    val xs = DoubleArray(n) { idx -> stroke.points[idx].x.toDouble() * sx }
                                    val ys = DoubleArray(n) { idx -> stroke.points[idx].y.toDouble() * sy }
                                    val ps = DoubleArray(n) { idx -> stroke.points[idx].pressure.toDouble() }
                                    targetPage.items.add(
                                        com.xnotes.core.model.Stroke(tool, cfg).apply {
                                            setSamples(xs, ys, ps, ts = null, count = n)
                                            trimToSize()
                                            finished = true
                                        },
                                    )
                                }
                            }
                            pdfDoc
                        } else {
                            strokeDoc
                        }
                    } finally {
                        source.close()
                    }
                } else {
                    strokeDoc
                }

                val name = uniqueDocumentName(treeUri, parentDocId, rawName, com.xnotes.core.util.DocumentKind.NOTE)
                val createdUri = createNoteFile(treeUri, parentDocId, name) { codec.write(doc, it) { importCancelled.get() } }
                if (createdUri != null && doc.pdfFile == stagedPdf && stagedPdf != null) {
                    keptTempPdf = true
                }
                createdUri
            }.onFailure { lastSdocxError = "gravação: ${it.javaClass.simpleName}: ${it.message}" }.getOrNull()

            if (made == null && lastSdocxError == null) lastSdocxError = "falha ao gravar a nota"
            return made
        } finally {
            if (!keptTempPdf) stagedPdf?.delete()
        }
    }

    /** Why the last .sdocx import failed (shown in the import dialog), or null. */
    var lastSdocxError: String? = null
