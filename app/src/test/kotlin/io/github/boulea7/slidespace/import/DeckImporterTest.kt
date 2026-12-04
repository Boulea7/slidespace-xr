package io.github.boulea7.slidespace.import

import io.github.boulea7.slidespace.data.DeckLibrary
import io.github.boulea7.slidespace.data.JsonAtomicStore
import io.github.boulea7.slidespace.domain.FakeClock
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.Executor

/**
 * WP5 contract tests for [DeckImporter] (SPEC 5.7 / task acceptance).
 *
 * Machine-independent: JUnit [TemporaryFolder] holds the private root and the
 * fake source bytes; the expected SHA-256 is computed with an independent
 * [MessageDigest] in the test; clocks/executors/permissions/counters are all
 * deterministic doubles. No Android framework, no git or remote assertions.
 */
class DeckImporterTest {

    @get:Rule
    val temporaryFolder: TemporaryFolder = TemporaryFolder()

    private val clock = FakeClock(nowNanos = 1_700_000_000_000_000_000L, nowMillis = FIXED_NOW_MS)
    private val directExecutor = Executor { command -> command.run() }

    private val bytes: ByteArray = deterministicPdfBytes()
    private val expectedSha256: String = sha256Hex(bytes)

    private fun newLibrary(): DeckLibrary =
        DeckLibrary(JsonAtomicStore(temporaryFolder.root, clock), clock)

    private fun newImporter(
        library: DeckLibrary = newLibrary(),
        persistPermission: PersistPermission? = null,
        pageCounter: PdfPageCounter? = FakePageCounter(pages = 12),
    ): Pair<DeckImporter, DeckLibrary> =
        DeckImporter(
            rootDir = temporaryFolder.root,
            ioExecutor = directExecutor,
            library = library,
            clock = clock,
            persistPermission = persistPermission,
            pdfPageCounter = pageCounter,
        ) to library

    private fun byteStreamOpener(sourceFile: File): (String) -> InputStream = {
        FileInputStream(sourceFile)
    }

    @Test
    fun copiesBytesComputesIndependentSha256AndIndexesPdfDeck() {
        val sourceFile = temporaryFolder.newFile("source-lecture.pdf").apply { writeBytes(bytes) }
        val (importer, library) = newImporter()
        val progress = mutableListOf<Pair<Int, Int>>()

        val outcome = importer.importPdf(
            source = UriSource.OneShot("fake://one-shot/source-lecture.pdf"),
            openStream = byteStreamOpener(sourceFile),
            displayName = "线性代数 第 3 讲.pdf",
            onProgress = { done, total -> progress.add(done to total) },
        )

        assertTrue("import must succeed: ${outcome.report}", outcome.succeeded)
        val deck = outcome.deck!!
        assertEquals(expectedSha256, deck.id)
        assertEquals(12, deck.pageCount)
        assertEquals(bytes.size.toLong(), deck.sizeBytes)
        assertEquals(io.github.boulea7.slidespace.domain.DeckKind.PDF, deck.kind)
        assertEquals(io.github.boulea7.slidespace.domain.UriKind.ONE_SHOT, deck.uriKind)
        assertEquals("线性代数 第 3 讲.pdf", deck.sourceName)
        assertFalse(outcome.persistFailed)

        // Canonical copy lives at decks/<sha256>.pdf with identical bytes.
        val canonical = File(temporaryFolder.root, "decks/$expectedSha256.pdf")
        assertTrue("canonical file must exist: ${canonical.absolutePath}", canonical.isFile)
        assertArrayEquals(bytes, canonical.readBytes())
        assertEquals(canonical.absolutePath, outcome.canonicalFile?.absolutePath)

        // Library index has exactly one row with the frozen fields.
        val rows = library.list()
        assertEquals(1, rows.size)
        val row = rows.single()
        assertEquals(expectedSha256, row.id)
        assertEquals(12, row.pageCount)
        assertEquals(bytes.size.toLong(), row.sizeBytes)
        assertEquals("线性代数 第 3 讲.pdf", row.sourceName)
        assertEquals(io.github.boulea7.slidespace.domain.UriKind.ONE_SHOT, row.uriKind)
        assertFalse(row.persistFailed)
        assertEquals(FIXED_NOW_MS, row.importedAtEpochMs)
        assertEquals(FIXED_NOW_MS, row.lastOpenedAtEpochMs)

        // No temp files left behind; progress reports the single file.
        val decksDir = File(temporaryFolder.root, "decks")
        assertTrue(
            "no .tmp-* leftovers: ${decksDir.listFiles()?.joinToString { it.name }}",
            decksDir.listFiles()?.none { it.name.startsWith(".tmp-") } ?: true,
        )
        assertEquals(listOf(0 to 1, 1 to 1), progress)
    }

