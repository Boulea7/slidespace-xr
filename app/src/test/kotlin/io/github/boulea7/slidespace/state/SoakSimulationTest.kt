package io.github.boulea7.slidespace.state

import io.github.boulea7.slidespace.app.ConfirmRequest
import io.github.boulea7.slidespace.app.PageLoad
import io.github.boulea7.slidespace.app.Phase
import io.github.boulea7.slidespace.app.PointerTool
import io.github.boulea7.slidespace.app.SlideController
import io.github.boulea7.slidespace.app.SlideIntent
import io.github.boulea7.slidespace.app.UriSource as AppUriSource
import io.github.boulea7.slidespace.app.ports.ImportPort
import io.github.boulea7.slidespace.app.ports.ImportOutcome as PortsImportOutcome
import io.github.boulea7.slidespace.app.ports.PageResultCallback
import io.github.boulea7.slidespace.app.ports.PageRendererPort
import io.github.boulea7.slidespace.app.ports.SlidePortsBundle
import io.github.boulea7.slidespace.data.BookmarkStore
import io.github.boulea7.slidespace.data.DeckLibrary
import io.github.boulea7.slidespace.data.DwellStatsStore
import io.github.boulea7.slidespace.data.JsonAtomicStore
import io.github.boulea7.slidespace.data.NotesStore
import io.github.boulea7.slidespace.data.RecoveryOutcome
import io.github.boulea7.slidespace.data.ResumeStore
import io.github.boulea7.slidespace.data.SettingsStore
import io.github.boulea7.slidespace.data.SlidespaceDataClear
import io.github.boulea7.slidespace.domain.FakeClock
import io.github.boulea7.slidespace.domain.NormalizedPoint
import io.github.boulea7.slidespace.i18n.AppLanguage
import io.github.boulea7.slidespace.import.DeckImporter
import io.github.boulea7.slidespace.import.PdfPageCounter
import io.github.boulea7.slidespace.import.UriSource as ImportUriSource
import io.github.boulea7.slidespace.support.ManualDebouncer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.Random
import java.util.concurrent.Executor

/**
 * WP10 / SPEC §10.1 deterministic 45-minute seeded soak for SlideSpace.
 *
 * Pure JUnit4 + [TemporaryFolder] + fixed [SOAK_SEED] + [FakeClock] advancing
 * exactly 1000 ms per tick for [TICKS] = 2700 ticks (45 simulated minutes).
 * The drive exercises the PRODUCTION [SlideController] with the real WP4
 * stores ([JsonAtomicStore] atomic JSON with `.bak`/`.corrupt` discipline,
 * [DeckLibrary], [SettingsStore], [NotesStore], [BookmarkStore], [ResumeStore],
 * [DwellStatsStore], [SlidespaceDataClear]) over temp directories, and the
 * REAL [DeckImporter] driven by deterministic temp byte fixtures: eight
 * virtual decks (six 12–24 pages, two 36/50-page big decks) whose page counts
 * come from a counting fake [PdfPageCounter]; identical bytes are imported
 * three times to prove SHA-256 reuse and index dedup, and a seeded ~5% of
 * bad sources make the counter throw and must produce failed outcomes with no
 * index row.
 *
 * [FakePdfDeckRenderer] implements both [PageRendererPort] and
 * [PdfPageCounter], counts open/render calls and maintains a byte ledger with
 * the production budgets (48 MiB pages / 16 MiB thumbnails, LRU eviction,
 * peak tracking) and versioned immediate complete callbacks.
 *
 * Coverage minimums (asserted in [SoakSimulationTest]): ≥240 effective
 * flips/jumps/Home/End/thumb moves with dwell+resume persisted per page
 * change; 5-minute pause/reset checkpoints with a temporary 30 s overtime
 * window; ≥40 multiline zh/en notes crossing the debounce with periodic
 * flush; ≥200 pointer moves (corners/centre/out-of-bounds); NONE/LASER/
 * SPOTLIGHT cycling; three laser colours and the 14%→25% spotlight sweep for
 * ≥3 rounds each; ≥20 bookmark toggles with state==BookmarkStore JSON parity;
 * ≥10 blank-veil toggles; ≥30 presenter-window cycles with page/timer
 * unchanged; ≥12 settings-window opens; ≥9 language switches; nine
 * save→load round-trips at the 5-minute marks; hard force-stop rebuilds at
 * ticks 900/1800/2400 (15/30/40 min) over the same directory; notes main
 * truncation with `.bak` recovery and main+backup corruption with
 * `.corrupt-*` quarantine and empty restart; and a final ClearAllData that
 * rebuilds the empty root, zeroes the cache ledger and returns HOME.
 *
 * The whole drive is executed twice from the same seed into separate folders;
 * the normalized action-log SHA-256 and the counts key must be identical. The
 * targeted test must finish in under 60 s wall. This JVM soak cannot cover
 * real Compose/Spatial frames, PdfRenderer, thermals or adb; the human/device
 * protocol is `docs/SOAK_CHECKLIST.md`.
 */
class SoakSimulationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun fortyFiveMinuteSeededSoakIsConsistentBoundedPersistentAndRecoverable() {
        val wallStart = System.nanoTime()
        val runA = SoakDrive(tempFolder.newFolder("soak-seed-a"), SOAK_SEED).run()
        val runB = SoakDrive(tempFolder.newFolder("soak-seed-b"), SOAK_SEED).run()
        val wallMs = (System.nanoTime() - wallStart) / 1_000_000L

        assertEquals("action-log hash must be reproducible across two seeded runs",
            runA.actionLogHash, runB.actionLogHash)
        assertEquals(runA.countsKey, runB.countsKey)
        assertEquals(TICKS, runA.ticks)

