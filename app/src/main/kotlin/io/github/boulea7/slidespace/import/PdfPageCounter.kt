package io.github.boulea7.slidespace.import

import java.io.File

/**
 * Probes the page count of a canonical PDF copy (SPEC 5.7 step 4).
 *
 * The WP6 `PdfDeckRenderer` implements this interface and runs the
 * `PdfRenderer` open/read/close on the single serial `slidespace-pdf`
 * executor; [DeckImporter] calls it while already on the `slidespace-io`
 * thread and blocks on the serial future. Implementations must throw for
 * corrupt or password-protected PDFs so the importer records
 * `pdf_open_failed` instead of indexing a bad deck.
 */
interface PdfPageCounter {

    /** Returns the PDF page count (always >= 1 for a valid document). */
    fun countPdf(file: File): Int
}