    @Test
    fun sameBytesSecondImportReusesCanonicalPathAndKeepsSingleIndexRow() {
        val sourceFile = temporaryFolder.newFile("same-bytes.pdf").apply { writeBytes(bytes) }
        val library = newLibrary()
        val counter = FakePageCounter(pages = 7)
        val importer = DeckImporter(
            rootDir = temporaryFolder.root,
            ioExecutor = directExecutor,
            library = library,
            clock = clock,
            persistPermission = null,
            pdfPageCounter = counter,
        )
        val opener = byteStreamOpener(sourceFile)
        val source = UriSource.OneShot("fake://one-shot/same-bytes.pdf")

        val first = importer.importPdf(source, opener, "same.pdf")
        val second = importer.importPdf(source, opener, "same-renamed.pdf")

        assertTrue(first.succeeded)
        assertTrue(second.succeeded)
        assertEquals(first.deck!!.id, second.deck!!.id)
        assertEquals(expectedSha256, second.deck!!.id)
        assertEquals(first.canonicalFile!!.absolutePath, second.canonicalFile!!.absolutePath)

        // The canonical hash file is reused (still exactly one PDF copy).
        val pdfFiles = File(temporaryFolder.root, "decks")
            .listFiles { file -> file.isFile && file.extension == "pdf" }
            ?.toList()
            .orEmpty()
        assertEquals(listOf("${expectedSha256}.pdf"), pdfFiles.map { it.name })

        // The library index aggregates the same hash to one row (upsert).
        val rows = library.list()
        assertEquals(1, rows.size)
        assertEquals(expectedSha256, rows.single().id)
        // Both imports probed the page count through the serial counter.
        assertEquals(2, counter.files.size)
    }

    @Test
    fun safPersistPermissionReturningFalseStillImportsAndMarksPersistFailed() {
        val sourceFile = temporaryFolder.newFile("saf.pdf").apply { writeBytes(bytes) }
        val persist = RecordingPersist(result = false)
        val (importer, library) = newImporter(persistPermission = persist, pageCounter = FakePageCounter(5))
        val uri = "content://com.android.providers.documents/document/9"

        val outcome = importer.importPdf(
            source = UriSource.SafDoc(uri),
            openStream = byteStreamOpener(sourceFile),
            displayName = "saf-deck.pdf",
        )

        assertTrue(outcome.succeeded)
        assertTrue(outcome.persistFailed)
        assertEquals(listOf(uri), persist.calls)
        val row = library.list().single()
        assertEquals(io.github.boulea7.slidespace.domain.UriKind.SAF_DOC, row.uriKind)
        assertTrue(row.persistFailed)
    }

    @Test
    fun safPersistPermissionThrowingStillImportsAndMarksPersistFailed() {
        val sourceFile = temporaryFolder.newFile("saf-throw.pdf").apply { writeBytes(bytes) }
        val persist = RecordingPersist(result = true, throwOnTake = true)
        val (importer, library) = newImporter(persistPermission = persist, pageCounter = FakePageCounter(3))
        val uri = "content://com.android.providers.documents/document/10"

        val outcome = importer.importPdf(
            source = UriSource.SafDoc(uri),
            openStream = byteStreamOpener(sourceFile),
            displayName = "saf-throw.pdf",
        )

        // A throwing permission seam must not block the import.
        assertTrue(outcome.succeeded)
        assertTrue(outcome.persistFailed)
        assertEquals(listOf(uri), persist.calls)
        assertTrue(library.list().single().persistFailed)
        assertEquals(3, outcome.deck!!.pageCount)
    }

    @Test
    fun oneShotNeverCallsPersistPermissionAndRecordsNoPersistFailure() {
        val sourceFile = temporaryFolder.newFile("oneshot.pdf").apply { writeBytes(bytes) }
        val persist = RecordingPersist(result = true)
        val (importer, library) = newImporter(persistPermission = persist)

        val outcome = importer.importPdf(
            source = UriSource.OneShot("content://share/once/1"),
            openStream = byteStreamOpener(sourceFile),
            displayName = "shared.pdf",
        )

        assertTrue(outcome.succeeded)
        assertFalse(outcome.persistFailed)
        assertTrue("ONE_SHOT copy must not touch the persist permission seam", persist.calls.isEmpty())
        assertFalse(library.list().single().persistFailed)
    }

