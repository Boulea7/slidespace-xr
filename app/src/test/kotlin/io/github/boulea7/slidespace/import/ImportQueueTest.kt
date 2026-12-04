package io.github.boulea7.slidespace.import

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic StateFlow contract for [ImportQueue] (WP5): begin/tick/finish/
 * reset transitions and report retention. Plain JVM, no coroutine test
 * framework needed because [ImportQueue] exposes plain StateFlow values.
 */
class ImportQueueTest {

    @Test
    fun beginResetsReportAndStartsActiveProgress() {
        val queue = ImportQueue()
        queue.finish(ImportReport(okPages = 3, badFiles = listOf(BadFile("a.pdf", "pdf_open_failed"))))

        queue.begin(total = 2)

        assertEquals(ImportQueueProgress(done = 0, total = 2, active = true), queue.progress.value)
        assertNull(queue.report.value)
    }

    @Test
    fun tickUpdatesCountersAndKeepsActive() {
        val queue = ImportQueue()
        queue.begin(total = 4)
        queue.tick(done = 2)
        assertEquals(2, queue.progress.value.done)
        assertEquals(4, queue.progress.value.total)
        assertTrue(queue.progress.value.active)

        // Total defaults to the current total when omitted.
        queue.tick(done = 3)
        assertEquals(3, queue.progress.value.done)
        assertEquals(4, queue.progress.value.total)
    }

    @Test
    fun finishPublishesReportAndClearsActive() {
        val queue = ImportQueue()
        queue.begin(total = 1)
        queue.tick(done = 1)
        val report = ImportReport(okPages = 12)

        queue.finish(report)

        assertEquals(report, queue.report.value)
        assertFalse(queue.progress.value.active)
        assertEquals(1, queue.progress.value.done)
        assertEquals(1, queue.progress.value.total)
    }

    @Test
    fun resetReturnsToIdleAndClearsReport() {
        val queue = ImportQueue()
        queue.begin(total = 1)
        queue.finish(ImportReport(okPages = 1))

        queue.reset()

        assertEquals(ImportQueueProgress(), queue.progress.value)
        assertNull(queue.report.value)
    }
}
