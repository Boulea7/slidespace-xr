package io.github.boulea7.slidespace.app.ports

import io.github.boulea7.slidespace.app.DeckSummary
import io.github.boulea7.slidespace.app.SlideSettings
import io.github.boulea7.slidespace.app.UriSource
import io.github.boulea7.slidespace.domain.SlideDeck
import java.io.File

/**
 * Persisted per-deck dwell statistics (SPEC 5.8 `dwell/<sha>.json`).
 * [perPageMs] maps 0-based page index strings/keys to banked milliseconds;
 * [totalMs] is the sum across pages.
 */
data class DwellStats(
    val perPageMs: Map<Int, Long> = emptyMap(),
    val totalMs: Long = 0L,
)

/**
 * Import report carried by [ImportOutcome] (SPEC 5.7). [failed] holds
 * human-readable reason keys/messages per rejected file; [partial] is true
 * when at least one file succeeded alongside failures.
 */
data class ImportReport(
    val imported: Int = 0,
    val failed: List<String> = emptyList(),
    val partial: Boolean = false,
) {
    companion object {
        val EMPTY: ImportReport = ImportReport()
    }
}

/**
 * Result of an [ImportPort.importPdf] run: the domain [SlideDeck] the
 * controller opens, an optional [report], and the canonical copied file for
 * single-file decks (null for multi-image groups / adapters that resolve the
 * copy from the hash themselves).
 *
 * A rejected file (corrupt/encrypted PDF, unreadable stream) is reported with
 * [deck] = null and [failureReasonKey] set to the bilingual string-table key
 * (e.g. `pdf_open_failed`); the controller publishes the matching banner and
 * returns to HOME instead of crashing. Thrown exceptions from the port are
 * still caught by the controller's safety net (`import_failed` banner).
 */
data class ImportOutcome(
    val deck: SlideDeck? = null,
    val report: ImportReport = ImportReport.EMPTY,
    val canonicalFile: File? = null,
    val failureReasonKey: String? = null,
)

/** Global settings store (`settings.json`, SPEC 5.8 / WP4). */
interface SettingsPort {
    fun load(): SlideSettings
    fun save(settings: SlideSettings)
}

/**
 * Per-deck notes store (`notes/<sha>.json`). [load] returns page-index ->
 * text for non-empty pages. [saveDebounced] coalesces rapid keystrokes
 * (500 ms) through the injected [Debouncer]; [flush] forces an immediate
 * atomic write (editor blur, Ctrl/Cmd+S, onStop).
 */
interface NotesPort {
    fun load(sha: String): Map<Int, String>
    fun saveDebounced(sha: String, page: Int, text: String)
    fun flush()
}

/** Resume position store (`resume/<sha>.json`); null when absent/invalid. */
interface ResumePort {
    fun load(sha: String): Int?
    fun save(sha: String, index: Int, epochMs: Long)
}

/** Dwell statistics store (`dwell/<sha>.json`). */
interface DwellPort {
    fun load(sha: String): DwellStats
    fun save(sha: String, perPageMs: Map<Int, Long>, totalMs: Long)
}

/** Bookmark set store (`bookmarks/<sha>.json`). */
interface BookmarkPort {
    fun load(sha: String): Set<Int>
    fun save(sha: String, pages: Set<Int>)
}

/** Deck library index (`decks-index.json`). */
interface LibraryPort {
    fun list(): List<DeckSummary>
    fun upsert(summary: DeckSummary)
    fun remove(id: String)
}

/** Whole-data cleanup seam (privacy / settings "clear all data"). */
interface DataClearPort {
    /** Delete the whole private SlideSpace root and rebuild empty kind dirs. */
    fun clearAll()

    /** Delete one deck's canonical copies and its four `<kind>/<sha>.json*`. */
    fun deleteDeckData(sha: String)
}

/** Import/copy/hash seam implemented by the import work package. */
interface ImportPort {
    /**
     * Copy/hash/probe [source] on the IO executor and return the outcome.
     * [onProgress] is invoked with done/total progress (the adapter posts
     * back to the main executor itself or the controller hops).
     */
    fun importPdf(source: UriSource, onProgress: (done: Int, total: Int) -> Unit): ImportOutcome
}

/** Callback from the renderer back to the controller (always posted to main). */
interface PageResultCallback {
    fun onReady(index: Int, version: Long, token: Any, widthPx: Int, heightPx: Int)
    fun onFailed(index: Int, version: Long)
}

/**
 * Page rendering seam (SPEC 5.5 / 5.6). The production adapter owns the
 * single `slidespace-pdf` executor, PdfRenderer lifecycle and the byte-bounded
 * bitmap caches; the WP3 fake invokes [PageResultCallback] immediately.
 *
 * [openDeck] opens the canonical copy (or resolves it from [sha] when
 * [file] is null) and returns the renderer's page count. [requestPage] is
 * asynchronous; [version] is the controller's monotonic request version so
 * stale results are dropped by the controller (the renderer still caches
 * them).
 */
interface PageRendererPort {
    fun openDeck(file: File?, sha: String): Int
    fun requestPage(
        sha: String,
        index: Int,
        physWidthPx: Int,
        wantThumb: Boolean,
        version: Long,
        callback: PageResultCallback,
    )
    fun closeDeck()
    fun clearCache()
}

/**
 * Coalescing scheduler seam. `schedule(key, delayMs, action)` replaces any
 * pending action with the same key (debounce); [flush] runs one key's pending
 * action immediately; [flushAll] drains every pending action. Tests supply a
 * manual implementation; production wires a single-thread scheduler.
 */
interface Debouncer {
    fun schedule(key: String, delayMs: Long, action: () -> Unit)
    fun flush(key: String)
    fun flushAll()
}

/**
 * All ports the [SlideController] depends on, bundled so the constructor
 * stays explicit and tests can substitute in-memory fakes as a unit.
 */
data class SlidePortsBundle(
    val settings: SettingsPort,
    val notes: NotesPort,
    val resume: ResumePort,
    val dwell: DwellPort,
    val bookmarks: BookmarkPort,
    val library: LibraryPort,
    val dataClear: DataClearPort,
    val import: ImportPort,
    val renderer: PageRendererPort,
)
