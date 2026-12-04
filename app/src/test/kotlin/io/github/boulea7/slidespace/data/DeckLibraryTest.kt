package io.github.boulea7.slidespace.data

import io.github.boulea7.slidespace.app.DeckSummary
import io.github.boulea7.slidespace.domain.DeckKind
import io.github.boulea7.slidespace.domain.FakeClock
import io.github.boulea7.slidespace.domain.UriKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** DeckLibrary index upsert/dedup/sort/remove/corrupt-isolation tests (WP4). */
class DeckLibraryTest {

    @get:Rule
    val tempFolder: TemporaryFolder = TemporaryFolder()

    private val clock = FakeClock(nowNanos = 0L, nowMillis = FIXED_EPOCH_MS)
    private lateinit var json: JsonAtomicStore
    private lateinit var library: DeckLibrary

    @Before
    fun setUp() {
        json = JsonAtomicStore(tempFolder.newFolder("library-root"), clock)
        json.ensureLayout()
        library = DeckLibrary(json, clock)
    }

    @Test
    fun upsertDoesNotDuplicateAndSortsByLastOpenedDesc() {
        library.upsert(summary("h-old", lastOpened = 100L, imported = 1L))
        library.upsert(summary("h-new", lastOpened = 300L, imported = 2L))
        library.upsert(summary("h-mid", lastOpened = 200L, imported = 3L))

        assertEquals(listOf("h-new", "h-mid", "h-old"), library.list().map { it.id })

        // Re-upsert the same id replaces the row instead of appending.
        library.upsert(summary("h-mid", lastOpened = 400L, imported = 3L, sourceName = "renamed.pdf"))
        val list = library.list()
        assertEquals(listOf("h-mid", "h-new", "h-old"), list.map { it.id })
        assertEquals(3, list.size)
        assertEquals("renamed.pdf", list.first { it.id == "h-mid" }.sourceName)
        assertEquals(400L, list.first { it.id == "h-mid" }.lastOpenedAtEpochMs)
    }

    @Test
    fun removeRewritesIndexWithoutRow() {
        library.upsert(summary("h1", lastOpened = 100L))
        library.upsert(summary("h2", lastOpened = 200L))
        library.upsert(summary("h3", lastOpened = 300L))

        library.remove("h2")

        assertEquals(listOf("h3", "h1"), library.list().map { it.id })
        library.remove("missing") // idempotent
        assertEquals(2, library.list().size)
    }

    @Test
    fun touchOpenedUpdatesTimestampAndOrder() {
        library.upsert(summary("h1", lastOpened = 100L))
        library.upsert(summary("h2", lastOpened = 200L))

        clock.advanceMillis(5_000)
        library.touchOpened("h1")

        val list = library.list()
        assertEquals("h1", list.first().id)
        assertEquals(FIXED_EPOCH_MS + 5_000L, list.first().lastOpenedAtEpochMs)
    }

    @Test
    fun allFieldsRoundTripThroughIndexFile() {
        val summary = DeckSummary(
            id = SHA,
            kind = DeckKind.IMAGES,
            sourceName = "photo-set",
            sizeBytes = 4_096L,
            pageCount = 14,
            importedAtEpochMs = 1_699_999_999_000L,
            lastOpenedAtEpochMs = FIXED_EPOCH_MS,
            uriKind = UriKind.SAF_TREE_CHILD,
            persistFailed = true,
        )

        library.upsert(summary)
        val loaded = library.list().single()

        assertEquals(summary, loaded)
        val raw = File(json.rootDir, DeckLibrary.INDEX_FILE).readText(Charsets.UTF_8)
        assertTrue(raw.contains("\"kind\":\"IMAGES\""))
        assertTrue(raw.contains("\"uriKind\":\"SAF_TREE_CHILD\""))
        assertTrue(raw.contains("\"persistFailed\":true"))
    }

    @Test
    fun corruptIndexIsQuarantinedAndLibraryStartsEmpty() {
        File(json.rootDir, DeckLibrary.INDEX_FILE).writeText("[[[broken", Charsets.UTF_8)
        File(json.rootDir, "${DeckLibrary.INDEX_FILE}.bak").writeText("also broken", Charsets.UTF_8)

        assertEquals(emptyList<DeckSummary>(), library.list())
        assertTrue(
            File(json.rootDir, "${DeckLibrary.INDEX_FILE}.corrupt-$FIXED_EPOCH_MS").isFile,
        )

        // A subsequent upsert rewrites a fresh valid index.
        library.upsert(summary("h-fresh", lastOpened = 1L))
        assertEquals(listOf("h-fresh"), library.list().map { it.id })
    }

    @Test
    fun missingIndexReturnsEmpty() {
        assertEquals(emptyList<DeckSummary>(), library.list())
    }

    private fun summary(
        id: String,
        lastOpened: Long,
        imported: Long = lastOpened,
        sourceName: String = "$id.pdf",
    ): DeckSummary = DeckSummary(
        id = id,
        kind = DeckKind.PDF,
        sourceName = sourceName,
        sizeBytes = 1_024L,
        pageCount = 3,
        importedAtEpochMs = imported,
        lastOpenedAtEpochMs = lastOpened,
        uriKind = UriKind.SAF_DOC,
        persistFailed = false,
    )

    private companion object {
        const val SHA: String = "7777777777777777777777777777777777777777777777777777777777777777"
        const val FIXED_EPOCH_MS: Long = 1_700_000_000_000L
    }
}
