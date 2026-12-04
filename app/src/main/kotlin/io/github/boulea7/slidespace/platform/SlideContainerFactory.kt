package io.github.boulea7.slidespace.platform

import android.os.Handler
import android.os.Looper
import io.github.boulea7.slidespace.app.SlideController
import io.github.boulea7.slidespace.app.ports.SlidePortsBundle
import io.github.boulea7.slidespace.data.BookmarkStore
import io.github.boulea7.slidespace.data.DeckLibrary
import io.github.boulea7.slidespace.data.DwellStatsStore
import io.github.boulea7.slidespace.data.JsonAtomicStore
import io.github.boulea7.slidespace.data.NotesStore
import io.github.boulea7.slidespace.data.ResumeStore
import io.github.boulea7.slidespace.data.SettingsStore
import io.github.boulea7.slidespace.data.SlidespaceDataClear
import io.github.boulea7.slidespace.import.ContentResolverPersistPermission
import io.github.boulea7.slidespace.import.DeckImporter
import io.github.boulea7.slidespace.import.DeckImportPort
import io.github.boulea7.slidespace.render.PageCache
import io.github.boulea7.slidespace.render.PdfDeckRenderer
import io.github.boulea7.slidespace.sample.SampleDeckInstaller
import io.github.boulea7.slidespace.ui.audience.RendererPageImageProvider
import java.io.File
import java.util.concurrent.Executor
import java.util.concurrent.Executors

/**
 * Real process assembly for WP6 (SPEC 5.2/5.3, task WP6): wires the WP3
 * [SlideController] port bundle to the WP4 atomic stores / library, the WP5
 * [DeckImporter] + SAF permission + Intent/SAF ingress, the WP6
 * [PdfDeckRenderer] with its own single `slidespace-pdf` executor and the
 * byte-bounded [PageCache]/BitmapPool, the 500 ms [ScheduledDebouncer] and
 * the separate single-thread `slidespace-io` executor.
 *
 * Thread topology (frozen by SPEC 5.3):
 * - main thread: Compose + controller reduction + StateFlow;
 * - `slidespace-io` (single thread): import copy, JSON writes, sample PDF
 *   generation, store loads;
 * - `slidespace-pdf` (single thread, owned by [PdfDeckRenderer]): all
 *   PdfRenderer/PdfDocument-adjacent raster work and page lifecycle;
 * - `slidespace-debounce` (single-thread scheduler): 500 ms trailing coalesce.
 *
 * The first frame is always HOME ([SlideState] default); [SlideController.bootstrap]
 * loads settings and the library index on the IO thread and updates the flow
 * when done.
 */
fun SlideAppContainer.assembleProduction() {
    val context = appContext
    val rootDir = File(context.filesDir, AppBootstrap.DATA_DIR_NAME)

    val clock = PlatformClock()
    val json = JsonAtomicStore(rootDir, clock)
    // WP7 storage contract: probe the data root; on failure surface the
    // full-screen retry card instead of crashing later on a write.
    val layoutOk = AppBootstrap.ensureDataLayout(rootDir).isSuccess
    setStorageError(!layoutOk)

    // Separate serial IO queue for copy / JSON / sample generation.
    val ioExecutor: Executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, IO_THREAD_NAME).apply { isDaemon = true }
    }
    // Main-thread executor for renderer/controller callbacks.
    val mainExecutor: Executor = Executor { command ->
        Handler(Looper.getMainLooper()).post(command)
    }
    // 500 ms trailing debouncer shared by the controller settings coalescing and
    // the NotesStore write coalescing (same key semantics as the WP3 tests).
    val debouncer = ScheduledDebouncer()

    // WP4 stores + library + data cleanup.
    val library = DeckLibrary(json, clock)
    val settingsStore = SettingsStore(json, clock)
    val notesStore = NotesStore(json, clock, debouncer)
    val resumeStore = ResumeStore(json)
    val bookmarkStore = BookmarkStore(json)
    val dwellStore = DwellStatsStore(json)
    val dataClear = SlidespaceDataClear(rootDir)

    // WP6 renderer + byte-bounded cache (the renderer owns slidespace-pdf).
    val pageCache = PageCache()
    val renderer = PdfDeckRenderer(
        rootDir = rootDir,
        cache = pageCache,
        mainExecutor = mainExecutor,
    )
    // WP7/WP8 PageImage resolves cache tokens to ImageBitmaps with ref-counted
    // in-use/release lifecycle shared by W1 and W2.
    this.imageProvider = RendererPageImageProvider(renderer)

    // WP5 import pipeline: DeckImporter with production SAF permission and the
    // WP6 renderer as the serial PdfPageCounter.
    val persistPermission = ContentResolverPersistPermission(context.contentResolver)
    val importer = DeckImporter(
        rootDir = rootDir,
        ioExecutor = ioExecutor,
        library = library,
        clock = clock,
        persistPermission = persistPermission,
        pdfPageCounter = renderer,
    )
    val sampleInstaller = SampleDeckInstaller(
        rootDir = rootDir,
        library = library,
        clock = clock,
    )
    val importPort = DeckImportPort(
        appContext = context,
        importer = importer,
        sampleInstaller = { progress -> sampleInstaller.install(progress) },
    )

    val controller = SlideController(
        clock = clock,
        ports = SlidePortsBundle(
            settings = settingsStore,
            notes = notesStore,
            resume = resumeStore,
            dwell = dwellStore,
            bookmarks = bookmarkStore,
            library = library,
            dataClear = dataClear,
            import = importPort,
            renderer = renderer,
        ),
        ioExecutor = ioExecutor,
        mainExecutor = mainExecutor,
        debouncer = debouncer,
    )
    this.controller = controller
    controller.bootstrap()
}

private const val IO_THREAD_NAME: String = "slidespace-io"