        assertTrue("navigation moves >= 240, got ${runA.navigationMoves}", runA.navigationMoves >= 240)
        assertTrue("notes changes >= 40, got ${runA.notesChanges}", runA.notesChanges >= 40)
        assertTrue("pointer moves >= 200, got ${runA.pointerMoves}", runA.pointerMoves >= 200)
        assertTrue("tool dispatches >= 60, got ${runA.toolCycles}", runA.toolCycles >= 60)
        assertEquals(setOf(PointerTool.NONE, PointerTool.LASER, PointerTool.SPOTLIGHT), runA.toolsSeen)
        assertTrue("laser colour rounds >= 3, got ${runA.colorRounds}", runA.colorRounds >= 3)
        assertTrue("spot radius rounds >= 3, got ${runA.radiusRounds}", runA.radiusRounds >= 3)
        assertTrue("bookmark toggles >= 20, got ${runA.bookmarkToggles}", runA.bookmarkToggles >= 20)
        assertTrue("blank veil toggles >= 10, got ${runA.veilToggles}", runA.veilToggles >= 10)
        assertTrue("presenter cycles >= 30, got ${runA.w2Cycles}", runA.w2Cycles >= 30)
        assertTrue("settings opens >= 12, got ${runA.settingsOpenCycles}", runA.settingsOpenCycles >= 12)
        assertTrue("language switches >= 9, got ${runA.languageSwitches}", runA.languageSwitches >= 9)
        assertTrue("store roundtrips >= 9, got ${runA.roundTrips}", runA.roundTrips >= 9)
        assertEquals(3, runA.forceStopReloads)
        assertEquals(1, runA.clearAllCount)
        assertTrue("seeded bad sources must occur, got ${runA.badSources}", runA.badSources >= 1)
        assertTrue("notes .bak recovery must be exercised", runA.recoveryBackups >= 1)
        assertTrue("double-corrupt quarantine must be exercised", runA.quarantineEvents >= 1)
        assertTrue("cache page peak within 48 MiB: ${runA.ledger.peakPageBytes}",
            runA.ledger.peakPageBytes <= PAGE_BUDGET)
        assertTrue("cache thumb peak within 16 MiB: ${runA.ledger.peakThumbBytes}",
            runA.ledger.peakThumbBytes <= THUMB_BUDGET)
        assertTrue("cache page ledger saw allocations", runA.ledger.peakPageBytes > 0)
        assertTrue("cache thumb ledger saw allocations", runA.ledger.peakThumbBytes > 0)
        assertTrue("action log should contain one token per tick plus actions",
            runA.actionLog.size > TICKS)

        println(
            "SOAK_SUMMARY seed=$SOAK_SEED ticks=${runA.ticks} flips=${runA.navigationMoves} " +
                "notes=${runA.notesChanges} pointerMoves=${runA.pointerMoves} w2Toggles=${runA.w2Cycles} " +
                "languageSwitches=${runA.languageSwitches} roundTrips=${runA.roundTrips} " +
                "forceStopReloads=${runA.forceStopReloads} clearAll=${runA.clearAllCount} " +
                "badSources=${runA.badSources} recoveryBackups=${runA.recoveryBackups} " +
                "quarantine=${runA.quarantineEvents} bookmarkPeak=${runA.maxBookmarkSize} " +
                "cachePagePeak=${runA.ledger.peakPageBytes / 1024 / 1024}MiB " +
                "cacheThumbPeak=${runA.ledger.peakThumbBytes / 1024}KiB " +
                "actionHash=${runA.actionLogHash.take(16)} wallMs=$wallMs",
        )
        assertTrue("soak dual run must finish under 60 s wall, was ${wallMs}ms", wallMs < 60_000L)
    }

    private companion object {
        const val SOAK_SEED: Long = 20261204L
        const val TICKS: Int = 2700
        const val PAGE_BUDGET: Long = 48L * 1024 * 1024
        const val THUMB_BUDGET: Long = 16L * 1024 * 1024
    }
}

/** One deterministic 45-minute drive over a private temp root. */
private class SoakDrive(private val root: File, private val seed: Long) {

    private val rng = Random(seed)
    private val actionLog = mutableListOf<String>()
    private fun log(token: String) {
        actionLog.add(token)
    }

    private val clock = FakeClock(nowNanos = T0_MS * NANOS_PER_MS, nowMillis = T0_MS)
    private val directExecutor = Executor { command -> command.run() }
    private val ledger = SoakCacheLedger()

    // Fixtures are built once; the primary deck is the 24-page good fixture.
    private val fixturesDir = File(root, "fixtures").apply { mkdirs() }
    private val goodFixtures: List<SoakFixture> = buildList {
        val pageCounts = listOf(12, 15, 18, 20, 22, 24, 36, 50)
        pageCounts.forEachIndexed { index, pages ->
            val bytes = deterministicFixtureBytes(seed = 0x50A7L + index, pages = pages, index = index)
            val sha = sha256Hex(bytes)
            val file = File(fixturesDir, "deck-${index + 1}-p$pages.pdf")
            file.writeBytes(bytes)
            add(SoakFixture(id = "deck-${index + 1}", name = "soak-deck-${index + 1}-p$pages.pdf",
                pages = pages, sha = sha, bytes = bytes, file = file))
        }
    }
    private val badFixtures: List<SoakFixture> = buildList {
        repeat(4) { index ->
            val bytes = deterministicFixtureBytes(seed = 0xBAD0L + index, pages = 99, index = 100 + index)
            val sha = sha256Hex(bytes)
            val file = File(fixturesDir, "bad-$index.pdf")
            file.writeBytes(bytes)
            add(SoakFixture(id = "bad-$index", name = "soak-bad-$index.pdf",
                pages = 0, sha = sha, bytes = bytes, file = file))
        }
    }
    private val pageCountsBySha: Map<String, Int> = goodFixtures.associate { it.sha to it.pages }
    private val badShas: Set<String> = badFixtures.map { it.sha }.toSet()
    private val fixtureBytes: Map<String, ByteArray> =
        (goodFixtures + badFixtures).associate { "fx-${it.id}" to it.bytes }
    private val primarySha: String = goodFixtures[5].sha // 24-page deck

