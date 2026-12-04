package io.github.boulea7.slidespace.import

import io.github.boulea7.slidespace.app.DeckSummary
import io.github.boulea7.slidespace.app.ports.LibraryPort
import io.github.boulea7.slidespace.domain.Clock
import io.github.boulea7.slidespace.domain.DeckKind
import io.github.boulea7.slidespace.domain.SlideDeck
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.Executor

/**
 * Copies one PDF source into the app-private hash store while computing its
 * SHA-256 (SPEC 5.7, task WP5).
 *
 * Pipeline (runs synchronously on the caller's `slidespace-io` serial
 * executor; the injected [ioExecutor] is the same serial queue used by the
 * container wiring and is part of the frozen constructor contract):
 *
 * 1. Stream the source through a 64 KiB buffer into `decks/.tmp-<uuid>` and
 *    update a [MessageDigest] on every chunk (copy + hash in one pass).
 * 2. Flush + `FileDescriptor.sync()` the tmp file.
 * 3. Canonical target `decks/<sha256>.pdf`. If it already exists with the
 *    same length (same bytes), delete the tmp and reuse the copy — a second
 *    import of identical bytes hits the same path, the same deck id and the
 *    same notes/bookmarks/resume/dwell keys. Otherwise atomically rename.
 * 4. For [UriSource.SafDoc], best-effort persist the SAF read permission via
 *    [PersistPermission]; any failure sets `persistFailed` and never blocks.
 *    [UriSource.OneShot] URIs are not touched after the copy and never call
 *    the permission seam.
 * 5. Probe page count through [PdfPageCounter] (the WP6 PdfDeckRenderer runs
 *    PdfRenderer on the separate `slidespace-pdf` serial executor).
 * 6. Build the [SlideDeck] and upsert its [DeckSummary] through [LibraryPort]
 *    with timestamps from the injected [Clock].
 *
 * Stream or page-count failures produce a failed [ImportOutcome] carrying a
 * [BadFile] with reason key [BadFile.Companion.REASON_PDF_OPEN_FAILED] and
 * NO library row; the controller shows the bilingual `pdf_open_failed` banner
 * and stays alive.
 */
