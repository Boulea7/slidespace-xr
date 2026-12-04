package io.github.boulea7.slidespace.render

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import io.github.boulea7.slidespace.app.ports.PageResultCallback
import io.github.boulea7.slidespace.app.ports.PageRendererPort
import io.github.boulea7.slidespace.import.PdfPageCounter
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.atomic.AtomicLong

/**
 * The unique process PDF renderer (SPEC 5.5, task WP6).
 *
 * Threading contract (hard discipline):
 * - Exactly one single-thread `slidespace-pdf` executor owns every
 *   [PdfRenderer] / [ParcelFileDescriptor] operation; it is separate from the
 *   `slidespace-io` copy/store executor so rendering and import never block
 *   each other, and tasks serialize so at most one `PdfRenderer.Page` is open.
 * - The main thread never touches PdfRenderer or creates page bitmaps;
 *   [openDeck] / [countPdf] submit and block on a [Future] (the caller is the
 *   IO/main controller path; the PDF thread itself never re-enters).
 * - [requestPage] runs entirely on the PDF thread: open one page, compute the
 *   width via [RenderWidthPolicy], create an ARGB_8888 (full) or RGB_565
 *   (thumb) bitmap — never HARDWARE — render with
 *   [PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY], put into [PageCache], then
 *   hop the callback to [mainExecutor]. The page is closed in `finally`.
 * - Corrupt/encrypted PDFs or render failures route to [PageResultCallback.onFailed]
 *   (the UI shows a placeholder + retry); the process never crashes.
 *
 * The callback `token` is the [CacheEntry] owning the bitmap (or a
 * [DirectPageToken] for an oversized page that bypasses the cache); WP7's
 * PageImage releases it via [releaseToken] after replacement/dispose.
 */
class PdfDeckRenderer(
    private val rootDir: File,
    private val cache: PageCache = PageCache(),
    private val pdfExecutor: ExecutorService = newPdfExecutor(),
    private val mainExecutor: Executor = MainThreadExecutor,
) : PageRendererPort, PdfPageCounter {

    @Volatile
    private var currentPdf: PdfRenderer? = null

    @Volatile
    private var currentPfd: ParcelFileDescriptor? = null

    @Volatile
    private var currentSha: String? = null

    private val tokenSequence = AtomicLong(0L)

    // ------------------------------------------------------------------
    // PdfPageCounter (used by DeckImporter during import on slidespace-io)
    // ------------------------------------------------------------------

    override fun countPdf(file: File): Int = submitBlocking(Callable {
        var pfd: ParcelFileDescriptor? = null
        var pdf: PdfRenderer? = null
        try {
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            pdf = PdfRenderer(pfd)
            pdf.pageCount
        } finally {
            runCatching { pdf?.close() }
            runCatching { pfd?.close() }
        }
    })

    // ------------------------------------------------------------------
    // PageRendererPort
    // ------------------------------------------------------------------

    override fun openDeck(file: File?, sha: String): Int = submitBlocking(Callable {
        closeCurrentOnPdfThread()
        val target = file ?: File(File(rootDir, DECKS_DIR), "$sha.$EXT_PDF")
        val pfd = ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY)
        val pdf = PdfRenderer(pfd)
        currentPfd = pfd
        currentPdf = pdf
        currentSha = sha
        pdf.pageCount
    })

    override fun requestPage(
        sha: String,
        index: Int,
        physWidthPx: Int,
        wantThumb: Boolean,
        version: Long,
        callback: PageResultCallback,
    ) {
        pdfExecutor.execute {
            var page: PdfRenderer.Page? = null
            try {
                val pdf = currentPdf
                if (pdf == null || currentSha != sha) {
                    throw IllegalStateException("PdfDeckRenderer: deck not open for sha=$sha")
                }
                page = pdf.openPage(index)
                val pageWidthPt = page.width
                val pageHeightPt = page.height
                val width = RenderWidthPolicy.renderWidth(
                    pageWidthPt = pageWidthPt,
                    pageHeightPt = pageHeightPt,
                    canvasPhysicalWidthPx = physWidthPx,
                    wantThumb = wantThumb,
                )
                val height = RenderWidthPolicy.renderHeight(width, pageWidthPt, pageHeightPt)
                val config = if (wantThumb) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
                val bitmap = Bitmap.createBitmap(width, height, config)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                val kind = if (wantThumb) CacheKind.THUMB else CacheKind.PAGE
                val entry = cache.put(kind, index, bitmap)
                val token: Any = if (entry != null) {
                    cache.markPublished(kind, index)
                    entry
                } else {
                    // Single page larger than the whole pool: publish directly;
                    // the token owns the bitmap and releaseToken recycles it.
                    DirectPageToken(
                        bitmap = bitmap,
                        kind = kind,
                        index = index,
                        id = tokenSequence.incrementAndGet(),
                    )
                }
                val readyWidth = width
                val readyHeight = height
                mainExecutor.execute {
                    callback.onReady(index, version, token, readyWidth, readyHeight)
                }
            } catch (throwable: Throwable) {
                mainExecutor.execute {
                    callback.onFailed(index, version)
                }
            } finally {
                runCatching { page?.close() }
            }
        }
    }

    override fun closeDeck() {
        submitBlocking(Callable { closeCurrentOnPdfThread() })
    }

    override fun clearCache() {
        // Serialize after any in-flight render on the PDF thread; cache.clear
        // itself recycles cache + pool bitmaps.
        pdfExecutor.execute { cache.clear() }
    }

    /**
     * Release a render token handed to the UI ([CacheEntry] or
     * [DirectPageToken]) after the Compose image is replaced/disposed. Safe to
     * call from the main thread; cache internals are synchronized.
     */
    fun releaseToken(token: Any?) {
        when (token) {
            is CacheEntry -> cache.releaseEntry(token)
            is DirectPageToken -> runCatching {
                if (!token.bitmap.isRecycled) token.bitmap.recycle()
            }
            else -> Unit
        }
    }

    /** Shut the PDF executor down (process teardown / tests). */
    fun shutdown() {
        runCatching { closeDeck() }
        pdfExecutor.shutdown()
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------

    private fun closeCurrentOnPdfThread() {
        runCatching { currentPdf?.close() }
        runCatching { currentPfd?.close() }
        currentPdf = null
        currentPfd = null
        currentSha = null
    }

    private fun <T> submitBlocking(callable: Callable<T>): T {
        val future: Future<T> = pdfExecutor.submit(callable)
        return try {
            future.get()
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IllegalStateException("PdfDeckRenderer call interrupted", interrupted)
        } catch (execution: java.util.concurrent.ExecutionException) {
            throw execution.cause ?: execution
        }
    }

    /** Token for an oversized page that bypassed [PageCache]. */
    data class DirectPageToken(
        val bitmap: Bitmap,
        val kind: CacheKind,
        val index: Int,
        val id: Long,
    )

    private companion object {
        const val DECKS_DIR: String = "decks"
        const val EXT_PDF: String = "pdf"

        fun newPdfExecutor(): ExecutorService =
            Executors.newSingleThreadExecutor { runnable ->
                Thread(runnable, PDF_THREAD_NAME).apply { isDaemon = true }
            }

        /** Posts callbacks to the Android main looper. */
        val MainThreadExecutor: Executor = Executor { command ->
            android.os.Handler(android.os.Looper.getMainLooper()).post(command)
        }

        const val PDF_THREAD_NAME: String = "slidespace-pdf"
    }
}