    // Counters / outcome accumulators.
    private var navigationMoves = 0
    private var notesChanges = 0
    private var pointerMoves = 0
    private var toolCycles = 0
    private val toolsSeen = mutableSetOf<PointerTool>()
    private var colorRounds = 0
    private var radiusRounds = 0
    private var bookmarkToggles = 0
    private var veilToggles = 0
    private var w2Cycles = 0
    private var settingsOpenCycles = 0
    private var languageSwitches = 0
    private var roundTrips = 0
    private var forceStopReloads = 0
    private var clearAllCount = 0
    private var badSources = 0
    private var recoveryBackups = 0
    private var quarantineEvents = 0
    private var maxBookmarkSize = 0
    private var navSeq = 0
    private var toolSeq = 0
    private var colorSeq = 0
    private var radiusSeq = 0
    private var colorChanges = 0
    private var radiusChanges = 0
    private var thumbVersion = 0L
    private var notesSeq = 0
    private var pointerSeq = 0
    private var bookmarkSeq = 0
    private var veilSeq = 0
    private var languageSeq = 0
    private var notesFlushCounter = 0
    private val navSkipTicks = mutableSetOf<Int>()
    private val overtimeAssertTicks = mutableSetOf<Int>()
    private var overtimeRestoreAt = -1

    private lateinit var wiring: Wiring
    private lateinit var controller: SlideController

    fun run(): SoakOutcome {
        seedImportsAndChurn()
        wiring = buildWiring()
        controller = wiring.controller
        controller.bootstrap()
        controller.dispatch(SlideIntent.OpenDeck(primarySha))
        assertEquals(Phase.DECK, controller.state.value.phase)
        assertEquals(PRIMARY_PAGES, controller.state.value.deck?.pageCount)
        assertTrue(controller.state.value.pageStates[0] is PageLoad.Ready)
        log("open-primary:$primarySha")

        for (tick in 1..TICKS) {
            clock.advanceMillis(1_000)
            controller.dispatch(SlideIntent.Tick)
            actionLog.add("tick:$tick")

            when {
                tick in RELOAD_TICKS -> forceStopReload(tick, RELOAD_TICKS.indexOf(tick) + 1)
                tick == NOTES_TRUNCATE_TICK -> truncateNotesMain()
                tick == NOTES_DOUBLE_BAD_TICK -> corruptNotesBoth()
                tick == overtimeRestoreAt -> restoreOvertime()
                tick % CHECKPOINT_EVERY == 0 -> fiveMinuteCheckpoint(tick)
                else -> playRegular(tick, allowNav = tick !in navSkipTicks)
            }

            if (tick in overtimeAssertTicks) {
                val overtimeSec = controller.state.value.timer.overtimeSec
                assertTrue("expected overtime beyond 30 s at tick $tick, got $overtimeSec", overtimeSec >= 1)
                log("overtime-ok:$tick:$overtimeSec")
            }

            assertInvariants(tick)
        }

        finishWithClearAll()

        val hash = sha256Hex(actionLog.joinToString("\n").toByteArray(Charsets.UTF_8))
        return SoakOutcome(
            ticks = TICKS,
            actionLogHash = hash,
            actionLog = actionLog.toList(),
            navigationMoves = navigationMoves,
            notesChanges = notesChanges,
            pointerMoves = pointerMoves,
            toolCycles = toolCycles,
            toolsSeen = toolsSeen.toSet(),
            colorRounds = colorRounds,
            radiusRounds = radiusRounds,
            bookmarkToggles = bookmarkToggles,
            veilToggles = veilToggles,
            w2Cycles = w2Cycles,
            settingsOpenCycles = settingsOpenCycles,
            languageSwitches = languageSwitches,
            roundTrips = roundTrips,
            forceStopReloads = forceStopReloads,
            clearAllCount = clearAllCount,
            badSources = badSources,
            recoveryBackups = recoveryBackups,
            quarantineEvents = quarantineEvents,
            maxBookmarkSize = maxBookmarkSize,
            ledger = ledger,
            countsKey = buildCountsKey(),
        )
    }

    // ------------------------------------------------------------------
    // Seed phase: real importer + deterministic fixtures + dedup + bad sources
    // ------------------------------------------------------------------

    private fun seedImportsAndChurn() {
        val seedLibrary = DeckLibrary(JsonAtomicStore(root, clock), clock)
        val seedRenderer = FakePdfDeckRenderer(ledger, pageCountsBySha, badShas)
        val seedImporter = DeckImporter(
            rootDir = root,
            ioExecutor = directExecutor,
            library = seedLibrary,
            clock = clock,
            persistPermission = null,
            pdfPageCounter = seedRenderer,
        )

        goodFixtures.forEach { fixture ->
            repeat(3) { copyIndex ->
                val outcome = seedImporter.importPdf(
                    source = ImportUriSource.OneShot("soak-seed-${fixture.id}-$copyIndex"),
                    openStream = { FileInputStream(fixture.file) },
                    displayName = fixture.name,
                )
                assertTrue("triple import of ${fixture.name} must succeed: ${outcome.report}", outcome.succeeded)
                assertEquals(fixture.sha, outcome.deck!!.id)
                assertEquals(fixture.pages, outcome.deck.pageCount)
            }
        }
        assertEquals(8, seedLibrary.list().size)
        val canonicalPdfs = File(root, "decks")
            .listFiles { file -> file.isFile && file.extension == "pdf" }
            ?.toList().orEmpty()
        assertEquals("one canonical PDF per distinct good byte set", 8, canonicalPdfs.size)
        goodFixtures.forEach { fx ->
            assertTrue("canonical hash file missing for ${fx.id}", File(root, "decks/${fx.sha}.pdf").isFile)
        }
        log("seed-imports:24-dedup:8")

        repeat(CHURN_ATTEMPTS) { attempt ->
            // A fixed ~5% rejection cadence (four guaranteed bad slots at
            // attempts 7/27/47/67) plus the seeded RNG draw keeps the bad-source
            // lower bound stable across JVM runs while still using the RNG.
            val isBad = attempt % CHURN_BAD_EVERY == CHURN_BAD_OFFSET ||
                rng.nextDouble() < BAD_SOURCE_RATE
            if (isBad) {
                val fixture = badFixtures[rng.nextInt(badFixtures.size)]
                val outcome = seedImporter.importPdf(
                    source = ImportUriSource.OneShot("soak-churn-bad-${fixture.id}-$attempt"),
                    openStream = { FileInputStream(fixture.file) },
                    displayName = fixture.name,
                )
                assertTrue("bad source must fail", !outcome.succeeded)
                assertEquals(0, outcome.report.okPages)
                badSources++
            } else {
                val fixture = goodFixtures[rng.nextInt(goodFixtures.size)]
                val outcome = seedImporter.importPdf(
                    source = ImportUriSource.OneShot("soak-churn-good-${fixture.id}-$attempt"),
                    openStream = { FileInputStream(fixture.file) },
                    displayName = fixture.name,
                )
                assertTrue("churn good import must succeed: ${outcome.report}", outcome.succeeded)
                assertEquals(fixture.sha, outcome.deck!!.id)
            }
        }
        assertEquals("failed imports must not add index rows", 8, seedLibrary.list().size)
        log("churn-attempts:$CHURN_ATTEMPTS-bad:$badSources")
    }

