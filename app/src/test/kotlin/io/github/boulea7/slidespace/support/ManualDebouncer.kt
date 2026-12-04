package io.github.boulea7.slidespace.support

import io.github.boulea7.slidespace.app.ports.Debouncer

/**
 * Deterministic [Debouncer] for JVM tests: `schedule` coalesces by key
 * (a new schedule with the same key replaces the pending action, mirroring a
 * 500 ms trailing debounce), and no action runs until the test explicitly
 * calls [flush] / [flushAll]. Actions scheduled while draining are kept for
 * the next drain.
 */
class ManualDebouncer : Debouncer {

    private val pending = LinkedHashMap<String, () -> Unit>()

    /** Keys with a pending (not yet flushed) action. */
    val pendingKeys: Set<String> get() = pending.keys.toSet()

    var flushAllCount: Int = 0
        private set

    override fun schedule(key: String, delayMs: Long, action: () -> Unit) {
        // delayMs is intentionally ignored: tests drive time via flush calls.
        pending[key] = action
    }

    override fun flush(key: String) {
        val action = pending.remove(key) ?: return
        action()
    }

    override fun flushAll() {
        flushAllCount++
        val actions = pending.values.toList()
        pending.clear()
        actions.forEach { action -> action() }
    }

    /** Drop all pending actions without running them (test cleanup/assertions). */
    fun clear() {
        pending.clear()
    }
}
