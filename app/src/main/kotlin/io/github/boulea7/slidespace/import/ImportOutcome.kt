package io.github.boulea7.slidespace.import

import io.github.boulea7.slidespace.domain.SlideDeck
import java.io.File

/**
 * Result of [DeckImporter.importPdf] (task WP5).
 *
 * On success [deck] is the domain deck whose id is the content SHA-256; the
 * importer has already upserted its [io.github.boulea7.slidespace.app.DeckSummary]
 * into the library index. [canonicalFile] is the private
 * `filesDir/slidespace/decks/<sha256>.pdf` copy the renderer opens via a
 * seekable ParcelFileDescriptor.
 *
 * On failure [deck] is null and [report.badFiles] holds the reason key
 * (`pdf_open_failed` for stream/count errors); no library row is written and
 * the controller publishes the bilingual failure banner instead of crashing.
 *
 * @param persistFailed true when a SAF_DOC persistable-permission attempt
 *   failed (or threw); the import still succeeds.
 */
data class ImportOutcome(
    val deck: SlideDeck?,
    val report: ImportReport,
    val canonicalFile: File? = null,
    val persistFailed: Boolean = false,
) {
    val succeeded: Boolean get() = deck != null

    companion object {
        fun failure(name: String, reasonKey: String): ImportOutcome = ImportOutcome(
            deck = null,
            report = ImportReport(
                okPages = 0,
                badFiles = listOf(BadFile(name = name, reasonKey = reasonKey)),
            ),
        )
    }
}
