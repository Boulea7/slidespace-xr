package io.github.boulea7.slidespace.import

/**
 * One unreadable / rejected file in an import job (SPEC 5.7 step 5).
 *
 * @param name display name of the rejected file (shown in the import report).
 * @param reasonKey bilingual string-table key (e.g. [REASON_PDF_OPEN_FAILED]);
 *   the UI resolves it through the SlideStrings table, never via a literal.
 */
data class BadFile(
    val name: String,
    val reasonKey: String,
) {
    companion object {
        /** Corrupt / encrypted / unopenable PDF (task WP5 banner key). */
        const val REASON_PDF_OPEN_FAILED: String = "pdf_open_failed"
    }
}

/**
 * Report of one [DeckImporter.importPdf] job.
 *
 * P0 PDF imports are single-file: [okPages] is the probed page count on
 * success and [badFiles] carries the single rejection on failure. The P1
 * multi-image batch (S02) aggregates several [BadFile] rows while good pages
 * still become a deck.
 */
data class ImportReport(
    val okPages: Int = 0,
    val badFiles: List<BadFile> = emptyList(),
) {
    val badCount: Int get() = badFiles.size

    val hasFailures: Boolean get() = badFiles.isNotEmpty()

    companion object {
        val EMPTY: ImportReport = ImportReport()
    }
}