    // ------------------------------------------------------------------
    // Wiring (rebuilt on each simulated force-stop)
    // ------------------------------------------------------------------

    private fun buildWiring(): Wiring {
        val json = JsonAtomicStore(root, clock)
        json.ensureLayout()
        val library = DeckLibrary(json, clock)
        val debouncer = ManualDebouncer()
        // SettingsStore writes immediately: the controller-level debouncer is
        // the only settings coalescer in this deterministic harness.
        val settings = SettingsStore(json, clock, debouncer = null)
        val notes = NotesStore(json, clock, debouncer)
        val bookmarks = BookmarkStore(json)
        val resume = ResumeStore(json)
        val dwell = DwellStatsStore(json)
        val dataClear = SlidespaceDataClear(root)
        val renderer = FakePdfDeckRenderer(ledger, pageCountsBySha, badShas)
        val importer = DeckImporter(
            rootDir = root,
            ioExecutor = directExecutor,
            library = library,
            clock = clock,
            persistPermission = null,
            pdfPageCounter = renderer,
        )
        val importAdapter = SoakImportAdapter(importer, fixtureBytes)
        val bundle = SlidePortsBundle(
            settings = settings,
            notes = notes,
            resume = resume,
            dwell = dwell,
            bookmarks = bookmarks,
            library = library,
            dataClear = dataClear,
            import = importAdapter,
            renderer = renderer,
        )
        val ctrl = SlideController(
            clock = clock,
            ports = bundle,
            ioExecutor = directExecutor,
            mainExecutor = directExecutor,
            debouncer = debouncer,
        )
        return Wiring(json, library, settings, notes, bookmarks, resume, dwell, dataClear,
            renderer, importer, debouncer, ctrl)
    }

    private fun flushPersistence() {
        controller.dispatch(SlideIntent.SaveNotesNow)
        wiring.debouncer.flushAll()
        wiring.notes.flush()
    }

    private fun assertInvariants(tick: Int) {
        val state = controller.state.value
        if (state.phase == Phase.DECK && state.deck != null) {
            assertTrue(
                "currentIndex ${state.currentIndex} out of range at tick $tick",
                state.currentIndex in 0 until state.deck.pageCount,
            )
        }
        if (state.deck?.id == primarySha && state.phase != Phase.HOME) {
            val onDisk = wiring.bookmarks.load(primarySha)
            assertEquals("bookmark/JSON parity broken at tick $tick", onDisk, state.bookmarks)
            maxBookmarkSize = maxOf(maxBookmarkSize, state.bookmarks.size)

            // Every committed page transition persists the new resume index
            // synchronously (direct executor); once a resume record exists it
            // must track the live current index.
            val onDiskResume = wiring.resume.load(primarySha)
            if (onDiskResume != null) {
                assertEquals("resume index drift at tick $tick", state.currentIndex, onDiskResume)
            }

            // Dwell ledger discipline: per-page values non-negative and the
            // persisted total is exactly the sum of the per-page map.
            val dwellStats = wiring.dwell.load(primarySha)
            assertTrue(
                "negative dwell millis at tick $tick: ${dwellStats.perPageMs}",
                dwellStats.perPageMs.values.all { it >= 0L },
            )
            assertEquals(
                "dwell perPage sum != total at tick $tick",
                dwellStats.perPageMs.values.sum(),
                dwellStats.totalMs,
            )
        }
        assertTrue("page cache ledger over 48 MiB at tick $tick", ledger.pageUsedBytes <= PAGE_BUDGET)
        assertTrue("thumb cache ledger over 16 MiB at tick $tick", ledger.thumbUsedBytes <= THUMB_BUDGET)
        listOf(wiring.json.decksDir, wiring.json.notesDir, wiring.json.bookmarksDir,
            wiring.json.resumeDir, wiring.json.dwellDir).forEach { dir ->
            val leftovers = dir.listFiles { file -> file.name.endsWith(".tmp") }
            assertTrue("tmp leftover in ${dir.name} at tick $tick", leftovers == null || leftovers.isEmpty())
        }
    }

    // ------------------------------------------------------------------
    // Regular deterministic action script
    // ------------------------------------------------------------------

