package io.github.boulea7.slidespace.app

import io.github.boulea7.slidespace.app.ports.Debouncer
import io.github.boulea7.slidespace.app.ports.ImportOutcome
import io.github.boulea7.slidespace.app.ports.PageResultCallback
import io.github.boulea7.slidespace.app.ports.SlidePortsBundle
import io.github.boulea7.slidespace.domain.Clock
import io.github.boulea7.slidespace.domain.DwellTimer
import io.github.boulea7.slidespace.domain.NormalizedPoint
import io.github.boulea7.slidespace.domain.SlideDeck
import io.github.boulea7.slidespace.domain.TimerSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.util.concurrent.Executor

/**
 * The single SlideSpace controller (SPEC section 5.4): one process-wide
 * [StateFlow] of [SlideState], one [dispatch] entry for the closed
 * [SlideIntent] set, and the only place page index, dwell accounting, resume
 * position and render versions are coordinated.
 *
 * Threading contract (SPEC 5.3):
 * - [dispatch] and [reduce] run on the main/UI thread; [reduce] is a pure
 *   function of `(state, intent)` and never touches ports or the clock.
 * - Store/import/file work is submitted to the injected single-thread
 *   [ioExecutor] (`slidespace-io` in production).
 * - Renderer callbacks hop to [mainExecutor] before touching the state flow.
 *
 * The controller core only depends on JDK + Kotlin + the project's pure
 * domain types and port interfaces, so [io.github.boulea7.slidespace.app.SlideControllerTest]
 * runs on the plain JVM with a fake clock, in-memory ports and an immediate
 * fake renderer.
 */
