package io.github.boulea7.slidespace.import

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Observable import queue state at the import-package layer (SPEC 5.7 step 5,
 * task WP5): a [progress] StateFlow plus the latest [report], driven by
 * explicit [begin] / [tick] / [finish] / [reset] transitions.
 *
 * The SlideController owns the UI-facing `SlideState.importProgress`
 * (`app.ImportProgress`) and the WP7 ImportBar collects that single state
 * flow; this queue is the pipeline-level holder used by the import adapter
 * and its tests, and is the natural home for the P1 multi-file batch queue
 * (QUEUED -> COPYING(done/total) -> INDEXED/FAILED).
 *
 * All mutations go through [MutableStateFlow] value updates; producers run on
 * the IO executor and collectors on the main thread.
 */
class ImportQueue {

    private val _progress = MutableStateFlow(ImportQueueProgress())

    /** Current copy/index progress; [ImportQueueProgress.active] is true between begin and finish. */
    val progress: StateFlow<ImportQueueProgress> = _progress.asStateFlow()

    private val _report = MutableStateFlow<ImportReport?>(null)

    /** Report of the most recent finished job, or null after [reset]/[begin]. */
    val report: StateFlow<ImportReport?> = _report.asStateFlow()

    /** Start a job; clears the previous report and resets done to 0. */
    fun begin(total: Int = 0) {
        _report.value = null
        _progress.value = ImportQueueProgress(done = 0, total = total.coerceAtLeast(0), active = true)
    }

    /** Update progress (done/total are file/page counts for the batch). */
    fun tick(done: Int, total: Int = _progress.value.total) {
        _progress.value = ImportQueueProgress(
            done = done.coerceAtLeast(0),
            total = total.coerceAtLeast(0),
            active = true,
        )
    }

    /** Complete the job with its report; keeps the final counters and clears active. */
    fun finish(report: ImportReport) {
        _report.value = report
        val current = _progress.value
        _progress.value = current.copy(
            done = if (current.total > 0) current.total else current.done,
            active = false,
        )
    }

    /** Return to the idle empty state. */
    fun reset() {
        _progress.value = ImportQueueProgress()
        _report.value = null
    }
}

/** Immutable queue progress snapshot. */
data class ImportQueueProgress(
    val done: Int = 0,
    val total: Int = 0,
    val active: Boolean = false,
)