    private fun performNavigation() {
        val state = controller.state.value
        val pageCount = state.deck?.pageCount ?: return
        val before = state.currentIndex
        val kind = navSeq % 8
        when (kind) {
            0 -> controller.dispatch(SlideIntent.JumpTo(0)) // Home
            1 -> controller.dispatch(SlideIntent.JumpTo(pageCount - 1)) // End
            2, 3, 4, 5 -> {
                val delta = when {
                    before == 0 -> 1
                    before == pageCount - 1 -> -1
                    else -> if (navSeq % 2 == 0) 1 else -1
                }
                controller.dispatch(SlideIntent.Flip(delta = delta))
            }
            6 -> controller.dispatch(SlideIntent.JumpTo(rng.nextInt(pageCount))) // thumb strip
            else -> controller.dispatch(SlideIntent.JumpTo(rng.nextInt(pageCount)))
        }
        navSeq++
        if (controller.state.value.currentIndex != before) {
            navigationMoves++
            log("nav:$kind:${controller.state.value.currentIndex}")
            // The W2 thumbnail strip / next-page pool requests wantThumb pages
            // through the same PageRendererPort; drive that pool so the 16 MiB
            // thumbnail ledger and its LRU eviction are exercised too.
            driveThumbPool(controller.state.value.currentIndex)
        }
    }

    /** Request a deterministic cyclic window of thumbnails around [current]. */
    private fun driveThumbPool(current: Int) {
        val pageCount = controller.state.value.deck?.pageCount ?: return
        val noopCallback = object : PageResultCallback {
            override fun onReady(index: Int, version: Long, token: Any, widthPx: Int, heightPx: Int) = Unit
            override fun onFailed(index: Int, version: Long) = Unit
        }
        repeat(THUMB_POOL_SIZE) { k ->
            val index = (current + k) % pageCount
            thumbVersion++
            wiring.renderer.requestPage(
                sha = primarySha,
                index = index,
                physWidthPx = THUMB_WIDTH_PX,
                wantThumb = true,
                version = thumbVersion,
                callback = noopCallback,
            )
        }
    }

    private fun playRegular(tick: Int, allowNav: Boolean) {
        val slot = tick % 10
        if (allowNav && slot in 0..4) performNavigation()

        if (slot == 5) {
            val text = NOTE_LIBRARY[notesSeq % NOTE_LIBRARY.size]
            notesSeq++
            notesChanges++
            controller.dispatch(SlideIntent.NotesChanged(text))
            log("note:$notesSeq")
            notesFlushCounter++
            if (notesFlushCounter % 25 == 0) {
                flushPersistence()
                log("notes-flush")
            }
        }

        if (slot == 6) {
            val point = POINTER_POSITIONS[pointerSeq % POINTER_POSITIONS.size]
            pointerSeq++
            pointerMoves++
            controller.dispatch(SlideIntent.MovePointer(point))
            log("ptr:$pointerSeq:${point.x},${point.y}")
        }

        if (slot == 7) {
            val tool = TOOL_CYCLE[toolSeq % TOOL_CYCLE.size]
            toolSeq++
            toolCycles++
            toolsSeen += tool
            controller.dispatch(SlideIntent.SetPointerTool(tool))
            log("tool:${tool.name}")
        }

        if (slot == 8) {
            bookmarkSeq++
            bookmarkToggles++
            controller.dispatch(SlideIntent.ToggleBookmark)
            log("bookmark:${controller.state.value.bookmarks.size}")
        }

        if (slot == 9) {
            veilSeq++
            veilToggles++
            controller.dispatch(SlideIntent.ToggleBlankVeil)
            log("veil:${controller.state.value.blankVeil}")
        }

        if (tick % COLOR_CADENCE == COLOR_OFFSET) {
            val color = LASER_COLORS[colorSeq % LASER_COLORS.size]
            colorSeq++
            colorChanges++
            controller.dispatch(
                SlideIntent.UpdateSettings(controller.state.value.settings.copy(laserColorArgb = color)),
            )
            wiring.debouncer.flushAll()
            if (colorChanges % LASER_COLORS.size == 0) colorRounds++
            log("color:${color.toString(16)}")
        }

        if (tick % RADIUS_CADENCE == RADIUS_OFFSET) {
            val radius = SPOT_RADII[radiusSeq % SPOT_RADII.size]
            radiusSeq++
            radiusChanges++
            controller.dispatch(
                SlideIntent.UpdateSettings(controller.state.value.settings.copy(spotRadiusFraction = radius)),
            )
            wiring.debouncer.flushAll()
            if (radiusChanges % SPOT_RADII.size == 0) radiusRounds++
            log("radius:$radius")
        }

        if (tick % W2_CADENCE == W2_OFFSET) {
            val indexBefore = controller.state.value.currentIndex
            val timerBefore = controller.state.value.timer
            controller.dispatch(SlideIntent.SetPresenterOpen(true))
            assertTrue(controller.state.value.presenterOpen)
            controller.dispatch(SlideIntent.SetPresenterOpen(false))
            w2Cycles++
            assertEquals(indexBefore, controller.state.value.currentIndex)
            assertEquals(timerBefore, controller.state.value.timer)
            log("w2-cycle:$w2Cycles")
        }

        if (tick % SETTINGS_CADENCE == SETTINGS_OFFSET) {
            controller.dispatch(SlideIntent.SetSettingsOpen(true))
            assertTrue(controller.state.value.settingsOpen)
            controller.dispatch(SlideIntent.SetSettingsOpen(false))
            settingsOpenCycles++
            log("settings-open:$settingsOpenCycles")
        }

        if (tick % LANGUAGE_CADENCE == LANGUAGE_OFFSET) {
            val next = if (languageSeq % 2 == 0) AppLanguage.EN else AppLanguage.ZH
            languageSeq++
            languageSwitches++
            controller.dispatch(SlideIntent.SetLanguage(next))
            wiring.debouncer.flushAll()
            log("lang:${next.name}")
        }
    }

    // ------------------------------------------------------------------
    // 5-minute maintenance, force-stop reloads, corruption recovery
    // ------------------------------------------------------------------