class SlideController(
    private val clock: Clock,
    private val ports: SlidePortsBundle,
    private val ioExecutor: Executor,
    private val mainExecutor: Executor,
    private val debouncer: Debouncer,
) {

    private val _state = MutableStateFlow(SlideState())

    /** Read-only single source of truth for W1, W2 and the Settings subwindow. */
    val state: StateFlow<SlideState> = _state.asStateFlow()

    // Per-deck session accounting (touched only on the dispatch/main thread).
    private var openDeckSha: String? = null
    private var renderVersion: Long = 0L
    private var dwellTimer: DwellTimer = DwellTimer(clock)
    private val dwellPerPage = LinkedHashMap<Int, Long>()
    private val deckNotes = LinkedHashMap<Int, String>()

    /**
     * Dispatch one intent: first apply the pure [reduce] to the state flow,
     * then run the intent's side effects against the ports/executors. The
     * `before` snapshot is passed to side effects so page-change settlement can
     * see the previous index even though the flow already holds the new one.
     */
    fun dispatch(intent: SlideIntent) {
        val before = _state.value
        _state.update { current -> reduce(current, intent) }
        val after = _state.value
        runSideEffects(intent, before, after)
    }

    /**
     * Bootstrap load of global settings and the deck library on the IO
     * executor. The first frame renders the default HOME state without
     * waiting for disk (SPEC 5.2 rule 1); the platform Application calls this
     * once after constructing the controller.
     */
    fun bootstrap() {
        ioExecutor.execute {
            val settings = runCatching { ports.settings.load() }
                .getOrDefault(SlideSettings())
                .normalized()
            val decks = runCatching { ports.library.list() }.getOrDefault(emptyList())
            mainExecutor.execute {
                _state.update {
                    it.copy(
                        settings = settings,
                        language = settings.language,
                        onboardingDone = settings.onboardingDone,
                        decks = decks.sortedByDescending { summary -> summary.lastOpenedAtEpochMs },
                    )
                }
            }
        }
    }

    /**
     * Back priority (SPEC 4.2 / task contract): modal confirm -> resume prompt
     * -> settings subwindow -> presenter window -> nothing handled. Returns
     * true when the back action was consumed.
     */
    fun handleBack(): Boolean {
        val current = _state.value
        return when {
            current.confirm != null -> {
                dispatch(SlideIntent.CancelConfirm)
                true
            }
            current.resumePromptPage != null -> {
                // The prompt is dismissed; page 0 is already rendered behind it.
                _state.update { it.copy(resumePromptPage = null) }
                true
            }
            current.settingsOpen -> {
                dispatch(SlideIntent.SetSettingsOpen(false))
                true
            }
            current.presenterOpen -> {
                dispatch(SlideIntent.SetPresenterOpen(false))
                true
            }
            else -> false
        }
    }

    // ------------------------------------------------------------------
    // Pure reduction
    // ------------------------------------------------------------------

    /**
     * Pure state transition. No port, clock, executor or mutable session
     * state is read or written; the same inputs always yield the same output.
     * Visible internally so tests can exercise the reducer directly.
     */
    internal fun reduce(s: SlideState, intent: SlideIntent): SlideState = when (intent) {
        is SlideIntent.OpenPdf,
        SlideIntent.OpenSample,
        is SlideIntent.OpenDeck ->
            s.copy(
                phase = Phase.IMPORTING,
                importProgress = ImportProgress(done = 0, total = 0),
                banner = null,
                confirm = null,
            )

        is SlideIntent.Flip -> reduceFlip(s, intent.delta)

        is SlideIntent.JumpTo -> reduceJump(s, intent.index)

        is SlideIntent.NotesChanged ->
            s.copy(notesDraft = intent.text)

        // Timestamp stamping is a side effect (clock); the reducer keeps state.
        SlideIntent.SaveNotesNow -> s

        SlideIntent.TimerPauseToggle ->
            if (s.deck == null) {
                s
            } else {
                s.copy(timer = s.timer.copy(running = !s.timer.running))
            }

        SlideIntent.ResetPageTimer ->
            if (s.deck == null) s else s.copy(timer = s.timer.copy(accumulatedMs = 0L))

        SlideIntent.Tick -> s

        SlideIntent.ToggleBookmark -> {
            if (s.deck == null) {
                s
            } else {
                val next = s.bookmarks.toMutableSet()
                if (!next.add(s.currentIndex)) next.remove(s.currentIndex)
                s.copy(bookmarks = next)
            }
        }

        is SlideIntent.ToggleBookmarkAt -> reduceToggleBookmarkAt(s, intent.index)

        // S13: Home returns to the library but keeps the whole deck session
        // (deck/currentIndex/bookmarks/pageStates/renderer) alive; the next
        // OpenDeck of the same hash reuses openDeckSession and the renderer's
        // openDeck closes the previous PDF internally first.
        SlideIntent.GoHome -> s.copy(phase = Phase.HOME)

        SlideIntent.ToggleBlankVeil -> s.copy(blankVeil = !s.blankVeil)

        is SlideIntent.SetPointerTool -> s.copy(pointerTool = intent.tool)

        is SlideIntent.MovePointer ->
            s.copy(laserPoint = intent.point?.let { NormalizedPoint.clamped(it.x, it.y) })

        is SlideIntent.UpdateSettings -> {
            val normalized = intent.settings.normalized()
            s.copy(
                settings = normalized,
                language = normalized.language,
                onboardingDone = normalized.onboardingDone,
            )
        }

        is SlideIntent.SetLanguage -> {
            val normalized = s.settings.copy(language = intent.language).normalized()
            s.copy(language = intent.language, settings = normalized)
        }

        SlideIntent.ToggleSubtitle -> {
            val visible = !s.subtitleVisible
            s.copy(
                subtitleVisible = visible,
                settings = s.settings.copy(subtitleEnabled = visible),
            )
        }

        is SlideIntent.SetPresenterOpen -> s.copy(presenterOpen = intent.open)

        is SlideIntent.SetSettingsOpen -> s.copy(settingsOpen = intent.open)

        is SlideIntent.ResumeAt -> reduceResumeAt(s, intent.index)

        SlideIntent.StartFromFirst ->
            if (s.deck == null) {
                s
            } else {
                s.copy(
                    resumePromptPage = null,
                    pageStates = s.pageStates + (0 to PageLoad.Loading),
                )
            }

        is SlideIntent.DeleteDeck ->
            s.copy(confirm = ConfirmRequest.DeleteDeck(intent.hash))

        SlideIntent.ClearAllData ->
            s.copy(confirm = ConfirmRequest.ClearAllData)

        SlideIntent.DismissBanner -> s.copy(banner = null)

        SlideIntent.Confirm -> reduceConfirm(s)

        SlideIntent.CancelConfirm -> s.copy(confirm = null)

        SlideIntent.OnStop -> s
    }

    private fun reduceFlip(s: SlideState, delta: Int): SlideState {
        val deck = s.deck ?: return s
        if (delta == 0) return s
        val target = (s.currentIndex + delta).coerceIn(0, deck.pageCount - 1)
        if (target == s.currentIndex) return s
        return pageTransitionCopy(s, target)
    }

    private fun reduceJump(s: SlideState, index: Int): SlideState {
        val deck = s.deck ?: return s
        // Out-of-range jumps are rejected outright (state unchanged).
        if (index !in 0 until deck.pageCount) return s
        if (index == s.currentIndex) return s
        return pageTransitionCopy(s, index)
    }

    private fun reduceResumeAt(s: SlideState, index: Int): SlideState {
        val deck = s.deck ?: return s
        if (index !in 0 until deck.pageCount) {
            // Invalid remembered page: just dismiss the prompt, stay at page 0.
            return s.copy(resumePromptPage = null)
        }
        if (index == s.currentIndex) {
            return s.copy(resumePromptPage = null)
        }
        return pageTransitionCopy(s, index).copy(resumePromptPage = null)
    }

    /**
     * Toggle a bookmark on an arbitrary 0-based [index] (S11 panel). A missing
     * deck or an out-of-range index leaves state unchanged; the current page
     * index is never touched by panel edits.
     */
    private fun reduceToggleBookmarkAt(s: SlideState, index: Int): SlideState {
        val deck = s.deck ?: return s
        if (index !in 0 until deck.pageCount) return s
        val next = s.bookmarks.toMutableSet()
        if (!next.add(index)) next.remove(index)
        return s.copy(bookmarks = next)
    }

    private fun pageTransitionCopy(s: SlideState, target: Int): SlideState = s.copy(
        currentIndex = target,
        timer = TimerSnapshot(pageIndex = target, accumulatedMs = 0L, running = true),
        notesDraft = deckNotes[target] ?: "",
        notesSavedAtMs = null,
        pageStates = s.pageStates + (target to PageLoad.Loading),
    )

    private fun reduceConfirm(s: SlideState): SlideState = when (s.confirm) {
        is ConfirmRequest.ClearAllData ->
            // Full reset to the default HOME state; settings are wiped with the
            // data root by DataClearPort.clearAll().
            SlideState()

        is ConfirmRequest.DeleteDeck -> {
            val hash = (s.confirm as ConfirmRequest.DeleteDeck).hash
            val remaining = s.decks.filterNot { it.id == hash }
            if (s.deck?.id == hash) {
                // Deleting the open deck returns to HOME but keeps global settings.
                SlideState().copy(
                    settings = s.settings,
                    language = s.language,
                    onboardingDone = s.settings.onboardingDone,
                    decks = remaining,
                )
            } else {
                s.copy(decks = remaining, confirm = null)
            }
        }

        null -> s
    }

    // ------------------------------------------------------------------
    // Side effects
    // ------------------------------------------------------------------

    private fun runSideEffects(intent: SlideIntent, before: SlideState, after: SlideState) {
        when (intent) {
            is SlideIntent.OpenPdf -> startImport(intent.source)
            SlideIntent.OpenSample -> startImport(UriSource.AssetSample)
            is SlideIntent.OpenDeck -> openDeckFromLibrary(intent.hash)

            is SlideIntent.Flip ->
                if (after.deck != null && after.currentIndex != before.currentIndex) {
                    performPageChange(before.currentIndex, after.currentIndex)
                }

            is SlideIntent.JumpTo ->
                if (after.deck != null && after.currentIndex != before.currentIndex) {
                    performPageChange(before.currentIndex, after.currentIndex)
                }

            is SlideIntent.ResumeAt ->
                if (after.deck != null && after.currentIndex != before.currentIndex) {
                    performPageChange(before.currentIndex, after.currentIndex)
                }

            SlideIntent.StartFromFirst ->
                if (after.deck != null) requestPageRender(requireSha(), 0)

            is SlideIntent.NotesChanged -> {
                val sha = openDeckSha
                if (sha != null) {
                    deckNotes[after.currentIndex] = intent.text
                    ports.notes.saveDebounced(sha, after.currentIndex, intent.text)
                }
            }

            SlideIntent.SaveNotesNow -> saveNotesNow()

            SlideIntent.TimerPauseToggle -> reconcileTimerPause(after)
            SlideIntent.ResetPageTimer -> {
                dwellTimer.resetCurrentSegment()
                publishTimerSnapshot()
            }
            SlideIntent.Tick -> publishTimerSnapshot()

            SlideIntent.ToggleBookmark -> persistBookmarks(after)

            is SlideIntent.ToggleBookmarkAt -> persistBookmarks(after)

            is SlideIntent.UpdateSettings -> scheduleSettingsSave(after.settings)
            is SlideIntent.SetLanguage -> scheduleSettingsSave(after.settings)
            SlideIntent.ToggleSubtitle -> Unit // flag-only; settings already in state

            is SlideIntent.SetPointerTool,
            is SlideIntent.MovePointer,
            is SlideIntent.SetPresenterOpen,
            is SlideIntent.SetSettingsOpen,
            SlideIntent.ToggleBlankVeil,
            SlideIntent.GoHome,
            SlideIntent.DismissBanner,
            SlideIntent.CancelConfirm -> Unit // pure flag/state transitions

            is SlideIntent.DeleteDeck,
            SlideIntent.ClearAllData -> Unit // only opens the confirm request

            SlideIntent.Confirm -> executeConfirm(before)

            SlideIntent.OnStop -> onStop()
        }
    }

    private fun startImport(source: UriSource) {
        ioExecutor.execute {
            val outcome = try {
                ports.import.importPdf(source) { done, total ->
                    mainExecutor.execute {
                        _state.update { it.copy(importProgress = ImportProgress(done, total)) }
                    }
                }
            } catch (t: Throwable) {
                mainExecutor.execute {
                    _state.update {
                        it.copy(
                            phase = Phase.HOME,
                            importProgress = null,
                            banner = StatusBanner(
                                key = IMPORT_FAILED_KEY,
                                params = mapOf("source" to source.toString()),
                                epoch = clock.currentTimeMillis(),
                            ),
                        )
                    }
                }
                return@execute
            }
            mainExecutor.execute { openImportedDeck(outcome) }
        }
    }

    private fun openImportedDeck(outcome: ImportOutcome) {
        val deck = outcome.deck
        if (deck == null) {
            // The importer classified the source as a bad file (corrupt /
            // encrypted / unreadable PDF): publish the bilingual reason banner
            // and return to HOME. No library row was written by the importer.
            val reasonKey = outcome.failureReasonKey ?: PDF_OPEN_FAILED_KEY
            _state.update {
                it.copy(
                    phase = Phase.HOME,
                    importProgress = null,
                    banner = StatusBanner(
                        key = reasonKey,
                        params = emptyMap(),
                        epoch = clock.currentTimeMillis(),
                    ),
                )
            }
            return
        }
        val now = clock.currentTimeMillis()
        val summary = DeckSummary(
            id = deck.id,
            kind = deck.kind,
            sourceName = deck.sourceName,
            sizeBytes = deck.sizeBytes,
            pageCount = deck.pageCount,
            importedAtEpochMs = now,
            lastOpenedAtEpochMs = now,
            uriKind = deck.uriKind,
        )
        ioExecutor.execute { ports.library.upsert(summary) }
        openDeckSession(deck, outcome.canonicalFile, summary)
    }

    private fun openDeckFromLibrary(hash: String) {
        ioExecutor.execute {
            val summary = runCatching { ports.library.list() }
                .getOrDefault(emptyList())
                .firstOrNull { it.id == hash }
            mainExecutor.execute {
                if (summary == null) {
                    _state.update {
                        it.copy(
                            phase = Phase.HOME,
                            importProgress = null,
                            banner = StatusBanner(
                                key = DECK_NOT_FOUND_KEY,
                                params = mapOf("hash" to hash),
                                epoch = clock.currentTimeMillis(),
                            ),
                        )
                    }
                    return@execute
                }
                ioExecutor.execute {
                    ports.library.upsert(summary.copy(lastOpenedAtEpochMs = clock.currentTimeMillis()))
                }
                openDeckSession(summary.toDeck(), file = null, summary = summary)
            }
        }
    }

    /**
     * Open a deck session: reset per-deck accounting, open the renderer, load
     * the four JSON kinds on IO, then publish DECK state and render page 0.
     * A valid resume record sets [SlideState.resumePromptPage] while page 0 is
     * rendered first (SPEC S12 / task WP3 contract).
     */
    private fun openDeckSession(deck: SlideDeck, file: File?, summary: DeckSummary?) {
        val sha = deck.id
        openDeckSha = sha
        renderVersion = 0L
        dwellPerPage.clear()
        deckNotes.clear()
        dwellTimer = DwellTimer(clock)

        val rendererPageCount = runCatching { ports.renderer.openDeck(file, sha) }.getOrDefault(0)
        val pageCount = if (rendererPageCount > 0) {
            deck.pageCount.coerceAtMost(rendererPageCount)
        } else {
            deck.pageCount
        }

        ioExecutor.execute {
            val resumePage = runCatching { ports.resume.load(sha) }.getOrNull()
            val bookmarks = runCatching { ports.bookmarks.load(sha) }.getOrDefault(emptySet())
            val notes = runCatching { ports.notes.load(sha) }.getOrDefault(emptyMap())
            val dwell = runCatching { ports.dwell.load(sha) }
                .getOrDefault(io.github.boulea7.slidespace.app.ports.DwellStats())
            mainExecutor.execute {
                dwellPerPage.putAll(dwell.perPageMs)
                deckNotes.putAll(notes)
                dwellTimer.enterPage(0)
                val validResume = resumePage?.takeIf { it in 0 until pageCount }
                _state.update { st ->
                    val decks = if (summary != null && st.decks.none { it.id == deck.id }) {
                        st.decks + summary
                    } else {
                        st.decks
                    }
                    st.copy(
                        phase = Phase.DECK,
                        deck = deck,
                        currentIndex = 0,
                        pageStates = mapOf(0 to PageLoad.Loading),
                        bookmarks = bookmarks,
                        notesDraft = notes[0] ?: "",
                        notesSavedAtMs = null,
                        resumePromptPage = validResume,
                        timer = dwellTimer.snapshot(),
                        importProgress = null,
                        banner = null,
                        confirm = null,
                        decks = decks,
                    )
                }
                requestPageRender(sha, 0)
            }
        }
    }

    /**
     * Page-change pipeline (task WP3 invariant): settle the previous page's
     * dwell into the per-sha map and persist it, persist the new resume page,
     * re-anchor the dwell timer, refresh the timer snapshot and request the
     * new page with a fresh render version.
     */
    private fun performPageChange(oldIndex: Int, newIndex: Int) {
        val sha = openDeckSha ?: return

        dwellTimer.settleInto(dwellPerPage, oldIndex)
        val perPageSnapshot = LinkedHashMap(dwellPerPage)
        val totalMs = perPageSnapshot.values.sum()
        ioExecutor.execute { ports.dwell.save(sha, perPageSnapshot, totalMs) }

        val resumeTs = clock.currentTimeMillis()
        ioExecutor.execute { ports.resume.save(sha, newIndex, resumeTs) }

        dwellTimer.enterPage(newIndex)
        publishTimerSnapshot()
        requestPageRender(sha, newIndex)
    }

    private fun requestPageRender(sha: String, index: Int) {
        val version = ++renderVersion
        val callback = object : PageResultCallback {
            override fun onReady(index: Int, version: Long, token: Any, widthPx: Int, heightPx: Int) {
                mainExecutor.execute {
                    // Stale versions (a newer page request superseded this one)
                    // are never published; the renderer cache still holds them.
                    if (version != renderVersion) return@execute
                    _state.update { st ->
                        if (st.deck?.id != sha) return@update st
                        st.copy(pageStates = st.pageStates + (index to PageLoad.Ready(token, widthPx, heightPx)))
                    }
                }
            }

            override fun onFailed(index: Int, version: Long) {
                mainExecutor.execute {
                    if (version != renderVersion) return@execute
                    _state.update { st ->
                        if (st.deck?.id != sha) return@update st
                        st.copy(pageStates = st.pageStates + (index to PageLoad.Failed))
                    }
                }
            }
        }
        ports.renderer.requestPage(
            sha = sha,
            index = index,
            physWidthPx = DEFAULT_PAGE_PHYSICAL_WIDTH_PX,
            wantThumb = false,
            version = version,
            callback = callback,
        )
    }

    private fun saveNotesNow() {
        _state.update { it.copy(notesSavedAtMs = clock.currentTimeMillis()) }
        // Drain controller-coalesced actions (e.g. settings) and the notes
        // port's own 500 ms coalescer, then force the notes store to flush.
        debouncer.flushAll()
        ports.notes.flush()
    }

    private fun reconcileTimerPause(after: SlideState) {
        if (after.deck == null) return
        if (after.timer.running) {
            dwellTimer.resume()
        } else {
            dwellTimer.pause()
        }
        publishTimerSnapshot()
    }

    private fun publishTimerSnapshot() {
        val snapshot = dwellTimer.snapshot()
        val targetSeconds = _state.value.settings.timerTargetSeconds
        _state.update { it.copy(timer = snapshot.copy(overtimeSec = snapshot.overtimeSeconds(targetSeconds))) }
    }

    private fun persistBookmarks(after: SlideState) {
        val sha = openDeckSha ?: return
        val pages = after.bookmarks
        ioExecutor.execute { ports.bookmarks.save(sha, pages) }
    }

    private fun scheduleSettingsSave(settings: SlideSettings) {
        debouncer.schedule(SETTINGS_DEBOUNCE_KEY, SETTINGS_DEBOUNCE_MS) {
            ioExecutor.execute { ports.settings.save(settings) }
        }
    }

    private fun executeConfirm(before: SlideState) {
        when (before.confirm) {
            is ConfirmRequest.ClearAllData -> {
                ioExecutor.execute {
                    ports.dataClear.clearAll()
                    runCatching { ports.renderer.clearCache() }
                    runCatching { ports.renderer.closeDeck() }
                }
                resetSessionAccounting()
            }

            is ConfirmRequest.DeleteDeck -> {
                val hash = before.confirm.hash
                val wasOpen = before.deck?.id == hash
                ioExecutor.execute {
                    ports.dataClear.deleteDeckData(hash)
                    ports.library.remove(hash)
                    if (wasOpen) runCatching { ports.renderer.closeDeck() }
                }
                if (wasOpen) resetSessionAccounting()
            }

            null -> Unit
        }
    }

    private fun onStop() {
        val sha = openDeckSha
        val current = _state.value
        if (sha != null && current.deck != null) {
            // Settle the live current page segment before forcing persistence.
            dwellTimer.settleInto(dwellPerPage, dwellTimer.currentPageIndex())
            val perPage = LinkedHashMap(dwellPerPage)
            val totalMs = perPage.values.sum()
            val resumeIndex = current.currentIndex
            val resumeTs = clock.currentTimeMillis()
            val settings = current.settings.normalized()
            ioExecutor.execute { ports.dwell.save(sha, perPage, totalMs) }
            ioExecutor.execute { ports.resume.save(sha, resumeIndex, resumeTs) }
            ioExecutor.execute { ports.settings.save(settings) }
        }
        // Drain debounced writes (notes coalescer / settings) and force flush.
        debouncer.flushAll()
        ports.notes.flush()
    }

    private fun resetSessionAccounting() {
        openDeckSha = null
        renderVersion = 0L
        dwellPerPage.clear()
        deckNotes.clear()
        dwellTimer = DwellTimer(clock)
    }

    private fun requireSha(): String =
        openDeckSha ?: error("SlideController: page render requested without an open deck")

    private companion object {
        const val SETTINGS_DEBOUNCE_KEY = "settings"
        const val SETTINGS_DEBOUNCE_MS: Long = 500L

        /**
         * Requested canvas physical width for full-page renders. The render
         * policy clamps to min(1920, canvas physical width) and portrait
         * pages cap at 1440 px in the render work package (SPEC 5.5 / hard
         * rule 5); the controller only supplies the canvas budget.
         */
        const val DEFAULT_PAGE_PHYSICAL_WIDTH_PX: Int = 1280

        const val IMPORT_FAILED_KEY = "import_failed"
        const val PDF_OPEN_FAILED_KEY = "pdf_open_failed"
        const val DECK_NOT_FOUND_KEY = "deck_not_found"
    }
}
