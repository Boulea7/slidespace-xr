package io.github.boulea7.slidespace.platform

import io.github.boulea7.slidespace.app.ports.Debouncer
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * Production [Debouncer] (task WP6 assembly): one daemon single-thread
 * [ScheduledExecutorService] named `slidespace-debounce` with trailing
 * coalescing per key — a new [schedule] with the same key cancels the pending
 * task and replaces it (the controller/NotesStore use a 500 ms window).
 *
 * [flush] / [flushAll] cancel pending delays and run the latest action(s)
 * immediately on the caller thread (the controller calls these from the main
 * thread on Save-now / onStop; the actions themselves only submit file writes
 * to the `slidespace-io` executor or perform the small atomic notes write).
 * A task whose delay already fired runs exactly once: the pending map and the
 * action map are removed under the same lock before invocation.
 */
class ScheduledDebouncer(
    private val scheduler: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, THREAD_NAME).apply { isDaemon = true }
    },
) : Debouncer {

    private val lock = Any()
    private val pending = LinkedHashMap<String, ScheduledFuture<*>>()
    private val actions = LinkedHashMap<String, () -> Unit>()

    override fun schedule(key: String, delayMs: Long, action: () -> Unit) {
        synchronized(lock) {
            pending.remove(key)?.cancel(false)
            actions[key] = action
            val future = scheduler.schedule({ runScheduled(key) }, delayMs, TimeUnit.MILLISECONDS)
            pending[key] = future
        }
    }

    override fun flush(key: String) {
        val action = synchronized(lock) {
            pending.remove(key)?.cancel(false)
            actions.remove(key)
        }
        action?.invoke()
    }

    override fun flushAll() {
        val snapshot = synchronized(lock) {
            val list = actions.values.toList()
            pending.values.forEach { it.cancel(false) }
            pending.clear()
            actions.clear()
            list
        }
        snapshot.forEach { it.invoke() }
    }

    /** Cancel the scheduler (process teardown; tests). */
    fun shutdown() {
        synchronized(lock) {
            pending.values.forEach { it.cancel(false) }
            pending.clear()
            actions.clear()
        }
        scheduler.shutdown()
    }

    private fun runScheduled(key: String) {
        val action = synchronized(lock) {
            pending.remove(key)
            actions.remove(key)
        }
        action?.invoke()
    }

    private companion object {
        const val THREAD_NAME: String = "slidespace-debounce"
    }
}
