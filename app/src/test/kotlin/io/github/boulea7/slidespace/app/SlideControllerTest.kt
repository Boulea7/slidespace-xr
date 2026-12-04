package io.github.boulea7.slidespace.app

import io.github.boulea7.slidespace.app.ports.BookmarkPort
import io.github.boulea7.slidespace.app.ports.DataClearPort
import io.github.boulea7.slidespace.app.ports.Debouncer
import io.github.boulea7.slidespace.app.ports.DwellPort
import io.github.boulea7.slidespace.app.ports.DwellStats
import io.github.boulea7.slidespace.app.ports.ImportOutcome
import io.github.boulea7.slidespace.app.ports.ImportPort
import io.github.boulea7.slidespace.app.ports.LibraryPort
import io.github.boulea7.slidespace.app.ports.NotesPort
import io.github.boulea7.slidespace.app.ports.PageResultCallback
import io.github.boulea7.slidespace.app.ports.PageRendererPort
import io.github.boulea7.slidespace.app.ports.ResumePort
import io.github.boulea7.slidespace.app.ports.SettingsPort
import io.github.boulea7.slidespace.app.ports.SlidePortsBundle
import io.github.boulea7.slidespace.domain.DeckKind
import io.github.boulea7.slidespace.domain.FakeClock
import io.github.boulea7.slidespace.domain.NormalizedPoint
import io.github.boulea7.slidespace.domain.SlideDeck
import io.github.boulea7.slidespace.domain.UriKind
import io.github.boulea7.slidespace.i18n.AppLanguage
import io.github.boulea7.slidespace.support.ManualDebouncer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.concurrent.Executor

/**
 * WP3 contract tests for the single [SlideController] state machine.
 *
 * Everything is deterministic and machine-independent: [FakeClock], in-memory
 * fake ports, a [FakePageRenderer] with immediate callbacks (plus manual
 * delivery for the stale-version case) and a [ManualDebouncer]. No Android
 * framework, no files, no git/identity/remote assertions.
 */
class SlideControllerTest {

    private val clock = FakeClock(nowNanos = 1_000_000_000L, nowMillis = FIXED_NOW_MS)
    private val debouncer = ManualDebouncer()
    private val directExecutor = Executor { command -> command.run() }

    private val settingsPort = FakeSettingsPort()
    private val notesPort = FakeNotesPort(debouncer)
    private val resumePort = FakeResumePort()
    private val dwellPort = FakeDwellPort()
    private val bookmarkPort = FakeBookmarkPort()
    private val libraryPort = FakeLibraryPort()
    private val dataClearPort = FakeDataClearPort()
    private val importPort = FakeImportPort()
    private val renderer = FakePageRenderer()

    private lateinit var controller: SlideController

    @Before
    fun setUp() {
        debouncer.clear()
        controller = newController()
    }

    private fun newController(): SlideController = SlideController(
        clock = clock,
        ports = SlidePortsBundle(
            settings = settingsPort,
            notes = notesPort,
            resume = resumePort,
            dwell = dwellPort,
            bookmarks = bookmarkPort,
            library = libraryPort,
            dataClear = dataClearPort,
            import = importPort,
            renderer = renderer,
        ),
        ioExecutor = directExecutor,
        mainExecutor = directExecutor,
        debouncer = debouncer,
    )

    // ---- Named WP3 contract cases -------------------------------------

