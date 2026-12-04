package io.github.boulea7.slidespace.domain

/**
 * Deterministic [Clock] for JVM tests. Both clocks start at the given values
 * and advance together via [advanceMillis]; no real time is used.
 */
class FakeClock(
    var nowNanos: Long = 0L,
    var nowMillis: Long = 0L,
) : Clock {

    override fun nanoTime(): Long = nowNanos

    override fun currentTimeMillis(): Long = nowMillis

    /** Advance both clocks by [ms] milliseconds. */
    fun advanceMillis(ms: Long) {
        require(ms >= 0L) { "advanceMillis expects a non-negative delta, got $ms" }
        nowNanos += ms * NANOS_PER_MS
        nowMillis += ms
    }

    companion object {
        const val NANOS_PER_MS: Long = 1_000_000L
    }
}