    private fun fiveMinuteCheckpoint(tick: Int) {
        val currentSettings = controller.state.value.settings
        wiring.settings.save(currentSettings)
        val reloaded = SettingsStore(wiring.json, clock, debouncer = null).load()
        assertEquals(currentSettings.normalized(), reloaded)
        roundTrips++
        log("roundtrip:$roundTrips@$tick")

        // Pause freezes dwell: one extra clock second while paused is not counted.
        controller.dispatch(SlideIntent.TimerPauseToggle)
        assertTrue(!controller.state.value.timer.running)
        val frozenAccumulated = controller.state.value.timer.accumulatedMs
        clock.advanceMillis(1_000)
        controller.dispatch(SlideIntent.Tick)
        assertEquals(frozenAccumulated, controller.state.value.timer.accumulatedMs)
        controller.dispatch(SlideIntent.TimerPauseToggle) // resume

        // Temporarily target 30 s and reset; the next 32 ticks accrue overtime.
        controller.dispatch(
            SlideIntent.UpdateSettings(controller.state.value.settings.copy(timerTargetSeconds = OVERTIME_TARGET_SECONDS)),
        )
        wiring.debouncer.flushAll()
        controller.dispatch(SlideIntent.ResetPageTimer)
        val windowStart = tick + 1
        val assertTick = tick + OVERTIME_WINDOW_TICKS
        val restoreTick = assertTick + 1
        if (restoreTick <= TICKS) {
            navSkipTicks.addAll(windowStart..assertTick)
            overtimeAssertTicks.add(assertTick)
            overtimeRestoreAt = restoreTick
        }
        log("checkpoint:$tick:pause-reset-target30")
    }

    private fun restoreOvertime() {
        controller.dispatch(
            SlideIntent.UpdateSettings(
                controller.state.value.settings.copy(timerTargetSeconds = DEFAULT_TARGET_SECONDS),
            ),
        )
        wiring.debouncer.flushAll()
        controller.dispatch(SlideIntent.ResetPageTimer)
        overtimeRestoreAt = -1
        log("overtime-restore:target60")
    }

    private fun forceStopReload(tick: Int, reloadNumber: Int) {
        // Hard force-stop semantics: discard controller and stores without a
        // graceful OnStop flush; per-action resume/bookmark/dwell writes are
        // already atomic on disk. Rebuild the whole wiring over the same dir.
        val expectedResume = wiring.resume.load(primarySha)
            ?: controller.state.value.currentIndex
        val expectedBookmarks = wiring.bookmarks.load(primarySha)
        val libraryRows = wiring.library.list().size
        forceStopReloads++
        wiring = buildWiring()
        controller = wiring.controller
        controller.bootstrap()
        controller.dispatch(SlideIntent.OpenDeck(primarySha))
        val prompt = controller.state.value.resumePromptPage
        assertEquals("reload $reloadNumber at tick $tick resume prompt", expectedResume, prompt)
        controller.dispatch(SlideIntent.ResumeAt(expectedResume))
        assertEquals(Phase.DECK, controller.state.value.phase)
        assertEquals(expectedBookmarks, controller.state.value.bookmarks)
        assertEquals(libraryRows, wiring.library.list().size)

        val settingsSnapshot = controller.state.value.settings
        wiring.settings.save(settingsSnapshot)
        assertEquals(settingsSnapshot.normalized(),
            SettingsStore(wiring.json, clock, debouncer = null).load())
        roundTrips++
        log("force-reload:$reloadNumber:resume:$expectedResume")
    }

    private fun truncateNotesMain() {
        flushPersistence()
        val main = File(wiring.json.notesDir, "$primarySha.json")
        assertTrue("notes main must exist before truncation", main.isFile)
        main.writeText("BROKEN-TRUNCATED-NOTES-{")
        val detailed = wiring.json.readWithRecoveryDetailed(wiring.json.notesDir, primarySha)
        assertEquals(RecoveryOutcome.BACKUP, detailed?.outcome)
        val result = NotesStore(wiring.json, clock, ManualDebouncer()).loadDetailed(primarySha)
        assertTrue("valid .bak notes must be recovered", result.recoveredFromBackup)
        assertTrue("recovered notes must be non-empty", result.notes.isNotEmpty())
        recoveryBackups++
        log("notes-truncate:bak-recovery:${result.notes.size}pages")
    }

    private fun corruptNotesBoth() {
        flushPersistence()
        val main = File(wiring.json.notesDir, "$primarySha.json")
        val backup = File(wiring.json.notesDir, "$primarySha.json.bak")
        main.writeText("CORRUPT-MAIN-{not-json")
        backup.writeText("CORRUPT-BAK-{not-json")
        val fresh = NotesStore(wiring.json, clock, ManualDebouncer())
        val result = fresh.loadDetailed(primarySha)
        assertTrue("double corruption must quarantine", result.quarantined)
        assertTrue("quarantined start must be empty", result.notes.isEmpty())
        val quarantineFiles = wiring.json.notesDir.listFiles { file -> file.name.contains(".corrupt-") }
            ?.toList().orEmpty()
        assertTrue("expected .corrupt-* isolation files, got ${quarantineFiles.map { it.name }}",
            quarantineFiles.size >= 1)
        quarantineEvents++
        log("notes-double-bad:quarantine:${quarantineFiles.size}")
    }

    private fun finishWithClearAll() {
        controller.dispatch(SlideIntent.ClearAllData)
        log("clear-request")
        assertEquals(ConfirmRequest.ClearAllData, controller.state.value.confirm)
        controller.dispatch(SlideIntent.Confirm)
        clearAllCount++
        assertEquals(Phase.HOME, controller.state.value.phase)
        assertEquals(null, controller.state.value.deck)
        assertEquals(0L, ledger.pageUsedBytes)
        assertEquals(0L, ledger.thumbUsedBytes)
        val rebuiltRoot = root.listFiles()?.map { it.name }?.sorted() ?: emptyList()
        assertEquals(KIND_DIRS.sorted(), rebuiltRoot)
        KIND_DIRS.forEach { name ->
            val dir = File(root, name)
            assertTrue("kind dir $name must be empty after clear",
                dir.isDirectory && (dir.listFiles()?.isEmpty() == true))
        }
        log("clear-confirmed:empty-root")
    }

