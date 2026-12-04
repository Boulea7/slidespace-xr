package io.github.boulea7.slidespace.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** BookmarkStore sorted/dedup codec tests (SPEC 5.8). */
class BookmarkStoreTest {

    @get:Rule
    val tempFolder: TemporaryFolder = TemporaryFolder()

    private lateinit var json: JsonAtomicStore
    private lateinit var store: BookmarkStore

    @Before
    fun setUp() {
        json = JsonAtomicStore(tempFolder.newFolder("bookmarks-root"))
        json.ensureLayout()
        store = BookmarkStore(json)
    }

    @Test
    fun savesSortedAndDeduplicatedPages() {
        store.save(SHA, setOf(7, 0, 3, 7, 0, 12))

        val loaded = store.load(SHA)
        assertEquals(setOf(0, 3, 7, 12), loaded)
        // The persisted JSON array itself is sorted and de-duplicated.
        val raw = File(json.bookmarksDir, "$SHA.json").readText(Charsets.UTF_8)
        assertTrue(raw.contains("\"pages\":[0,3,7,12]"))
    }

    @Test
    fun emptyBookmarksRoundTrip() {
        store.save(SHA, emptySet())
        assertEquals(emptySet<Int>(), store.load(SHA))
        val raw = File(json.bookmarksDir, "$SHA.json").readText(Charsets.UTF_8)
        assertTrue(raw.contains("\"pages\":[]"))
    }

    @Test
    fun missingFileReturnsEmptySet() {
        assertEquals(emptySet<Int>(), store.load("never"))
    }

    @Test
    fun corruptFileFallsBackToBackup() {
        store.save(SHA, setOf(1, 5))
        store.save(SHA, setOf(2, 9)) // previous main becomes .bak with [1,5]

        File(json.bookmarksDir, "$SHA.json").writeText("{broken", Charsets.UTF_8)

        assertEquals(setOf(1, 5), store.load(SHA))
    }

    private companion object {
        const val SHA: String = "3333333333333333333333333333333333333333333333333333333333333333"
    }
}
