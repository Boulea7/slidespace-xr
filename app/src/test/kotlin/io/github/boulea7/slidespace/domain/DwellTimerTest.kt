package io.github.boulea7.slidespace.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Contract tests for [DwellTimer] and [TimerSnapshot] (SPEC 3.8 / 8.2 / 5.10):
 * deterministic fake clock, page-entry accounting, settle into the per-page
 * map, pause folding with frozen time, resume re-anchoring, R clearing only
 * the current un-settled segment while banked history survives, three-page
 * sums, and the overtime-seconds boundary against the 60 s target.
 */
class DwellTimerTest {

    private fun newTimer(): Pair<FakeClock, DwellTimer> {
        val clock = FakeClock()
        return clock to DwellTimer(clock)
    }

    @Test
    fun enterPageAndSettleAccumulatesTwelveSeconds() {
        val (clock, timer) = newTimer()

        timer.enterPage(0)
        assertEquals(0, timer.currentPageIndex())
        assertTrue(timer.isRunning())
        assertEquals(0L, timer.elapsedMs())

        clock.advanceMillis(12_000)
        assertEquals(12_000L, timer.elapsedMs())

        val perPage = mutableMapOf<Int, Long>()
        timer.settleInto(perPage)
        assertEquals(mapOf(0 to 12_000L), perPage)

        val snapshot = timer.snapshot()
        assertEquals(0, snapshot.pageIndex)
        assertEquals(12_000L, snapshot.accumulatedMs)
        assertTrue(snapshot.running)
        assertEquals(0L, snapshot.overtimeSeconds(60))
    }

    @Test
    fun pauseFreezesAndResumeReanchorsWithoutCountingPausedGap() {
        val (clock, timer) = newTimer()

        timer.enterPage(0)
        clock.advanceMillis(12_000)
        timer.pause()
        assertFalse(timer.isRunning())
        assertEquals(12_000L, timer.elapsedMs())

        // Time passes while paused: it must not be counted.
        clock.advanceMillis(3_000)
        assertEquals(12_000L, timer.elapsedMs())

        timer.resume()
        assertTrue(timer.isRunning())
        // Immediately after re-anchor the live segment is zero.
        assertEquals(12_000L, timer.elapsedMs())

        clock.advanceMillis(3_000)
        // Folded 12 s + fresh live 3 s; the paused 3 s gap is excluded.
        assertEquals(15_000L, timer.elapsedMs())

        // Pause/resume when already in that state are no-ops.
        timer.pause()
        val frozen = timer.elapsedMs()
        timer.pause()
        assertEquals(frozen, timer.elapsedMs())
        timer.resume()
        timer.resume()
        assertTrue(timer.isRunning())
    }

    @Test
    fun resetCurrentSegmentClearsOnlyCurrentUnsettledTiming() {
        val (clock, timer) = newTimer()
        val perPage = mutableMapOf<Int, Long>()

        timer.enterPage(0)
        clock.advanceMillis(5_000)
        timer.settleInto(perPage)
        assertEquals(5_000L, perPage[0])

        // More live time accumulates but is not yet banked.
        clock.advanceMillis(4_000)
        assertEquals(9_000L, timer.elapsedMs())

        // R clears the current segment; the settled map history is untouched.
        timer.resetCurrentSegment()
        assertEquals(0L, timer.elapsedMs())
        assertEquals(5_000L, perPage[0])
        assertTrue("reset preserves the running state", timer.isRunning())

        // A fresh segment counts from the reset anchor.
        clock.advanceMillis(2_000)
        assertEquals(2_000L, timer.elapsedMs())

        // Settling again ADDS to the banked page total (5 s + 2 s).
        timer.settleInto(perPage)
        assertEquals(7_000L, perPage[0])
    }

    @Test
    fun resetWhilePausedKeepsPausedStateAndClearsFoldedTime() {
        val (clock, timer) = newTimer()
        timer.enterPage(2)
        clock.advanceMillis(8_000)
        timer.pause()
        assertEquals(8_000L, timer.elapsedMs())

        timer.resetCurrentSegment()
        assertFalse(timer.isRunning())
        assertEquals(0L, timer.elapsedMs())

        clock.advanceMillis(5_000)
        assertEquals(0L, timer.elapsedMs())

        timer.resume()
        clock.advanceMillis(1_500)
        assertEquals(1_500L, timer.elapsedMs())
    }

    @Test
    fun threePagesSettleToSumOfPerPageDwell() {
        val (clock, timer) = newTimer()
        val perPage = mutableMapOf<Int, Long>()

        timer.enterPage(0)
        clock.advanceMillis(8_000)
        timer.settleInto(perPage)

        timer.enterPage(1)
        assertEquals(1, timer.currentPageIndex())
        assertEquals(0L, timer.elapsedMs())
        clock.advanceMillis(6_000)
        timer.settleInto(perPage)

        timer.enterPage(2)
        clock.advanceMillis(10_000)
        timer.settleInto(perPage)

        assertEquals(mapOf(0 to 8_000L, 1 to 6_000L, 2 to 10_000L), perPage)
        assertEquals(24_000L, perPage.values.sum())
        assertEquals(2, timer.currentPageIndex())
    }

    @Test
    fun settleIntoUsesCurrentPageByDefaultAndAddsReadingToMap() {
        val (clock, timer) = newTimer()
        val perPage = mutableMapOf<Int, Long>()

        timer.enterPage(3)
        clock.advanceMillis(1_000)
        // Default index is the timer's current page (3, 0-based).
        timer.settleInto(perPage)
        assertEquals(1_000L, perPage[3])

        // settleInto is an additive bank primitive: it adds the timer's full
        // current elapsed reading to the bucket. The controller settles once at
        // a page exit and then enterPage() resets the kernel for the next page;
        // a second settlement of the same live segment therefore adds the new
        // full reading (1000 ms folded in the first call is included again in
        // the 3500 ms reading).
        clock.advanceMillis(2_500)
        timer.settleInto(perPage)
        assertEquals(4_500L, perPage[3])

        // An explicit index banks the current reading into another bucket and
        // leaves the current page's bucket untouched.
        timer.settleInto(perPage, index = 7)
        assertEquals(3_500L, perPage[7])
        assertEquals(4_500L, perPage[3])
    }

    @Test
    fun overtimeSecondsBoundaryAgainstSixtySecondTarget() {
        assertEquals(0L, TimerSnapshot(0, 0L, running = true).overtimeSeconds(60))
        assertEquals(0L, TimerSnapshot(0, 60_000L, running = true).overtimeSeconds(60))
        // Integer millisecond division: 60.999 s is still 60 whole seconds.
        assertEquals(0L, TimerSnapshot(0, 60_999L, running = true).overtimeSeconds(60))
        assertEquals(1L, TimerSnapshot(0, 61_000L, running = true).overtimeSeconds(60))
        assertEquals(60L, TimerSnapshot(0, 120_000L, running = true).overtimeSeconds(60))
        // A shorter target (30 s, the settings minimum) and negative guard.
        assertEquals(31L, TimerSnapshot(0, 61_000L, running = true).overtimeSeconds(30))
        assertEquals(0L, TimerSnapshot(0, 5_000L, running = false).overtimeSeconds(300))
    }
}