    private fun buildCountsKey(): String = listOf(
        TICKS, navigationMoves, notesChanges, pointerMoves, toolCycles, colorRounds, radiusRounds,
        bookmarkToggles, veilToggles, w2Cycles, settingsOpenCycles, languageSwitches, roundTrips,
        forceStopReloads, clearAllCount, badSources, recoveryBackups, quarantineEvents,
        maxBookmarkSize, ledger.peakPageBytes, ledger.peakThumbBytes, ledger.renderCount, ledger.openCount,
    ).joinToString("|")
}

// ----------------------------------------------------------------------
// Test doubles / helpers (file-private)
// ----------------------------------------------------------------------

private data class SoakFixture(
    val id: String,
    val name: String,
    val pages: Int,
    val sha: String,
    val bytes: ByteArray,
    val file: File,
)

private class Wiring(
    val json: JsonAtomicStore,
    val library: DeckLibrary,
    val settings: SettingsStore,
    val notes: NotesStore,
    val bookmarks: BookmarkStore,
    val resume: ResumeStore,
    val dwell: DwellStatsStore,
    val dataClear: SlidespaceDataClear,
    val renderer: FakePdfDeckRenderer,
    val importer: DeckImporter,
    val debouncer: ManualDebouncer,
    val controller: SlideController,
)

/** ImportPort adapter over the REAL [DeckImporter] for controller-driven imports. */
private class SoakImportAdapter(
    private val importer: DeckImporter,
    private val sourceBytes: Map<String, ByteArray>,
) : ImportPort {
    override fun importPdf(
        source: AppUriSource,
        onProgress: (done: Int, total: Int) -> Unit,
    ): PortsImportOutcome {
        val key = when (source) {
            is AppUriSource.OneShot -> source.uri
            AppUriSource.AssetSample -> "fx-deck-6"
            is AppUriSource.SafDoc -> source.uri
            is AppUriSource.SafTreeChild -> source.uri
        }
        val bytes = sourceBytes[key]
            ?: error("soak adapter has no fixture bytes for source key $key")
        val outcome = importer.importPdf(
            source = ImportUriSource.OneShot("soak-adapter-$key"),
            openStream = { ByteArrayInputStream(bytes) },
            displayName = "soak-adapter-$key.pdf",
            onProgress = onProgress,
        )
        return PortsImportOutcome(
            deck = outcome.deck,
            canonicalFile = outcome.canonicalFile,
            failureReasonKey = outcome.report.badFiles.firstOrNull()?.reasonKey,
        )
    }
}

/**
 * Counting renderer + page counter with a byte ledger modelling the production
 * PageCache budgets. Callbacks complete immediately with the requested version;
 * stale-version dropping is covered by SlideControllerTest.
 */
private class FakePdfDeckRenderer(
    private val ledger: SoakCacheLedger,
    private val pageCountsBySha: Map<String, Int>,
    private val badShas: Set<String>,
) : PageRendererPort, PdfPageCounter {

    var openCount: Int = 0
        private set
    var closeCount: Int = 0
        private set
    var clearCacheCount: Int = 0
        private set

    override fun countPdf(file: File): Int {
        ledger.noteOpen()
        val sha = file.name.removeSuffix(".pdf")
        if (sha in badShas) throw IllegalStateException("FakePdfDeckRenderer: cannot open bad fixture $sha")
        return pageCountsBySha[sha] ?: DEFAULT_PAGE_COUNT
    }

    override fun openDeck(file: File?, sha: String): Int {
        openCount++
        ledger.noteOpen()
        return pageCountsBySha[sha] ?: PRIMARY_PAGES
    }

    override fun requestPage(
        sha: String,
        index: Int,
        physWidthPx: Int,
        wantThumb: Boolean,
        version: Long,
        callback: PageResultCallback,
    ) {
        val widthPx: Int
        val heightPx: Int
        val bytes: Long
        if (wantThumb) {
            widthPx = THUMB_WIDTH_PX
            heightPx = THUMB_HEIGHT_PX
            bytes = widthPx.toLong() * heightPx * 4L
            ledger.record("thumb:$sha:$index", bytes, thumb = true)
        } else {
            widthPx = PAGE_WIDTH_PX
            heightPx = PAGE_HEIGHT_PX
            bytes = widthPx.toLong() * heightPx * 4L
            ledger.record("page:$sha:$index", bytes, thumb = false)
        }
        callback.onReady(index, version, "fake-token-$index-$version", widthPx, heightPx)
    }

    override fun closeDeck() {
        closeCount++
    }

    override fun clearCache() {
        clearCacheCount++
        ledger.clearCurrent()
    }
}

/** Byte-bounded LRU ledger with peaks; mirrors PageCache 48/16 MiB budgets. */
private class SoakCacheLedger {
    private val pageEntries = LinkedHashMap<String, Long>(16, 0.75f, true)
    private val thumbEntries = LinkedHashMap<String, Long>(16, 0.75f, true)

    var pageUsedBytes: Long = 0L
        private set
    var thumbUsedBytes: Long = 0L
        private set
    var peakPageBytes: Long = 0L
        private set
    var peakThumbBytes: Long = 0L
        private set
    var renderCount: Int = 0
        private set
    var openCount: Int = 0
        private set

    fun noteOpen() {
        openCount++
    }

