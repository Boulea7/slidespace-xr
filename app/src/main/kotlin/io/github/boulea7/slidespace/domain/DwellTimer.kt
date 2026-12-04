package io.github.boulea7.slidespace.domain

/**
 * Per-page presentation dwell timer with an injected [Clock] (SPEC section 3.8
 * / 8.2). Pure Kotlin; the controller owns one instance per deck and settles
 * the previous page on flip/jump/onStop.
 *
 * Accounting model:
 * - [enterPage] starts a fresh page segment (index, zero accumulated ms, a
 *   running live segment anchored at the clock).
 * - [elapsedMs] is the current page total: folded segments plus the live one.
 * - [pause] folds the live segment into `accumulatedMs` and freezes; [resume]
 *   re-anchors the live segment while keeping accumulated time.
 * - [resetCurrentSegment] implements the R key: clears the current page's
 *   un-settled timing; it never touches the per-page map already banked by
 *   [settleInto], so historical dwell statistics are preserved.
 * - [settleInto] adds the current elapsed time into the per-page map.
 */
class DwellTimer(private val clock: Clock) {

    private var pageIndex: Int = 0
    private var segmentStartNanos: Long = 0L
    private var accumulatedMs: Long = 0L
    private var running: Boolean = false

    /** Enter [index] (0-based) and start counting its dwell from now. */
    fun enterPage(index: Int) {
        pageIndex = index
        accumulatedMs = 0L
        segmentStartNanos = clock.nanoTime()
        running = true
    }

    fun currentPageIndex(): Int = pageIndex

    fun isRunning(): Boolean = running

    /** Current-page dwell in milliseconds, including the live segment. */
    fun elapsedMs(): Long {
        val liveMs = if (running) {
            (clock.nanoTime() - segmentStartNanos) / NANOS_PER_MS
        } else {
            0L
        }
        return accumulatedMs + liveMs
    }

    /** Pause and fold the running segment into accumulated time. */
    fun pause() {
        if (!running) return
        accumulatedMs += (clock.nanoTime() - segmentStartNanos) / NANOS_PER_MS
        running = false
    }

    /** Resume after [pause]; the live segment restarts at the current clock. */
    fun resume() {
        if (running) return
        segmentStartNanos = clock.nanoTime()
        running = true
    }

    /**
     * R key: clear the current page's un-settled segment. Discards the live
     * segment and any folded-but-not-banked accumulation; the running/paused
     * state is preserved (a running timer starts a fresh segment now).
     * Settled per-page history in the stats map is never modified.
     */
    fun resetCurrentSegment() {
        accumulatedMs = 0L
        segmentStartNanos = clock.nanoTime()
    }

    /**
     * Bank the current elapsed time into [perPage] at [index] (default the
     * current page), adding to any previously settled value.
     */
    fun settleInto(perPage: MutableMap<Int, Long>, index: Int = pageIndex) {
        perPage[index] = (perPage[index] ?: 0L) + elapsedMs()
    }

    /** Immutable snapshot for the timer card / status bar. */
    fun snapshot(): TimerSnapshot =
        TimerSnapshot(pageIndex = pageIndex, accumulatedMs = elapsedMs(), running = running)

    private companion object {
        const val NANOS_PER_MS: Long = 1_000_000L
    }
}

/**
 * Timer UI snapshot. [overtimeSec] is the display field carried for
 * convenience; the target-dependent overtime is computed via
 * [overtimeSeconds] against the settings target (default 60 s/page).
 */
data class TimerSnapshot(
    val pageIndex: Int,
    val accumulatedMs: Long,
    val running: Boolean,
    val overtimeSec: Long = 0L,
) {
    /** Whole overtime seconds beyond [targetSeconds] (integer ms division). */
    fun overtimeSeconds(targetSeconds: Int): Long =
        (accumulatedMs / MILLIS_PER_SECOND - targetSeconds.toLong()).coerceAtLeast(0L)

    private companion object {
        const val MILLIS_PER_SECOND: Long = 1_000L
    }
}