    @Test
    fun flipForwardMonotonicAndSettlesPreviousDwell() {
        openSample(pageCount = 12)
        assertEquals(Phase.DECK, controller.state.value.phase)
        assertTrue(controller.state.value.pageStates[0] is PageLoad.Ready)

        clock.advanceMillis(12_000)
        controller.dispatch(SlideIntent.Tick)
        assertEquals(12_000L, controller.state.value.timer.accumulatedMs)

        controller.dispatch(SlideIntent.Flip(delta = 1, source = InputSource.KEYBOARD))

        val state = controller.state.value
        assertEquals(1, state.currentIndex)
        assertTrue(state.pageStates[1] is PageLoad.Ready)

        val dwellSave = dwellPort.saves.single()
        assertEquals(SHA, dwellSave.sha)
        assertEquals(12_000L, dwellSave.perPage[0])
        assertTrue(dwellSave.total >= 12_000L)

        val resumeSave = resumePort.saves.last()
        assertEquals(SHA, resumeSave.sha)
        assertEquals(1, resumeSave.index)
        assertEquals(clock.currentTimeMillis(), resumeSave.ts)

        assertEquals(1, renderer.requests.last().index)
        assertEquals(2L, renderer.requests.last().version)

        repeat(9) { controller.dispatch(SlideIntent.Flip(1)) }
        assertEquals(10, controller.state.value.currentIndex)
        assertEquals(
            listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10),
            renderer.requests.map { it.index },
        )
    }

    @Test
    fun flipBackwardClampsAtZero() {
        openSample(pageCount = 5)

        controller.dispatch(SlideIntent.Flip(delta = -1, source = InputSource.CONTROLLER))

        assertEquals(0, controller.state.value.currentIndex)
        // The boundary flip is a no-op: no extra render, dwell or resume write.
        assertEquals(1, renderer.requests.size)
        assertTrue(dwellPort.saves.isEmpty())
        assertTrue(resumePort.saves.isEmpty())
    }

    @Test
    fun flipAtLastPageStays() {
        openSample(pageCount = 3)
        controller.dispatch(SlideIntent.Flip(1))
        controller.dispatch(SlideIntent.Flip(1))
        assertEquals(2, controller.state.value.currentIndex)

        val requestsAtLast = renderer.requests.size
        controller.dispatch(SlideIntent.Flip(delta = 1, source = InputSource.GAZE))

        assertEquals(2, controller.state.value.currentIndex)
        assertEquals(requestsAtLast, renderer.requests.size)

        controller.dispatch(SlideIntent.Flip(-1))
        assertEquals(1, controller.state.value.currentIndex)
    }

    @Test
    fun jumpToOutOfRangeRejected() {
        openSample(pageCount = 5)

        controller.dispatch(SlideIntent.JumpTo(99))
        assertEquals(0, controller.state.value.currentIndex)
        controller.dispatch(SlideIntent.JumpTo(-1))
        assertEquals(0, controller.state.value.currentIndex)
        controller.dispatch(SlideIntent.JumpTo(5)) // valid range is 0..4
        assertEquals(0, controller.state.value.currentIndex)
        assertEquals(1, renderer.requests.size)

        controller.dispatch(SlideIntent.JumpTo(4))
        assertEquals(4, controller.state.value.currentIndex)
        assertEquals(4, renderer.requests.last().index)
    }

    @Test
    fun pageChangePersistsResume() {
        openSample(pageCount = 12)

        controller.dispatch(SlideIntent.Flip(1))
        assertEquals(1, resumePort.stored[SHA])

        controller.dispatch(SlideIntent.JumpTo(7))
        assertEquals(7, resumePort.stored[SHA])
        assertEquals(listOf(1, 7), resumePort.saves.map { it.index })
    }

    @Test
    fun presenterToggleTenTimesKeepsPageAndTimer() {
        openSample(pageCount = 12)
        clock.advanceMillis(4_000)
        controller.dispatch(SlideIntent.Tick)
        val timerBefore = controller.state.value.timer
        assertEquals(4_000L, timerBefore.accumulatedMs)

        repeat(5) {
            controller.dispatch(SlideIntent.SetPresenterOpen(true))
            controller.dispatch(SlideIntent.SetPresenterOpen(false))
        }

        val state = controller.state.value
        assertFalse(state.presenterOpen)
        assertEquals(0, state.currentIndex)
        assertEquals(timerBefore.accumulatedMs, state.timer.accumulatedMs)
        assertEquals(timerBefore.running, state.timer.running)
        assertEquals(1, renderer.requests.size)
    }

    @Test
    fun notesDebounceOnlyWritesAfterFlush() {
        openSample(pageCount = 12)

        controller.dispatch(SlideIntent.NotesChanged("开场三句：为什么做 SlideSpace"))

        assertEquals("开场三句：为什么做 SlideSpace", controller.state.value.notesDraft)
        assertEquals(0, notesPort.writes)
        assertTrue(notesPort.persisted.isEmpty())
        assertTrue(debouncer.pendingKeys.contains("notes:$SHA"))

        controller.dispatch(SlideIntent.SaveNotesNow)

        assertEquals("开场三句：为什么做 SlideSpace", notesPort.persisted[0])
        assertEquals(1, notesPort.writes)
        assertEquals(1, notesPort.flushCount)
        assertEquals(FIXED_NOW_MS, controller.state.value.notesSavedAtMs)
        assertEquals("开场三句：为什么做 SlideSpace", notesPort.load(SHA)[0])
    }

    @Test
    fun saveNotesNowSetsSavedAt() {
        openSample(pageCount = 4)
        clock.advanceMillis(250)

        controller.dispatch(SlideIntent.NotesChanged("备注草稿"))
        assertNull(controller.state.value.notesSavedAtMs)

        controller.dispatch(SlideIntent.SaveNotesNow)

        val savedAt = controller.state.value.notesSavedAtMs
        assertNotNull(savedAt)
        assertEquals(clock.currentTimeMillis(), savedAt)
        assertTrue(savedAt!! >= FIXED_NOW_MS + 250L)
    }

    @Test
    fun resumeAtAndStartFromFirst() {
        seedLibrarySummary(pageCount = 12, lastOpened = FIXED_NOW_MS)
        resumePort.stored[SHA] = 3

        val resumed = newController()
        resumed.dispatch(SlideIntent.OpenDeck(SHA))

        var state = resumed.state.value
        assertEquals(Phase.DECK, state.phase)
        assertEquals(3, state.resumePromptPage)
        assertEquals(0, state.currentIndex)
        // A resume record renders page 0 first while the prompt is shown.
        assertEquals(0, renderer.requests.first().index)

        resumed.dispatch(SlideIntent.ResumeAt(3))
        state = resumed.state.value
        assertNull(state.resumePromptPage)
        assertEquals(3, state.currentIndex)
        assertEquals(3, renderer.requests.last().index)
        assertEquals(3, resumePort.saves.last().index)

        // Reopen with another remembered page and choose StartFromFirst.
        resumePort.stored[SHA] = 5
        val fresh = newController()
        fresh.dispatch(SlideIntent.OpenDeck(SHA))
        assertEquals(5, fresh.state.value.resumePromptPage)

        val requestsBeforeFirst = renderer.requests.size
        fresh.dispatch(SlideIntent.StartFromFirst)

        assertNull(fresh.state.value.resumePromptPage)
        assertEquals(0, fresh.state.value.currentIndex)
        assertEquals(requestsBeforeFirst + 1, renderer.requests.size)
        assertEquals(0, renderer.requests.last().index)
    }

    @Test
    fun timerPauseFreezes() {
        openSample(pageCount = 12)

        clock.advanceMillis(10_000)
        controller.dispatch(SlideIntent.Tick)
        val running = controller.state.value.timer
        assertTrue(running.running)
        assertEquals(10_000L, running.accumulatedMs)

        controller.dispatch(SlideIntent.TimerPauseToggle)
        val paused = controller.state.value.timer
        assertFalse(paused.running)
        assertEquals(10_000L, paused.accumulatedMs)

        clock.advanceMillis(5_000)
        controller.dispatch(SlideIntent.Tick)
        val frozen = controller.state.value.timer
        assertEquals(10_000L, frozen.accumulatedMs)
        assertFalse(frozen.running)

        controller.dispatch(SlideIntent.TimerPauseToggle) // resume
        clock.advanceMillis(2_000)
        controller.dispatch(SlideIntent.Tick)
        assertEquals(12_000L, controller.state.value.timer.accumulatedMs)
        assertTrue(controller.state.value.timer.running)
    }

    @Test
    fun resetClearsCurrentSegment() {
        openSample(pageCount = 12)

        clock.advanceMillis(8_000)
        controller.dispatch(SlideIntent.Tick)
        assertEquals(8_000L, controller.state.value.timer.accumulatedMs)

        controller.dispatch(SlideIntent.ResetPageTimer)
        val reset = controller.state.value.timer
        assertEquals(0L, reset.accumulatedMs)
        assertTrue(reset.running) // reset keeps the running state

        clock.advanceMillis(1_000)
        controller.dispatch(SlideIntent.Tick)
        assertEquals(1_000L, controller.state.value.timer.accumulatedMs)
    }

    @Test
    fun clearAllResetsHomeAndClearsPorts() {
        openSample(pageCount = 12)
        clock.advanceMillis(3_000)
        controller.dispatch(SlideIntent.Flip(1))
        controller.dispatch(SlideIntent.NotesChanged("will be wiped"))
        debouncer.flushAll()

        controller.dispatch(SlideIntent.ClearAllData)
        assertEquals(ConfirmRequest.ClearAllData, controller.state.value.confirm)
        // The destructive action waits for confirmation.
        assertEquals(0, dataClearPort.clearAllCount)

        controller.dispatch(SlideIntent.Confirm)

        val state = controller.state.value
        assertEquals(Phase.HOME, state.phase)
        assertNull(state.deck)
        assertEquals(0, state.currentIndex)
        assertTrue(state.decks.isEmpty())
        assertNull(state.confirm)
        assertEquals(1, dataClearPort.clearAllCount)
        assertEquals(1, renderer.clearCacheCount)
        assertTrue(renderer.closeCount >= 1)

        // Session accounting was reset: a flip on HOME is a pure no-op.
        controller.dispatch(SlideIntent.Flip(1))
        assertEquals(Phase.HOME, controller.state.value.phase)
    }

    @Test
    fun onStopFlushesEverything() {
        openSample(pageCount = 12)
        clock.advanceMillis(7_000)
        controller.dispatch(SlideIntent.Flip(1))
        clock.advanceMillis(1_000)
        controller.dispatch(SlideIntent.NotesChanged("stop note"))
        controller.dispatch(
            SlideIntent.UpdateSettings(
                SlideSettings(
                    language = AppLanguage.EN,
                    spotRadiusFraction = 0.9, // clamps to 0.25
                    timerTargetSeconds = 37, // snaps to 35 (5 s step)
                    textScale = 1.2f, // snaps to 1.15
                ),
            ),
        )

        controller.dispatch(SlideIntent.OnStop)

        val lastDwell = dwellPort.saves.last()
        assertEquals(SHA, lastDwell.sha)
        assertEquals(7_000L, lastDwell.perPage[0])
        assertTrue(lastDwell.perPage.containsKey(1))

        assertEquals(1, resumePort.saves.last().index)

        val lastSettings = settingsPort.saved.last()
        assertEquals(AppLanguage.EN, lastSettings.language)
        assertEquals(SlideSettings.MAX_SPOT_RADIUS, lastSettings.spotRadiusFraction, 1e-9)
        assertEquals(35, lastSettings.timerTargetSeconds)
        assertEquals(1.15f, lastSettings.textScale, 1e-6f)

        assertEquals("stop note", notesPort.persisted[1])
        assertTrue(notesPort.flushCount >= 1)
        // onStop is a lifecycle flush, not a deck close.
        assertEquals(Phase.DECK, controller.state.value.phase)
    }

    @Test
    fun languageAndSettingsPersist() {
        controller.dispatch(SlideIntent.SetLanguage(AppLanguage.EN))
        assertEquals(AppLanguage.EN, controller.state.value.language)
        assertEquals(AppLanguage.EN, controller.state.value.settings.language)

        debouncer.flushAll()
        assertEquals(AppLanguage.EN, settingsPort.saved.last().language)

        controller.dispatch(
            SlideIntent.UpdateSettings(
                SlideSettings(
                    language = AppLanguage.EN,
                    spotRadiusFraction = 0.5,
                    timerTargetSeconds = 37,
                    textScale = 1.2f,
                    hapticsEnabled = false,
                ),
            ),
        )

        val immediate = controller.state.value.settings
        assertEquals(SlideSettings.MAX_SPOT_RADIUS, immediate.spotRadiusFraction, 1e-9)
        assertEquals(35, immediate.timerTargetSeconds)
        assertEquals(1.15f, immediate.textScale, 1e-6f)
        assertFalse(immediate.hapticsEnabled)

        debouncer.flushAll()
        val persisted = settingsPort.saved.last()
        assertEquals(0.25, persisted.spotRadiusFraction, 1e-9)
        assertEquals(35, persisted.timerTargetSeconds)
        assertEquals(1.15f, persisted.textScale, 1e-6f)
        assertEquals(AppLanguage.EN, persisted.language)
    }

    @Test
    fun pointerToolsMutexAndPointClamp() {
        controller.dispatch(SlideIntent.SetPointerTool(PointerTool.LASER))
        assertEquals(PointerTool.LASER, controller.state.value.pointerTool)

        controller.dispatch(SlideIntent.MovePointer(NormalizedPoint(1.7, -0.4)))
        var point = controller.state.value.laserPoint
        assertNotNull(point)
        assertEquals(1.0, point!!.x, 1e-9)
        assertEquals(0.0, point.y, 1e-9)

        controller.dispatch(SlideIntent.MovePointer(NormalizedPoint(0.2, 0.8)))
        assertEquals(0.2, controller.state.value.laserPoint!!.x, 1e-9)
        assertEquals(0.8, controller.state.value.laserPoint!!.y, 1e-9)

        controller.dispatch(SlideIntent.SetPointerTool(PointerTool.SPOTLIGHT))
        assertEquals(PointerTool.SPOTLIGHT, controller.state.value.pointerTool)
        // The shared landing point survives the mutually-exclusive tool switch.
        assertEquals(0.2, controller.state.value.laserPoint!!.x, 1e-9)

        controller.dispatch(SlideIntent.SetPointerTool(PointerTool.NONE))
        assertEquals(PointerTool.NONE, controller.state.value.pointerTool)

        controller.dispatch(SlideIntent.MovePointer(null))
        assertNull(controller.state.value.laserPoint)
    }

    @Test
    fun stalePageVersionNotPublished() {
        renderer.autoCallback = false
        openSample(pageCount = 12) // page 0 request v1 stays pending
        assertEquals(1, renderer.requests.size)

        controller.dispatch(SlideIntent.Flip(1)) // page 1 -> v2
        controller.dispatch(SlideIntent.Flip(1)) // page 2 -> v3
        assertEquals(3, renderer.requests.size)

        // Deliver the stale page-1 (v2) result after the page-2 (v3) request.
        renderer.deliverReady(renderer.requests[1], token = "stale-token")
        assertTrue(controller.state.value.pageStates[1] is PageLoad.Loading)
        assertFalse(controller.state.value.pageStates[1] is PageLoad.Ready)

        // The current v3 result is published.
        renderer.deliverReady(renderer.requests[2], token = "fresh-token")
        val page2 = controller.state.value.pageStates[2]
        assertTrue(page2 is PageLoad.Ready)
        assertEquals("fresh-token", (page2 as PageLoad.Ready).token)

        // A stale failure is ignored as well.
        renderer.deliverFailed(renderer.requests[0])
        assertTrue(controller.state.value.pageStates[0] is PageLoad.Loading)
    }

    // ---- Additional core coverage -------------------------------------

    @Test
    fun toggleBookmarkTogglesAndPersists() {
        openSample(pageCount = 6)

        controller.dispatch(SlideIntent.ToggleBookmark) // page 0 added
        assertEquals(setOf(0), controller.state.value.bookmarks)

        controller.dispatch(SlideIntent.Flip(2)) // land on page 2
        controller.dispatch(SlideIntent.ToggleBookmark) // page 2 added
        assertEquals(setOf(0, 2), controller.state.value.bookmarks)

        controller.dispatch(SlideIntent.JumpTo(0))
        controller.dispatch(SlideIntent.ToggleBookmark) // page 0 removed
        assertEquals(setOf(2), controller.state.value.bookmarks)

        assertEquals(
            listOf(setOf(0), setOf(0, 2), setOf(2)),
            bookmarkPort.saves.map { it.second },
        )
    }

    @Test
    fun toggleBookmarkAtChangesArbitraryPageAndPersists() {
        openSample(pageCount = 8)
        // The session starts on page 0; panel edits must not move the current page.
        assertEquals(0, controller.state.value.currentIndex)

        controller.dispatch(SlideIntent.ToggleBookmarkAt(3))
        assertEquals(setOf(3), controller.state.value.bookmarks)
        assertEquals(0, controller.state.value.currentIndex)
        assertEquals(setOf(3), bookmarkPort.stored[SHA])

        // Toggling the same arbitrary page again removes it.
        controller.dispatch(SlideIntent.ToggleBookmarkAt(3))
        assertEquals(emptySet<Int>(), controller.state.value.bookmarks)
        assertEquals(emptySet<Int>(), bookmarkPort.stored[SHA])

        // Add two more arbitrary pages out of current order.
        controller.dispatch(SlideIntent.ToggleBookmarkAt(1))
        controller.dispatch(SlideIntent.ToggleBookmarkAt(5))
        assertEquals(setOf(1, 5), controller.state.value.bookmarks)
        assertEquals(setOf(1, 5), bookmarkPort.stored[SHA])
        assertEquals(
            listOf(setOf(3), emptySet(), setOf(1), setOf(1, 5)),
            bookmarkPort.saves.take(4).map { it.second },
        )

        // Out-of-range indices are ignored: state and persisted set stay intact.
        controller.dispatch(SlideIntent.ToggleBookmarkAt(99))
        controller.dispatch(SlideIntent.ToggleBookmarkAt(-1))
        assertEquals(setOf(1, 5), controller.state.value.bookmarks)
        assertEquals(setOf(1, 5), bookmarkPort.stored[SHA])
        assertEquals(0, controller.state.value.currentIndex)
    }

    @Test
    fun toggleBookmarkAtWithoutDeckIsHarmless() {
        // HOME state with no open session: the intent is a no-op and never
        // touches the bookmark port (openDeckSha is null).
        controller.dispatch(SlideIntent.ToggleBookmarkAt(0))
        assertEquals(emptySet<Int>(), controller.state.value.bookmarks)
        assertTrue(bookmarkPort.saves.isEmpty())
    }

    @Test
    fun goHomeReturnsToHomePhaseButKeepsDeckSession() {
        openSample(pageCount = 6)
        controller.dispatch(SlideIntent.ToggleBookmarkAt(2))
        controller.dispatch(SlideIntent.Flip(delta = 1, source = InputSource.KEYBOARD))
        assertEquals(1, controller.state.value.currentIndex)
        assertEquals(setOf(2), controller.state.value.bookmarks)

        val closeCountBeforeHome = renderer.closeCount
        val openShaBeforeHome = renderer.lastOpenSha
        val renderRequestsBeforeHome = renderer.requests.size

        controller.dispatch(SlideIntent.GoHome)

        val home = controller.state.value
        assertEquals(Phase.HOME, home.phase)
        // The deck session, page position and bookmarks are preserved.
        assertNotNull(home.deck)
        assertEquals(SHA, home.deck?.id)
        assertEquals(1, home.currentIndex)
        assertEquals(setOf(2), home.bookmarks)
        // GoHome is a pure phase transition: the renderer is not closed and
        // no extra render request is issued.
        assertEquals(closeCountBeforeHome, renderer.closeCount)
        assertEquals(openShaBeforeHome, renderer.lastOpenSha)
        assertEquals(renderRequestsBeforeHome, renderer.requests.size)

        // The preserved session remains drivable by the controller (the UI
        // bridge's deckActive guard is what gates keys on the HOME surface).
        controller.dispatch(SlideIntent.Flip(delta = 1, source = InputSource.KEYBOARD))
        assertEquals(Phase.HOME, controller.state.value.phase)
        assertEquals(2, controller.state.value.currentIndex)
        assertEquals(1 + renderRequestsBeforeHome, renderer.requests.size)
    }

    @Test
    fun goHomeFromHomeIsHarmless() {
        // Fresh controller starts in HOME with no deck session.
        assertEquals(Phase.HOME, controller.state.value.phase)
        assertNull(controller.state.value.deck)

        controller.dispatch(SlideIntent.GoHome)

        assertEquals(Phase.HOME, controller.state.value.phase)
        assertNull(controller.state.value.deck)
        assertEquals(0, renderer.closeCount)
    }

    @Test
    fun blankVeilAndSubtitleAreFlagOnlyTransitions() {
        assertFalse(controller.state.value.blankVeil)
        controller.dispatch(SlideIntent.ToggleBlankVeil)
        assertTrue(controller.state.value.blankVeil)
        controller.dispatch(SlideIntent.ToggleBlankVeil)
        assertFalse(controller.state.value.blankVeil)

        assertFalse(controller.state.value.subtitleVisible)
        assertFalse(controller.state.value.settings.subtitleEnabled)
        controller.dispatch(SlideIntent.ToggleSubtitle)
        assertTrue(controller.state.value.subtitleVisible)
        assertTrue(controller.state.value.settings.subtitleEnabled)
    }

    @Test
    fun flipWhileVeilActiveStillAdvancesAndRenders() {
        openSample(pageCount = 11)
        assertEquals(Phase.DECK, controller.state.value.phase)

        // The blank veil is a flag-only overlay; switching it on must not block
        // the same Flip -> reduce -> render-request channel that the W1 side
        // hot zones use while the veil is up (the overlay lets pointers through).
        controller.dispatch(SlideIntent.ToggleBlankVeil)
        assertTrue(controller.state.value.blankVeil)

        val requestsBeforeFlip = renderer.requests.size
        controller.dispatch(SlideIntent.Flip(delta = 1, source = InputSource.KEYBOARD))

        val state = controller.state.value
        assertTrue("veil flag stays on after paging", state.blankVeil)
        assertEquals(1, state.currentIndex)
        assertTrue(state.pageStates[1] is PageLoad.Ready)
        assertEquals(requestsBeforeFlip + 1, renderer.requests.size)
        assertEquals(1, renderer.requests.last().index)
    }

    @Test
    fun handleBackFollowsConfirmResumeSettingsPresenterPriority() {
        assertFalse(controller.handleBack())

        seedLibrarySummary(pageCount = 12, lastOpened = FIXED_NOW_MS)
        resumePort.stored[SHA] = 4
        controller.dispatch(SlideIntent.OpenDeck(SHA))
        assertEquals(4, controller.state.value.resumePromptPage)

        controller.dispatch(SlideIntent.SetPresenterOpen(true))
        controller.dispatch(SlideIntent.SetSettingsOpen(true))
        controller.dispatch(SlideIntent.ClearAllData)
        assertEquals(ConfirmRequest.ClearAllData, controller.state.value.confirm)

        // 1. confirm has top priority (back cancels it).
        assertTrue(controller.handleBack())
        assertNull(controller.state.value.confirm)

        // 2. resume prompt next.
        assertTrue(controller.handleBack())
        assertNull(controller.state.value.resumePromptPage)

        // 3. settings subwindow before presenter.
        assertTrue(controller.state.value.settingsOpen)
        assertTrue(controller.handleBack())
        assertFalse(controller.state.value.settingsOpen)

        // 4. presenter window last.
        assertTrue(controller.state.value.presenterOpen)
        assertTrue(controller.handleBack())
        assertFalse(controller.state.value.presenterOpen)

        // Nothing left to handle.
        assertFalse(controller.handleBack())
    }

    @Test
    fun cancelConfirmLeavesDataUntouched() {
        openSample(pageCount = 6)

        controller.dispatch(SlideIntent.DeleteDeck(SHA))
        assertEquals(ConfirmRequest.DeleteDeck(SHA), controller.state.value.confirm)
        controller.dispatch(SlideIntent.CancelConfirm)

        assertNull(controller.state.value.confirm)
        assertTrue(dataClearPort.deleted.isEmpty())
        assertTrue(libraryPort.removed.isEmpty())
        assertEquals(Phase.DECK, controller.state.value.phase)
    }

    @Test
    fun confirmDeleteDeckRemovesDataAndLibraryAndClosesOpenDeck() {
        openSample(pageCount = 6)
        assertTrue(libraryPort.items.any { it.id == SHA })

        controller.dispatch(SlideIntent.DeleteDeck(SHA))
        controller.dispatch(SlideIntent.Confirm)

        assertEquals(listOf(SHA), dataClearPort.deleted)
        assertEquals(listOf(SHA), libraryPort.removed)
        assertEquals(Phase.HOME, controller.state.value.phase)
        assertNull(controller.state.value.deck)
        assertTrue(controller.state.value.decks.isEmpty())
        assertTrue(renderer.closeCount >= 1)
    }

    @Test
    fun confirmDeleteOfNonCurrentDeckKeepsSession() {
        openSample(pageCount = 6)
        libraryPort.items.add(
            DeckSummary(
                id = OTHER_SHA,
                kind = DeckKind.PDF,
                sourceName = "other.pdf",
                sizeBytes = 99L,
                pageCount = 2,
                importedAtEpochMs = FIXED_NOW_MS,
                lastOpenedAtEpochMs = FIXED_NOW_MS,
                uriKind = UriKind.SAF_DOC,
            ),
        )

        controller.dispatch(SlideIntent.DeleteDeck(OTHER_SHA))
        controller.dispatch(SlideIntent.Confirm)

        assertEquals(listOf(OTHER_SHA), dataClearPort.deleted)
        assertEquals(listOf(OTHER_SHA), libraryPort.removed)
        assertEquals(Phase.DECK, controller.state.value.phase)
        assertEquals(SHA, controller.state.value.deck?.id)
        assertEquals(listOf(SHA), controller.state.value.decks.map { it.id })
    }

    @Test
    fun bootstrapLoadsSettingsAndLibrarySortedByRecent() {
        settingsPort.current = SlideSettings(language = AppLanguage.EN, timerTargetSeconds = 120)
        libraryPort.items.add(
            DeckSummary("h1", DeckKind.PDF, "a.pdf", 10L, 1, 100L, 200L, UriKind.SAF_DOC),
        )
        libraryPort.items.add(
            DeckSummary("h2", DeckKind.PDF, "b.pdf", 10L, 2, 300L, 400L, UriKind.ONE_SHOT),
        )

        controller.bootstrap()

        val state = controller.state.value
        assertEquals(AppLanguage.EN, state.language)
        assertEquals(120, state.settings.timerTargetSeconds)
        assertEquals(listOf("h2", "h1"), state.decks.map { it.id })
    }

    @Test
    fun openPdfImportFailurePublishesBannerAndReturnsHome() {
        importPort.throwable = IllegalStateException("corrupt pdf")

        controller.dispatch(SlideIntent.OpenPdf(UriSource.OneShot("content://example/bad.pdf")))

        val state = controller.state.value
        assertEquals(Phase.HOME, state.phase)
        assertNull(state.deck)
        assertNotNull(state.banner)
        assertEquals("import_failed", state.banner!!.key)
        assertEquals(FIXED_NOW_MS, state.banner!!.epoch)
        assertEquals(
            listOf(UriSource.OneShot("content://example/bad.pdf")),
            importPort.calls,
        )
    }

    @Test
    fun reduceIsPureAndBareReductionHasNoSideEffects() {
        openSample(pageCount = 8)
        val snapshot = controller.state.value

        val intent = SlideIntent.Flip(3)
        val first = controller.reduce(snapshot, intent)
        val second = controller.reduce(snapshot, intent)
        assertEquals(first, second)
        assertEquals(3, first.currentIndex)
        // The input state is not mutated by reduction.
        assertEquals(0, snapshot.currentIndex)

        val requestsBeforeBareReduce = renderer.requests.size
        controller.reduce(snapshot, SlideIntent.JumpTo(999))
        controller.reduce(snapshot, SlideIntent.ToggleBookmark)
        assertEquals(requestsBeforeBareReduce, renderer.requests.size)
        assertEquals(setOf<Int>(), snapshot.bookmarks)
    }

    // ---- Test doubles ---------------------------------------------------

    private fun openSample(pageCount: Int) {
        importPort.outcome = ImportOutcome(deck = sampleDeck(pageCount), canonicalFile = null)
        renderer.pageCount = pageCount
        controller.dispatch(SlideIntent.OpenSample)
    }

    private fun seedLibrarySummary(pageCount: Int, lastOpened: Long): DeckSummary {
        val summary = DeckSummary(
            id = SHA,
            kind = DeckKind.SAMPLE,
            sourceName = "original-sample.slidespace.pdf",
            sizeBytes = 204_800L,
            pageCount = pageCount,
            importedAtEpochMs = FIXED_NOW_MS,
            lastOpenedAtEpochMs = lastOpened,
            uriKind = UriKind.ASSET_SAMPLE,
        )
        libraryPort.items.add(summary)
        return summary
    }

    private fun sampleDeck(pageCount: Int): SlideDeck = SlideDeck(
        id = SHA,
        kind = DeckKind.SAMPLE,
        sourceName = "original-sample.slidespace.pdf",
        pageCount = pageCount,
        sizeBytes = 204_800L,
        uriKind = UriKind.ASSET_SAMPLE,
    )

    private class FakeSettingsPort : SettingsPort {
        var current: SlideSettings = SlideSettings()
        val saved = mutableListOf<SlideSettings>()
        var loadCount = 0

        override fun load(): SlideSettings {
            loadCount++
            return current
        }

        override fun save(settings: SlideSettings) {
            saved.add(settings)
            current = settings
        }
    }

    private class FakeNotesPort(private val debouncer: Debouncer) : NotesPort {
        val persisted = LinkedHashMap<Int, String>()
        var writes = 0
        var flushCount = 0
        val debouncedCalls = mutableListOf<Triple<String, Int, String>>()

        override fun load(sha: String): Map<Int, String> = persisted.toMap()

        override fun saveDebounced(sha: String, page: Int, text: String) {
            debouncedCalls.add(Triple(sha, page, text))
            // Coalesced by key on the shared manual debouncer; only the latest
            // pending action runs on flush.
            debouncer.schedule("notes:$sha", NOTES_DEBOUNCE_MS) {
                if (text.isEmpty()) persisted.remove(page) else persisted[page] = text
                writes++
            }
        }

        override fun flush() {
            flushCount++
        }
    }

    private class FakeResumePort : ResumePort {
        val stored = LinkedHashMap<String, Int>()
        val saves = mutableListOf<ResumeSave>()

        data class ResumeSave(val sha: String, val index: Int, val ts: Long)

        override fun load(sha: String): Int? = stored[sha]

        override fun save(sha: String, index: Int, epochMs: Long) {
            stored[sha] = index
            saves.add(ResumeSave(sha, index, epochMs))
        }
    }

    private class FakeDwellPort : DwellPort {
        val stored = LinkedHashMap<String, DwellStats>()
        val saves = mutableListOf<DwellSave>()

        data class DwellSave(val sha: String, val perPage: Map<Int, Long>, val total: Long)

        override fun load(sha: String): DwellStats = stored[sha] ?: DwellStats()

        override fun save(sha: String, perPageMs: Map<Int, Long>, totalMs: Long) {
            val copy = LinkedHashMap(perPageMs)
            stored[sha] = DwellStats(copy, totalMs)
            saves.add(DwellSave(sha, copy, totalMs))
        }
    }

    private class FakeBookmarkPort : BookmarkPort {
        val stored = LinkedHashMap<String, Set<Int>>()
        val saves = mutableListOf<Pair<String, Set<Int>>>()

        override fun load(sha: String): Set<Int> = stored[sha] ?: emptySet()

        override fun save(sha: String, pages: Set<Int>) {
            stored[sha] = pages.toSet()
            saves.add(sha to pages.toSet())
        }
    }

    private class FakeLibraryPort : LibraryPort {
        val items = mutableListOf<DeckSummary>()
        val upserts = mutableListOf<DeckSummary>()
        val removed = mutableListOf<String>()

        override fun list(): List<DeckSummary> = items.toList()

        override fun upsert(summary: DeckSummary) {
            upserts.add(summary)
            val index = items.indexOfFirst { it.id == summary.id }
            if (index >= 0) items[index] = summary else items.add(summary)
        }

        override fun remove(id: String) {
            removed.add(id)
            items.removeAll { it.id == id }
        }
    }

    private class FakeDataClearPort : DataClearPort {
        var clearAllCount = 0
        val deleted = mutableListOf<String>()

        override fun clearAll() {
            clearAllCount++
        }

        override fun deleteDeckData(sha: String) {
            deleted.add(sha)
        }
    }

    private class FakeImportPort : ImportPort {
        var outcome: ImportOutcome? = null
        var throwable: Throwable? = null
        val calls = mutableListOf<UriSource>()

        override fun importPdf(source: UriSource, onProgress: (done: Int, total: Int) -> Unit): ImportOutcome {
            calls.add(source)
            onProgress(1, 1)
            throwable?.let { throw it }
            return outcome ?: error("FakeImportPort.outcome not configured for $source")
        }
    }

    private class FakePageRenderer : PageRendererPort {
        var pageCount: Int = 12
        var autoCallback: Boolean = true
        var openCount: Int = 0
        var closeCount: Int = 0
        var clearCacheCount: Int = 0
        var lastOpenSha: String? = null
        val requests = mutableListOf<RenderRequest>()

        data class RenderRequest(
            val sha: String,
            val index: Int,
            val physWidthPx: Int,
            val wantThumb: Boolean,
            val version: Long,
            val callback: PageResultCallback,
        )

        override fun openDeck(file: File?, sha: String): Int {
            openCount++
            lastOpenSha = sha
            return pageCount
        }

        override fun requestPage(
            sha: String,
            index: Int,
            physWidthPx: Int,
            wantThumb: Boolean,
            version: Long,
            callback: PageResultCallback,
        ) {
            val request = RenderRequest(sha, index, physWidthPx, wantThumb, version, callback)
            requests.add(request)
            if (autoCallback) {
                callback.onReady(index, version, "token-$index-$version", DEFAULT_W, DEFAULT_H)
            }
        }

        fun deliverReady(request: RenderRequest, token: Any = "token", widthPx: Int = DEFAULT_W, heightPx: Int = DEFAULT_H) {
            request.callback.onReady(request.index, request.version, token, widthPx, heightPx)
        }

        fun deliverFailed(request: RenderRequest) {
            request.callback.onFailed(request.index, request.version)
        }

        override fun closeDeck() {
            closeCount++
        }

        override fun clearCache() {
            clearCacheCount++
        }

        private companion object {
            const val DEFAULT_W = 1280
            const val DEFAULT_H = 720
        }
    }

    private companion object {
        const val SHA = "sha-test-sample-0001"
        const val OTHER_SHA = "sha-other-deck-0002"
        const val FIXED_NOW_MS = 1_700_000_000_000L
        const val NOTES_DEBOUNCE_MS = 500L
    }
}