    @Test
    fun pageCounterThrowingReturnsBadFilePdfOpenFailedAndWritesNoIndex() {
        val sourceFile = temporaryFolder.newFile("corrupt.pdf").apply { writeBytes(bytes) }
        val library = newLibrary()
        val importer = DeckImporter(
            rootDir = temporaryFolder.root,
            ioExecutor = directExecutor,
            library = library,
            clock = clock,
            persistPermission = null,
            pdfPageCounter = FakePageCounter(throwable = IllegalStateException("PdfRenderer: cannot open")),
        )

        val outcome = importer.importPdf(
            source = UriSource.OneShot("fake://corrupt.pdf"),
            openStream = byteStreamOpener(sourceFile),
            displayName = "corrupt-deck.pdf",
        )

        assertNull(outcome.deck)
        assertFalse(outcome.succeeded)
        val bad = outcome.report.badFiles.single()
        assertEquals("corrupt-deck.pdf", bad.name)
        assertEquals(BadFile.Companion.REASON_PDF_OPEN_FAILED, bad.reasonKey)
        assertEquals(0, outcome.report.okPages)
        assertTrue(library.list().isEmpty())
        assertFalse(
            "no decks-index.json must be written for a failed import",
            File(temporaryFolder.root, DeckLibrary.INDEX_FILE).exists(),
        )
    }

    @Test
    fun streamFailureReturnsBadFileAndCleansTmp() {
        val library = newLibrary()
        val importer = DeckImporter(
            rootDir = temporaryFolder.root,
            ioExecutor = directExecutor,
            library = library,
            clock = clock,
            persistPermission = null,
            pdfPageCounter = FakePageCounter(),
        )

        val outcome = importer.importPdf(
            source = UriSource.OneShot("fake://missing.pdf"),
            openStream = { _ -> throw IOException("source vanished") },
            displayName = "missing.pdf",
        )

        assertNull(outcome.deck)
        assertEquals(BadFile.Companion.REASON_PDF_OPEN_FAILED, outcome.report.badFiles.single().reasonKey)
        assertTrue(library.list().isEmpty())
        val decksDir = File(temporaryFolder.root, "decks")
        if (decksDir.exists()) {
            assertTrue(
                "failed copy must remove its tmp file",
                decksDir.listFiles()?.none { it.name.startsWith(".tmp-") } ?: true,
            )
        }
    }

    @Test
    fun blankDisplayNameFallsBackToSha8Pdf() {
        val sourceFile = temporaryFolder.newFile("noname.pdf").apply { writeBytes(bytes) }
        val (importer, library) = newImporter()

        val outcome = importer.importPdf(
            source = UriSource.OneShot("fake://noname.pdf"),
            openStream = byteStreamOpener(sourceFile),
            displayName = "   ",
        )

        assertTrue(outcome.succeeded)
        assertEquals("${expectedSha256.take(8)}.pdf", outcome.deck!!.sourceName)
        assertEquals("${expectedSha256.take(8)}.pdf", library.list().single().sourceName)
    }

    @Test
    fun assetSampleKindIsIndexedAsAssetSampleWithoutPersistCall() {
        val sourceFile = temporaryFolder.newFile("sample.pdf").apply { writeBytes(bytes) }
        val persist = RecordingPersist(result = true)
        val (importer, library) = newImporter(persistPermission = persist, pageCounter = FakePageCounter(11))

        val outcome = importer.importPdf(
            source = UriSource.AssetSample("decks/sample-generated.pdf"),
            openStream = { _ -> ByteArrayInputStream(bytes) },
            displayName = "10 分钟学会空间课件.pdf",
        )

        assertTrue(outcome.succeeded)
        assertEquals(io.github.boulea7.slidespace.domain.UriKind.ASSET_SAMPLE, outcome.deck!!.uriKind)
        assertTrue(persist.calls.isEmpty())
        assertEquals(
            io.github.boulea7.slidespace.domain.UriKind.ASSET_SAMPLE,
            library.list().single().uriKind,
        )
    }

    // ---- test doubles ----------------------------------------------------

    private class FakePageCounter(
        private val pages: Int = 1,
        private val throwable: Throwable? = null,
    ) : PdfPageCounter {
        val files = mutableListOf<File>()

        override fun countPdf(file: File): Int {
            files.add(file)
            throwable?.let { throw it }
            return pages
        }
    }

    private class RecordingPersist(
        private val result: Boolean = true,
        private val throwOnTake: Boolean = false,
    ) : PersistPermission {
        val calls = mutableListOf<String>()

        override fun tryTake(uriString: String): Boolean {
            calls.add(uriString)
            if (throwOnTake) throw SecurityException("persistable permission not granted")
            return result
        }
    }

    private companion object {
        const val FIXED_NOW_MS: Long = 1_700_000_000_123L

        /** Deterministic fake PDF bytes with a PDF header and varied content. */
        fun deterministicPdfBytes(): ByteArray {
            val header = "%PDF-1.4\n%âãÏÓ\n".toByteArray(Charsets.ISO_8859_1)
            val body = ByteArray(4096)
            for (i in body.indices) body[i] = ((i * 31 + 7) and 0xFF).toByte()
            val tail = "%%EOF\n".toByteArray(Charsets.ISO_8859_1)
            return header + body + tail
        }

        fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            val hex = "0123456789abcdef"
            return digest.joinToString("") { b ->
                val value = b.toInt() and 0xFF
                "${hex[value shr 4]}${hex[value and 0x0F]}"
            }
        }
    }
}
