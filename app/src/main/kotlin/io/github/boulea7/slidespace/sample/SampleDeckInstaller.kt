package io.github.boulea7.slidespace.sample

import io.github.boulea7.slidespace.app.DeckSummary
import io.github.boulea7.slidespace.app.ports.ImportOutcome as PortImportOutcome
import io.github.boulea7.slidespace.app.ports.ImportReport as PortImportReport
import io.github.boulea7.slidespace.app.ports.LibraryPort
import io.github.boulea7.slidespace.domain.Clock
import io.github.boulea7.slidespace.domain.DeckKind
import io.github.boulea7.slidespace.domain.SlideDeck
import io.github.boulea7.slidespace.domain.UriKind
import java.io.File
import java.util.UUID
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Installs the code-generated original sample deck (S18, task WP6) through the
 * SAME hash-copy / library / renderer path as user PDF imports:
 *
 * 1. [SamplePdfBuilder] deterministically draws the 11 bilingual pages to a
 *    staging file under `decks/` (fixed layout, no timestamps) and returns the
 *    PDF bytes SHA-256.
 * 2. The staging file is renamed to the canonical `decks/<sha256>.pdf`
 *    (reusing an equal-length existing target on repeat installs).
 * 3. A [DeckSummary] with kind [DeckKind.SAMPLE] / uriKind
 *    [UriKind.ASSET_SAMPLE] is upserted through [LibraryPort] with the
 *    injected [Clock].
 * 4. Returns the controller port [PortImportOutcome] carrying the domain
 *    [SlideDeck] and canonical file; the controller opens it via the unique
 *    `PdfDeckRenderer` exactly like an imported PDF.
 *
 * Called on the single `slidespace-io` executor (the controller wraps every
 * ImportPort call), so all PdfDocument/file work is off the main thread.
 */
class SampleDeckInstaller(
    private val rootDir: File,
    private val library: LibraryPort,
    private val clock: Clock,
    private val builder: SamplePdfBuilder = SamplePdfBuilder(),
) {

    /** Build/register the sample and return the outcome the controller opens. */
    fun install(onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }): PortImportOutcome {
        val decksDir = File(rootDir, DECKS_DIR).apply { mkdirs() }
        onProgress(0, 1)

        val staging = File(decksDir, ".sample-build-${UUID.randomUUID()}.pdf")
        val sha = builder.build(staging)
        val target = File(decksDir, "$sha.$EXT_PDF")

        if (target.exists() && target.length() == staging.length()) {
            runCatching { staging.delete() }
        } else {
            try {
                if (!staging.renameTo(target)) {
                    Files.move(staging.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
            } catch (throwable: Throwable) {
                runCatching { if (staging.exists()) staging.delete() }
                throw throwable
            }
        }

        val pageCount = SampleDeckContent.PAGE_COUNT
        val sourceName = SampleDeckContent.SAMPLE_NAME_ZH
        val now = clock.currentTimeMillis()
        val sizeBytes = target.length()

        val deck = SlideDeck(
            id = sha,
            kind = DeckKind.SAMPLE,
            sourceName = sourceName,
            pageCount = pageCount,
            sizeBytes = sizeBytes,
            uriKind = UriKind.ASSET_SAMPLE,
        )
        library.upsert(
            DeckSummary(
                id = sha,
                kind = DeckKind.SAMPLE,
                sourceName = sourceName,
                sizeBytes = sizeBytes,
                pageCount = pageCount,
                importedAtEpochMs = now,
                lastOpenedAtEpochMs = now,
                uriKind = UriKind.ASSET_SAMPLE,
                persistFailed = false,
            ),
        )

        onProgress(1, 1)
        return PortImportOutcome(
            deck = deck,
            report = PortImportReport(imported = pageCount, failed = emptyList(), partial = false),
            canonicalFile = target,
        )
    }

    private companion object {
        const val DECKS_DIR: String = "decks"
        const val EXT_PDF: String = "pdf"
    }
}