    fun record(key: String, bytes: Long, thumb: Boolean) {
        renderCount++
        val entries = if (thumb) thumbEntries else pageEntries
        val limit = if (thumb) THUMB_BUDGET else PAGE_BUDGET
        entries[key] = bytes
        var sum = entries.values.sum()
        while (sum > limit && entries.isNotEmpty()) {
            val eldest = entries.keys.first()
            sum -= entries.remove(eldest) ?: 0L
        }
        if (thumb) {
            thumbUsedBytes = sum
            peakThumbBytes = maxOf(peakThumbBytes, sum)
        } else {
            pageUsedBytes = sum
            peakPageBytes = maxOf(peakPageBytes, sum)
        }
    }

    fun clearCurrent() {
        pageEntries.clear()
        thumbEntries.clear()
        pageUsedBytes = 0L
        thumbUsedBytes = 0L
    }
}

private data class SoakOutcome(
    val ticks: Int,
    val actionLogHash: String,
    val actionLog: List<String>,
    val navigationMoves: Int,
    val notesChanges: Int,
    val pointerMoves: Int,
    val toolCycles: Int,
    val toolsSeen: Set<PointerTool>,
    val colorRounds: Int,
    val radiusRounds: Int,
    val bookmarkToggles: Int,
    val veilToggles: Int,
    val w2Cycles: Int,
    val settingsOpenCycles: Int,
    val languageSwitches: Int,
    val roundTrips: Int,
    val forceStopReloads: Int,
    val clearAllCount: Int,
    val badSources: Int,
    val recoveryBackups: Int,
    val quarantineEvents: Int,
    val maxBookmarkSize: Int,
    val ledger: SoakCacheLedger,
    val countsKey: String,
)

// ----------------------------------------------------------------------
// File-private constants and deterministic helpers
// ----------------------------------------------------------------------

private const val TICKS: Int = 2700
private const val T0_MS: Long = 1_764_800_000_000L // fixed deterministic 2026-12-04 epoch base
private const val NANOS_PER_MS: Long = 1_000_000L

private const val PRIMARY_PAGES: Int = 24
private const val DEFAULT_PAGE_COUNT: Int = 12
private const val DEFAULT_TARGET_SECONDS: Int = 60
private const val OVERTIME_TARGET_SECONDS: Int = 30
private const val OVERTIME_WINDOW_TICKS: Int = 32

private const val PAGE_BUDGET: Long = 48L * 1024 * 1024
private const val THUMB_BUDGET: Long = 16L * 1024 * 1024
private const val PAGE_WIDTH_PX: Int = 1280
private const val PAGE_HEIGHT_PX: Int = 720
private const val THUMB_WIDTH_PX: Int = 320
private const val THUMB_HEIGHT_PX: Int = 180

private const val CHURN_ATTEMPTS: Int = 80
private const val BAD_SOURCE_RATE: Double = 0.05
private const val CHURN_BAD_EVERY: Int = 20
private const val CHURN_BAD_OFFSET: Int = 7
private const val THUMB_POOL_SIZE: Int = 6

private const val CHECKPOINT_EVERY: Int = 300
private val RELOAD_TICKS: Set<Int> = setOf(900, 1800, 2400)
private const val NOTES_TRUNCATE_TICK: Int = 1150
private const val NOTES_DOUBLE_BAD_TICK: Int = 1650

private const val COLOR_CADENCE: Int = 130
private const val COLOR_OFFSET: Int = 70
private const val RADIUS_CADENCE: Int = 130
private const val RADIUS_OFFSET: Int = 95
private const val W2_CADENCE: Int = 50
private const val W2_OFFSET: Int = 12
private const val SETTINGS_CADENCE: Int = 80
private const val SETTINGS_OFFSET: Int = 22
private const val LANGUAGE_CADENCE: Int = 110
private const val LANGUAGE_OFFSET: Int = 33

private val KIND_DIRS: List<String> = listOf("decks", "notes", "bookmarks", "resume", "dwell")

private val TOOL_CYCLE: List<PointerTool> =
    listOf(PointerTool.NONE, PointerTool.LASER, PointerTool.SPOTLIGHT)
private val LASER_COLORS: LongArray = longArrayOf(0xFF12B5ACL, 0xFFD24B5EL, 0xFFB97E1FL)
private val SPOT_RADII: List<Double> = listOf(0.14, 0.195, 0.25)
private val POINTER_POSITIONS: List<NormalizedPoint> = listOf(
    NormalizedPoint.CENTER,
    NormalizedPoint(0.0, 0.0),
    NormalizedPoint(1.0, 0.0),
    NormalizedPoint(0.0, 1.0),
    NormalizedPoint(1.0, 1.0),
    NormalizedPoint(1.7, -0.4),
    NormalizedPoint(-0.3, 1.4),
    NormalizedPoint(0.37, 0.63),
)

private val NOTE_LIBRARY: List<String> = (0 until 48).map { index ->
    if (index % 2 == 0) {
        "中文备注第 ${index + 1} 段：回顾上一节的关键结论，注意第 ${(index % 24) + 1} 行的数据。\n" +
            "第二行：强调 W1 观众窗与 W2 演讲者窗同次状态更新、全程离线。"
    } else {
        "English note ${index + 1}: recap the previous conclusion and watch line ${(index % 24) + 1}.\n" +
            "Second line: W1 audience and W2 presenter share one state flow and stay offline."
    }
}

private fun deterministicFixtureBytes(seed: Long, pages: Int, index: Int): ByteArray {
    val random = Random(seed)
    val payload = ByteArray(4096 + pages * 128)
    random.nextBytes(payload)
    val header = "%PDF-SOAK-FIXTURE index=$index pages=$pages seed=$seed\n".toByteArray(Charsets.US_ASCII)
    return header + payload
}

private fun sha256Hex(bytes: ByteArray): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
    val chars = CharArray(digest.size * 2)
    val hex = "0123456789abcdef"
    digest.forEachIndexed { i, byte ->
        val value = byte.toInt() and 0xFF
        chars[i * 2] = hex[value shr 4]
        chars[i * 2 + 1] = hex[value and 0x0F]
    }
    return String(chars)
}