class DeckImporter(
    private val rootDir: File,
    @Suppress("UNUSED_PARAMETER") private val ioExecutor: Executor,
    private val library: LibraryPort,
    private val clock: Clock = defaultSystemClock(),
    private val persistPermission: PersistPermission? = null,
    private val pdfPageCounter: PdfPageCounter? = null,
) {

    /**
     * Copy/hash/probe [source]. [openStream] opens the source bytes for the
     * given [UriSource.uriString] (production supplies ContentResolver; tests
     * supply temp-file bytes). [displayName] is the user-visible file name
     * resolved by the adapter (SAF OpenableColumns / intent name); blank falls
     * back to `<sha8>.pdf`. [onProgress] receives file-level `(done,total)`
     * counts for the single-file P0 job: `(0,1)` before copying and
     * `(1,1)` after indexing.
     */
    fun importPdf(
        source: UriSource,
        openStream: (uriString: String) -> InputStream,
        displayName: String,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): ImportOutcome {
        val decksDir = File(rootDir, DECKS_DIR)
        decksDir.mkdirs()
        val fallbackName = displayName.trim()

        val tmp = File(decksDir, ".tmp-${UUID.randomUUID()}")
        var bytes = 0L
        val digest = MessageDigest.getInstance(SHA_256)

        onProgress(0, SINGLE_FILE_TOTAL)
        val copyFailure = try {
            openStream(source.uriString).use { input ->
                java.io.FileOutputStream(tmp).use { output ->
                    val buffer = ByteArray(COPY_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                        bytes += read
                    }
                    output.flush()
                    output.fd.sync()
                }
            }
            null
        } catch (throwable: Throwable) {
            throwable
        }

        if (copyFailure != null) {
            runCatching { if (tmp.exists()) tmp.delete() }
            return ImportOutcome.failure(
                name = fallbackName.ifBlank { source.uriString.takeLast(48) },
                reasonKey = BadFile.Companion.REASON_PDF_OPEN_FAILED,
            )
        }

        val sha = digest.digest().toHexLower()
        val target = File(decksDir, "$sha.$EXT_PDF")

        // Dedup: identical canonical bytes already present -> reuse and drop tmp.
        if (target.exists() && target.length() == bytes) {
            runCatching { tmp.delete() }
        } else {
            try {
                if (!tmp.renameTo(target)) {
                    java.nio.file.Files.move(
                        tmp.toPath(),
                        target.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    )
                }
            } catch (throwable: Throwable) {
                runCatching { if (tmp.exists()) tmp.delete() }
                return ImportOutcome.failure(
                    name = fallbackName.ifBlank { "${sha.take(8)}.$EXT_PDF" },
                    reasonKey = BadFile.Companion.REASON_PDF_OPEN_FAILED,
                )
            }
        }

        // SAF persistence is best-effort and only for SAF_DOC sources.
        val persistFailed = if (source is UriSource.SafDoc) {
            val attempt = runCatching { persistPermission?.tryTake(source.uriString) ?: false }
            attempt.getOrNull() != true
        } else {
            false
        }

        val pageCount = try {
            val counted = pdfPageCounter?.countPdf(target) ?: DEFAULT_PAGE_COUNT
            if (counted < 1) DEFAULT_PAGE_COUNT else counted
        } catch (throwable: Throwable) {
            // Corrupt / encrypted PDF: report the bad file and never index it.
            return ImportOutcome.failure(
                name = fallbackName.ifBlank { "${sha.take(8)}.$EXT_PDF" },
                reasonKey = BadFile.Companion.REASON_PDF_OPEN_FAILED,
            )
        }

        val sourceName = fallbackName.ifBlank { "${sha.take(8)}.$EXT_PDF" }
        val now = clock.currentTimeMillis()
        val deck = SlideDeck(
            id = sha,
            kind = DeckKind.PDF,
            sourceName = sourceName,
            pageCount = pageCount,
            sizeBytes = bytes,
            uriKind = source.kind,
        )
        val summary = DeckSummary(
            id = sha,
            kind = DeckKind.PDF,
            sourceName = sourceName,
            sizeBytes = bytes,
            pageCount = pageCount,
            importedAtEpochMs = now,
            lastOpenedAtEpochMs = now,
            uriKind = source.kind,
            persistFailed = persistFailed,
        )
        library.upsert(summary)

        onProgress(SINGLE_FILE_TOTAL, SINGLE_FILE_TOTAL)
        return ImportOutcome(
            deck = deck,
            report = ImportReport(okPages = pageCount, badFiles = emptyList()),
            canonicalFile = target,
            persistFailed = persistFailed,
        )
    }

    private fun ByteArray.toHexLower(): String {
        val chars = CharArray(size * 2)
        var i = 0
        for (byte in this) {
            val value = byte.toInt() and 0xFF
            chars[i++] = HEX_DIGITS[value shr 4]
            chars[i++] = HEX_DIGITS[value and 0x0F]
        }
        return String(chars)
    }

    private companion object {
        const val DECKS_DIR: String = "decks"
        const val EXT_PDF: String = "pdf"
        const val SHA_256: String = "SHA-256"
        const val COPY_BUFFER_SIZE: Int = 64 * 1024
        const val SINGLE_FILE_TOTAL: Int = 1
        const val DEFAULT_PAGE_COUNT: Int = 1
        const val HEX_DIGITS: String = "0123456789abcdef"
    }
}

/** Production wall/monotonic clock default for [DeckImporter] (JDK only). */
private fun defaultSystemClock(): Clock = object : Clock {
    override fun nanoTime(): Long = System.nanoTime()
    override fun currentTimeMillis(): Long = System.currentTimeMillis()
}
