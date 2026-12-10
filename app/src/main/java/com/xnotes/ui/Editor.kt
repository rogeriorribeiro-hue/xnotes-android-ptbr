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
    var colorNames by mutableStateOf>(emptyMap())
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
            textMeasurer.metrics(com.xnotes.core.text.resolveFont(flow,
