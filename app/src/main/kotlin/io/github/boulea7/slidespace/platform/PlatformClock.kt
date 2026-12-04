package io.github.boulea7.slidespace.platform

import android.os.SystemClock
import io.github.boulea7.slidespace.domain.Clock

/**
 * Production [Clock] backed by the Android platform: monotonic
 * [SystemClock.elapsedRealtimeNanos] for dwell segments and
 * [System.currentTimeMillis] for persisted timestamps.
 *
 * This is the only Clock implementation that touches Android; the domain
 * kernel and its tests use the injected interface / fake clock.
 */
class PlatformClock : Clock {
    override fun nanoTime(): Long = SystemClock.elapsedRealtimeNanos()

    override fun currentTimeMillis(): Long = System.currentTimeMillis()
}
